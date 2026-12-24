package de.handel;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

/** Ein Trade als Text: "kosten|kosten2|ergebnis". */
public final class Trades {
    public static String key(MerchantOffer o) {
        return id(o.getCostA()) + "|" + id(o.getCostB()) + "|" + id(o.getResult());
    }

    private static String id(ItemStack s) {
        return s.isEmpty() ? "-" : BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    public static ItemStack icon(String key, int part) {
        String id = key.split("\\|")[part];
        return id.equals("-") ? ItemStack.EMPTY
                : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    public static int count(ItemStack wanted) {
        var inv = Minecraft.getInstance().player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() == wanted.getItem()) n += s.getCount();
        }
        return n;
    }

    /** Zaehlt auch die Items, die gerade in den Handelsslots liegen. */
    public static boolean affordable(MerchantOffer o) {
        var menu = Minecraft.getInstance().player.containerMenu;
        for (ItemStack cost : new ItemStack[] { o.getCostA(), o.getCostB() }) {
            if (cost.isEmpty()) continue;
            int n = count(cost);
            for (int slot = 0; slot < 2; slot++) {
                ItemStack s = menu.getSlot(slot).getItem();
                if (s.getItem() == cost.getItem()) n += s.getCount();
            }
            if (n < cost.getCount()) return false;
        }
        return true;
    }
}
