package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.pack.PackBuilder;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Small helpers shared by the gacha menus. */
public final class Ui {

    private Ui() {
    }

    /** A see-through item (with the pack) that shows a tooltip; used for buttons drawn in pictures. */
    public static ItemStack invisible(String name, List<String> lore) {
        ItemStack item = new ItemStack(Material.STRUCTURE_VOID);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(name));
            meta.setLore(Text.color(lore));
            meta.setCustomModelData(PackBuilder.INVISIBLE_MODEL);
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    /** A see-through copy of an item's tooltip (name and lore kept). */
    public static ItemStack invisibleCopy(ItemStack shown) {
        ItemMeta from = shown == null ? null : shown.getItemMeta();
        String name = from != null && from.hasDisplayName() ? from.getDisplayName() : "";
        List<String> lore = from != null && from.hasLore() && from.getLore() != null ? from.getLore() : new ArrayList<>();
        ItemStack item = invisible(name, List.of());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static String colorOf(int stars) {
        return switch (stars) {
            case 5 -> "gold";
            case 4 -> "purple";
            default -> "blue";
        };
    }

    public static Material paneOf(int stars) {
        return switch (stars) {
            case 5 -> Material.ORANGE_STAINED_GLASS_PANE;
            case 4 -> Material.PURPLE_STAINED_GLASS_PANE;
            default -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
        };
    }

    /** "1,600" */
    public static String number(long n) {
        return String.format(java.util.Locale.ROOT, "%,d", n);
    }
}
