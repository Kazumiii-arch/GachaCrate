package com.kazumiii.gachacrate.guis;

import org.bukkit.Color;
import org.bukkit.Material;

/** Small helpers shared by the gacha menus and the altar animation. */
public final class Ui {

    private Ui() {
    }

    public static Material paneOf(int stars) {
        return switch (stars) {
            case 5 -> Material.ORANGE_STAINED_GLASS_PANE;
            case 4 -> Material.PURPLE_STAINED_GLASS_PANE;
            default -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
        };
    }

    public static Color colorOf(int stars) {
        return switch (stars) {
            case 5 -> Color.fromRGB(255, 196, 80);
            case 4 -> Color.fromRGB(196, 120, 255);
            default -> Color.fromRGB(110, 170, 255);
        };
    }

    /** "1,600" */
    public static String number(long n) {
        return String.format(java.util.Locale.ROOT, "%,d", n);
    }
}
