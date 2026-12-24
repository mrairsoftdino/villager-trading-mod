package de.handel;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.EntityHitResult;

import java.util.*;

/** Arbeitet die erreichbaren Villager nacheinander ab. */
public final class Trader {
    private static final int DELAY = 4;                   // Ticks zwischen Aktionen
    private static final long PAUSE_MS = 2 * 60 * 1000;   // ausverkaufte Villager ueberspringen

    private static Set<String> wanted = Set.of();
    private static boolean manual;
    private static Entity target;
    private static int wait, timeout, lastUses = -1, stuck;
    private static boolean selected;
    private static final Map<String, Long> pause = new HashMap<>();

    public static boolean active() { return !wanted.isEmpty() && !manual; }

    public static void start(Set<String> trades) {
        stop();
        wanted = new HashSet<>(trades);
        pause.clear();
    }

    public static void stop() {
        wanted = Set.of();
        manual = false;
        target = null;
    }

    /** Oeffnet einen erreichbaren Villager mit vorausgewaehltem Trade. */
    public static void openManual(String trade) {
        start(Set.of(trade));
        manual = true;
    }

    public static List<Entity> reachable(String trade) {
        var mc = Minecraft.getInstance();
        List<Entity> out = new ArrayList<>();
        var eye = mc.player.getEyePosition();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (Store.marked(e.getStringUUID(), trade) && e.getBoundingBox().distanceToSqr(eye) <= 9.0) out.add(e);
        }
        out.sort(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player)));
        return out;
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) { stop(); return; }
        if (wanted.isEmpty() || --wait > 0) return;
        if (target == null) findNext(mc);
        else if (mc.player.containerMenu instanceof MerchantMenu menu) trade(mc, menu);
        else if (--timeout <= 0 || selected) finish(mc);
    }

    private static void findNext(Minecraft mc) {
        if (mc.gui.screen() != null) return;
        boolean anyItems = false;
        for (String t : wanted) {
            var cost = Trades.icon(t, 0);
            if (Trades.count(cost) == 0) continue;
            anyItems = true;
            for (Entity e : reachable(t)) {
                if (pause.getOrDefault(e.getStringUUID(), 0L) > System.currentTimeMillis()) continue;
                target = e;
                timeout = 40;
                wait = DELAY;
                selected = false;
                lastUses = -1;
                stuck = 0;
                mc.gameMode.interact(mc.player, e, new EntityHitResult(e), InteractionHand.MAIN_HAND);
                return;
            }
        }
        if (!anyItems) {
            message(mc, manual ? "Keine passenden Items im Inventar" : "Fertig: keine Items mehr");
            stop();
        } else if (manual) {
            message(mc, "Kein passender Villager in Reichweite");
            stop();
        }
    }

    private static void trade(Minecraft mc, MerchantMenu menu) {
        var offers = menu.getOffers();
        if (offers.isEmpty()) { if (--timeout <= 0) finish(mc); return; }
        wait = DELAY;

        if (selected && !menu.getSlot(2).getItem().isEmpty()) {
            selected = false;
            mc.gameMode.handleContainerInput(menu.containerId, 2, 0, ContainerInput.QUICK_MOVE, mc.player);
            return;
        }
        for (int i = 0; i < offers.size(); i++) {
            MerchantOffer o = offers.get(i);
            if (!wanted.contains(Trades.key(o)) || !Store.marked(target.getStringUUID(), Trades.key(o))) continue;
            if (o.isOutOfStock() || !Trades.affordable(o)) continue;

            stuck = o.getUses() == lastUses ? stuck + 1 : 0;
            lastUses = o.getUses();
            if (stuck >= 4) {
                message(mc, "Gestoppt: Trade geht nicht (Inventar voll?)");
                finish(mc);
                stop();
                return;
            }
            menu.setSelectionHint(i);
            menu.tryMoveItems(i);
            mc.getConnection().send(new ServerboundSelectTradePacket(i));
            selected = true;
            if (manual) stop(); // Menue offen lassen, Spieler handelt selbst
            return;
        }
        finish(mc);
    }

    private static void finish(Minecraft mc) {
        if (target != null) pause.put(target.getStringUUID(), System.currentTimeMillis() + PAUSE_MS);
        target = null;
        selected = false;
        wait = DELAY;
        if (mc.player.containerMenu instanceof MerchantMenu) mc.player.closeContainer();
        if (manual) stop();
    }

    private static void message(Minecraft mc, String text) {
        mc.player.sendOverlayMessage(Component.literal(text));
    }
}
