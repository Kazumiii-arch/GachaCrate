package com.kazumiii.gachacrate.anim;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Particles and sounds that work from 1.20.4 to 1.21.x. Several particles were renamed in 1.20.5
 * (REDSTONE -> DUST, ENCHANTMENT_TABLE -> ENCHANT ...), so they are looked up by name.
 */
public final class Fx {

    private Fx() {
    }

    public static final Particle DUST = find("DUST", "REDSTONE");
    public static final Particle ENCHANT = find("ENCHANT", "ENCHANTMENT_TABLE");
    public static final Particle FIREWORK = find("FIREWORK", "FIREWORKS_SPARK");
    public static final Particle TOTEM = find("TOTEM_OF_UNDYING", "TOTEM");
    public static final Particle WITCH = find("WITCH", "SPELL_WITCH");
    public static final Particle END_ROD = find("END_ROD");
    public static final Particle GLOW = find("GLOW", "END_ROD");

    private static Particle find(String... names) {
        for (String n : names) {
            try {
                return Particle.valueOf(n);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return null;
    }

    /** Where effects go: to everyone nearby, or only to one player. */
    public record Audience(World world, Player only) {
        public static Audience of(Player player, boolean publicShow) {
            return new Audience(player.getWorld(), publicShow ? null : player);
        }
    }

    public static void dust(Audience a, Location at, Color color, float size, int count, double spread) {
        if (DUST == null) return;
        Particle.DustOptions data = new Particle.DustOptions(color, size);
        if (a.only() != null) a.only().spawnParticle(DUST, at, count, spread, spread, spread, 0, data);
        else a.world().spawnParticle(DUST, at, count, spread, spread, spread, 0, data);
    }

    public static void particle(Audience a, Particle p, Location at, int count, double spread, double speed) {
        if (p == null) return;
        if (a.only() != null) a.only().spawnParticle(p, at, count, spread, spread, spread, speed);
        else a.world().spawnParticle(p, at, count, spread, spread, spread, speed);
    }

    public static void sound(Audience a, Location at, Sound sound, float volume, float pitch) {
        if (a.only() != null) a.only().playSound(at, sound, volume, pitch);
        else a.world().playSound(at, sound, volume, pitch);
    }

    /** A flat ring of dust; {@code fraction} draws only part of it (for the "tracing" effect). */
    public static void ring(Audience a, Location center, double radius, Color color, double fraction, double turn, int points) {
        int n = (int) Math.max(1, points * fraction);
        for (int i = 0; i < n; i++) {
            double ang = turn + 2 * Math.PI * i / points;
            dust(a, center.clone().add(Math.cos(ang) * radius, 0, Math.sin(ang) * radius), color, 1.1f, 1, 0);
        }
    }

    public static Color lerp(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return Color.fromRGB((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
