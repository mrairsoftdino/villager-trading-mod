package de.handel.mixin;

import de.handel.Selection;
import de.handel.Store;
import de.handel.Trades;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Seit 26.4 ist jede Trade-Zeile ein eigener Button. */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.MerchantScreen$TradeOfferButton")
abstract class TradeOfferButtonMixin {
    @Shadow @Final private MerchantOffer offer;

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void handel$mark(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        AbstractWidget b = (AbstractWidget) (Object) this;
        if (b.isHovered()) Selection.hovered = offer;
        if (b.isFocused()) Selection.focused = offer;
        if (Selection.villager != null && Store.marked(Selection.villager, Trades.key(offer))) {
            graphics.fill(b.getX(), b.getY(), b.getX() + b.getWidth(), b.getY() + b.getHeight(), 0x6600FF00);
        }
    }
}
