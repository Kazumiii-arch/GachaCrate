package com.kazumiii.gachacrate.crate;

import com.kazumiii.gachacrate.anim.Fx;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Idle particle effects that make a placed crate stand out. Drawn every 2 ticks while players are near. */
public enum ParticleStyle {
    HALO("Halo", Material.GOLDEN_HELMET, "A glowing ring turning above the crate."),
    HELIX("Helix", Material.TWISTING_VINES, "Two spirals winding up around the crate."),
    ORBIT("Orbit", Material.ENDER_PEARL, "Three lights circling at different heights."),
    BEACON("Beacon", Material.BEACON, "A pulsing pillar of light and a ring on the floor."),
    SPARKLE("Sparkle", Material.GLOWSTONE_DUST, "Twinkling glints all around."),
    RUNES("Runes", Material.ENCHANTING_TABLE, "Magic letters drifting into a ring on the floor."),
    FLAMES("Flames", Material.SOUL_LANTERN, "Soul flames spiralling up the corners."),
    NONE("None", Material.BARRIER, "No particles.");

    private final String display;
    private final Material icon;
    private final String description;

    ParticleStyle(String display, Material icon, String description) {
        this.display = display;
        this.icon = icon;
        this.description = description;
    }

    public String display() { return display; }
    public Material icon() { return icon; }
    public String description() { return description; }
    public String id() { return name().toLowerCase(Locale.ROOT); }

    public ParticleStyle next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static ParticleStyle of(String name, ParticleStyle fallback) {
        if (name == null) return fallback;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static final Particle SOUL_FLAME = find("SOUL_FIRE_FLAME");

    private static Particle find(String n) {
        try {
            return Particle.valueOf(n);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Draws one frame.
     *
     * @param base bottom-center of the crate block
     * @param tick increases by 1 every frame
     */
    public void draw(Fx.Audience a, Location base, Color color, int tick) {
        double t = tick * 0.15;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        switch (this) {
            case HALO -> {
                for (int i = 0; i < 8; i++) {
                    double ang = t + i * Math.PI / 4;
                    Fx.dust(a, base.clone().add(Math.cos(ang) * 0.75, 1.45 + Math.sin(t * 0.7) * 0.05, Math.sin(ang) * 0.75), color, 0.9f, 1, 0);
                }
            }
            case HELIX -> {
                double h = (tick % 30) / 30.0 * 2.0;
                for (int s = 0; s < 2; s++) {
                    double ang = t * 2 + s * Math.PI;
                    double r = 0.85 - h * 0.15;
                    Fx.dust(a, base.clone().add(Math.cos(ang + h * 3) * r, h, Math.sin(ang + h * 3) * r), color, 1f, 1, 0);
                }
            }
            case ORBIT -> {
                for (int i = 0; i < 3; i++) {
                    double ang = t * (1.2 + i * 0.4) + i * 2.1;
                    Location p = base.clone().add(Math.cos(ang) * 0.9, 0.4 + i * 0.45, Math.sin(ang) * 0.9);
                    Fx.dust(a, p, color, 1.1f, 1, 0);
                    if (tick % 3 == 0) Fx.particle(a, Fx.END_ROD, p, 1, 0, 0);
                }
            }
            case BEACON -> {
                double pulse = (tick % 20) / 20.0;
                for (int i = 0; i < 4; i++) Fx.dust(a, base.clone().add(0, 1.1 + (pulse + i * 0.25) % 1 * 2.4, 0), color, 1.3f, 1, 0.03);
                if (tick % 2 == 0) Fx.ring(a, base.clone().add(0, 0.05, 0), 1.0 + pulse * 0.3, color, 1, t * 0.2, 20);
            }
            case SPARKLE -> {
                if (tick % 2 == 0) Fx.particle(a, Fx.END_ROD, base.clone().add(rnd.nextDouble(-0.9, 0.9), rnd.nextDouble(0.2, 1.8), rnd.nextDouble(-0.9, 0.9)), 1, 0, 0);
                Fx.dust(a, base.clone().add(rnd.nextDouble(-0.9, 0.9), rnd.nextDouble(0.2, 1.8), rnd.nextDouble(-0.9, 0.9)), color, 0.8f, 1, 0);
            }
            case RUNES -> {
                Fx.particle(a, Fx.ENCHANT, base.clone().add(0, 1.6, 0), 2, 0.6, 0.8);
                if (tick % 3 == 0) Fx.ring(a, base.clone().add(0, 0.05, 0), 1.2, color, 1, -t * 0.3, 24);
            }
            case FLAMES -> {
                double h = (tick % 20) / 20.0 * 1.4;
                for (int c = 0; c < 4; c++) {
                    double ang = c * Math.PI / 2 + Math.PI / 4 + h * 2;
                    Location p = base.clone().add(Math.cos(ang) * 0.7, h, Math.sin(ang) * 0.7);
                    if (SOUL_FLAME != null) Fx.particle(a, SOUL_FLAME, p, 1, 0, 0);
                    else Fx.dust(a, p, color, 1f, 1, 0);
                }
            }
            default -> {
            }
        }
    }
}
