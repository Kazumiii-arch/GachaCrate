package com.kazumiii.gachacrate.anim;

import org.bukkit.Material;

import java.util.Locale;

/** The wish animations a banner can use. */
public enum AnimationType {
    ALTAR("Altar summon", Material.ENCHANTING_TABLE,
            "A ring of light forms, orbs fly out of", "the crate and burst into the rewards."),
    STARFALL("Starfall", Material.NETHER_STAR,
            "Shooting stars fall from the sky onto", "the crate, then open one by one."),
    VORTEX("Vortex", Material.ENDER_EYE,
            "Orbs spin around the crate faster and", "faster, then fan out and burst."),
    ROULETTE("Roulette", Material.HOPPER,
            "The classic crate spinner in a menu:", "rewards scroll by and slow down."),
    INSTANT("Instant", Material.FEATHER,
            "No animation: straight to the results.");

    private final String display;
    private final Material icon;
    private final String[] description;

    AnimationType(String display, Material icon, String... description) {
        this.display = display;
        this.icon = icon;
        this.description = description;
    }

    public String display() { return display; }
    public Material icon() { return icon; }
    public String[] description() { return description; }
    public String id() { return name().toLowerCase(Locale.ROOT); }

    public static AnimationType of(String name, AnimationType fallback) {
        if (name == null) return fallback;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public AnimationType next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
