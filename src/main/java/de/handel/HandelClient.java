package de.handel;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.trading.Merchant;

public class HandelClient implements ClientModInitializer {
    private static String lastVillager;
    private static boolean openRequested;

    @Override
    public void onInitializeClient() {
        Store.load();
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("villagerhandel", "main"));
        KeyMapping mark = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.villagerhandel.mark", InputConstants.KEY_M, category), KeyMappingContext.IN_SCREEN);
        KeyMapping auto = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.villagerhandel.auto", InputConstants.KEY_N, category));

        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof Merchant) lastVillager = entity.getStringUUID();
            return InteractionResult.PASS;
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof MerchantScreen)) return;
            String villager = lastVillager;
            Selection.villager = villager;
            Selection.hovered = null;
            Selection.focused = null;
            if (villager == null) return;

            ScreenEvents.beforeExtract(screen).register((s, graphics) -> Selection.hovered = null);
            ScreenKeyboardEvents.afterKeyPress(screen).register((s, event) -> {
                if (!KeyMappingHelper.isActiveAndMatches(mark, event)) return;
                var offer = Selection.hovered != null ? Selection.hovered : Selection.focused;
                if (offer != null) Store.toggle(villager, Trades.key(offer));
            });
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(ClientCommands.literal("handel").executes(c -> {
                    openRequested = true; // erst nach dem Schliessen des Chats oeffnen
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (auto.consumeClick()) {
                if (client.player == null) continue;
                if (Trader.active()) Trader.stop();
                else Trader.start(Store.summary().keySet());
                client.player.sendOverlayMessage(Component.literal("Auto-Trade " + (Trader.active() ? "an" : "aus")));
            }
            if (openRequested && client.gui.screen() == null) {
                openRequested = false;
                client.gui.setScreen(new HandelScreen());
            }
            Trader.tick(client);
        });
    }
}
