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
    HALO("Halo", Material.GOLDEN_HELMET, "A crown of light turning above the crate, dripping sparkles."),
    HELIX("Helix", Material.TWISTING_VINES, "Two ribbons of light winding up around the crate."),
    ORBIT("Orbit", Material.ENDER_PEARL, "Three comets with trails on tilted orbits."),
    BEACON("Beacon", Material.BEACON, "A pillar of light with shockwaves on the floor."),
    SPARKLE("Sparkle", Material.GLOWSTONE_DUST, "Star-shaped twinkles appearing all around."),
    RUNES("Runes", Material.ENCHANTING_TABLE, "A turning rune circle with magic flowing in."),
    FLAMES("Flames", Material.SOUL_LANTERN, "Soul-fire pillars at the corners, with embers."),
    AURORA("Aurora", Material.PRISMARINE_SHARD, "A rippling curtain of light around the crate."),
    GALAXY("Galaxy", Material.ENDER_EYE, "A spinning galaxy of stars on the floor."),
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

    private static final Particle FLAME = find("FLAME");

    private static Color light(Color c, double k) {
        return Fx.lerp(c, Color.WHITE, k);
    }

    /**
     * Draws one frame (called every 2 ticks).
     *
     * @param base bottom-center of the crate block
     * @param tick increases by 1 every frame
     */
    public void draw(Fx.Audience a, Location base, Color color, int tick) {
        double t = tick * 0.12;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        Color soft = light(color, 0.45);
        switch (this) {
            case HALO -> {
                double y = 1.55 + Math.sin(t * 0.8) * 0.06;
                for (int i = 0; i < 14; i++) {                       // crown ring
                    double ang = t * 0.9 + i * Math.PI * 2 / 14;
                    Fx.dust(a, base.clone().add(Math.cos(ang) * 0.62, y, Math.sin(ang) * 0.62), i % 2 == 0 ? color : soft, 0.85f, 1, 0);
                }
                for (int i = 0; i < 4; i++) {                        // crown points
                    double ang = -t * 0.9 + i * Math.PI / 2;
                    Fx.dust(a, base.clone().add(Math.cos(ang) * 0.62, y + 0.16, Math.sin(ang) * 0.62), light(color, 0.7), 1.1f, 1, 0);
                }
                if (tick % 3 == 0) {                                 // dripping sparkles
                    double ang = rnd.nextDouble(Math.PI * 2);
                    Fx.particle(a, Fx.END_ROD, base.clone().add(Math.cos(ang) * 0.6, y - 0.05, Math.sin(ang) * 0.6), 1, 0, 0);
                }
            }
            case HELIX -> {
                for (int s = 0; s < 2; s++) {
                    for (int k = 0; k < 7; k++) {                    // 7 points per strand = continuous ribbon
                        double h = ((tick * 0.04 + k / 7.0) % 1.0) * 2.1;
                        double ang = h * 3.4 + t + s * Math.PI;
                        double r = 0.82 - h * 0.12;
                        Fx.dust(a, base.clone().add(Math.cos(ang) * r, h, Math.sin(ang) * r), s == 0 ? color : soft, 0.75f + (float) (h * 0.15), 1, 0);
                    }
                }
                if (tick % 4 == 0) Fx.particle(a, Fx.END_ROD, base.clone().add(0, 2.15, 0), 1, 0.1, 0.01);
            }
            case ORBIT -> {
                for (int i = 0; i < 3; i++) {
                    double tilt = i * Math.PI / 3, speed = 1.4 + i * 0.35;
                    for (int k = 0; k < 5; k++) {                    // comet head + fading trail
                        double ang = t * speed - k * 0.22 + i * 2.1;
                        double x = Math.cos(ang) * 0.95, y0 = Math.sin(ang) * 0.95;
                        Location p = base.clone().add(x, 1.0 + y0 * Math.sin(tilt) * 0.55, y0 * Math.cos(tilt));
                        Fx.dust(a, p, k == 0 ? light(color, 0.6) : color, 1.2f - k * 0.2f, 1, 0);
                    }
                }
            }
            case BEACON -> {
                for (int i = 0; i < 6; i++) {                        // rising pillar
                    double h = ((tick * 0.06 + i / 6.0) % 1.0) * 3.2;
                    Fx.dust(a, base.clone().add(0, 1.05 + h, 0), i % 2 == 0 ? color : soft, 1.4f - (float) (h * 0.25), 1, 0.02);
                }
                double wave = (tick % 25) / 25.0;                    // shockwave ring
                Fx.ring(a, base.clone().add(0, 0.05, 0), 0.6 + wave * 1.3, Fx.lerp(soft, color, wave), 1, t, 26);
                if (tick % 5 == 0) Fx.particle(a, Fx.END_ROD, base.clone().add(0, 1.1, 0), 1, 0.08, 0.06);
            }
            case SPARKLE -> {
                for (int n = 0; n < 2; n++) {                        // star-shaped twinkle: center + 4 arms
                    Location c = base.clone().add(rnd.nextDouble(-1, 1), rnd.nextDouble(0.2, 2.0), rnd.nextDouble(-1, 1));
                    Color col = n == 0 ? color : soft;
                    Fx.dust(a, c, light(col, 0.5), 0.9f, 1, 0);
                    for (double[] d : new double[][]{{0.12, 0}, {-0.12, 0}, {0, 0.12}, {0, -0.12}}) {
                        Fx.dust(a, c.clone().add(d[0], d[1], 0), col, 0.45f, 1, 0);
                    }
                }
                if (tick % 3 == 0) Fx.particle(a, Fx.GLOW, base.clone().add(0, 1.0, 0), 1, 0.7, 0);
            }
            case RUNES -> {
                Location floor = base.clone().add(0, 0.04, 0);
                Fx.ring(a, floor, 1.25, color, 1, t * 0.4, 30);
                Fx.ring(a, floor, 0.95, soft, 1, -t * 0.6, 22);
                for (int i = 0; i < 6; i++) {                        // rune marks between the rings
                    double ang = t * 0.4 + i * Math.PI / 3;
                    Location m = floor.clone().add(Math.cos(ang) * 1.1, 0, Math.sin(ang) * 1.1);
                    Fx.dust(a, m, light(color, 0.7), 1.0f, 1, 0);
                    Fx.dust(a, m.clone().add(0, 0.12, 0), color, 0.6f, 1, 0);
                }
                Fx.particle(a, Fx.ENCHANT, base.clone().add(0, 1.7, 0), 3, 0.7, 0.9);
            }
            case FLAMES -> {
                for (int c = 0; c < 4; c++) {
                    double ang = c * Math.PI / 2 + Math.PI / 4;
                    Location corner = base.clone().add(Math.cos(ang) * 0.72, 0, Math.sin(ang) * 0.72);
                    double h = ((tick * 0.07 + c * 0.25) % 1.0) * 1.3;
                    Particle fire = c % 2 == 0 && SOUL_FLAME != null ? SOUL_FLAME : FLAME;
                    if (fire != null) Fx.particle(a, fire, corner.clone().add(0, 0.1 + h, 0), 1, 0.03, 0.005);
                    Fx.dust(a, corner.clone().add(0, 0.05, 0), color, 1.0f, 1, 0.04);
                }
                if (tick % 4 == 0) Fx.dust(a, base.clone().add(rnd.nextDouble(-0.6, 0.6), 1.2 + rnd.nextDouble(0.8), rnd.nextDouble(-0.6, 0.6)), light(color, 0.3), 0.5f, 1, 0);
            }
            case AURORA -> {
                for (int i = 0; i < 18; i++) {                       // curtain: a wavy ring, several heights
                    double ang = i * Math.PI * 2 / 18 + t * 0.25;
                    double r = 1.05 + Math.sin(ang * 3 + t * 1.5) * 0.12;
                    double wave = Math.sin(ang * 2 + t * 2) * 0.25;
                    Location p = base.clone().add(Math.cos(ang) * r, 1.1 + wave, Math.sin(ang) * r);
                    Fx.dust(a, p, Fx.lerp(color, Color.fromRGB(120, 255, 210), (Math.sin(ang + t) + 1) / 2), 0.8f, 1, 0);
                    if (i % 3 == tick % 3) Fx.dust(a, p.clone().add(0, 0.35, 0), soft, 0.55f, 1, 0);
                }
            }
            case GALAXY -> {
                Location floor = base.clone().add(0, 0.06, 0);
                for (int arm = 0; arm < 3; arm++) {                  // three spiral arms
                    for (int k = 1; k <= 7; k++) {
                        double r = k * 0.19;
                        double ang = t * 0.8 + arm * Math.PI * 2 / 3 + r * 2.2;
                        Fx.dust(a, floor.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r),
                                Fx.lerp(light(color, 0.6), color, k / 7.0), 0.9f - k * 0.06f, 1, 0);
                    }
                }
                Fx.dust(a, floor.clone().add(0, 0.05, 0), Color.WHITE, 1.2f, 1, 0.03);
                if (tick % 4 == 0) Fx.particle(a, Fx.END_ROD, floor.clone().add(rnd.nextDouble(-1.3, 1.3), 0.1, rnd.nextDouble(-1.3, 1.3)), 1, 0, 0.02);
            }
            default -> {
            }
        }
    }
}
