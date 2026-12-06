package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.pack.Glyph;
import com.kazumiii.gachacrate.pack.Glyphs;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;

/**
 * The wish animation: the screen darkens, a shooting star crosses it (its color tells the best
 * rarity: blue, purple or gold), it bursts, the screen flashes white and the reveal opens.
 * Drawn with full-screen pictures in the on-screen title, about 10 frames a second.
 */
public final class PullAnimation {

    private PullAnimation() {
    }

    public static void play(Player player, Banner banner, List<PullResult> results) {
        GachaCrate plugin = GachaCrate.getInstance();
        boolean fancy = plugin.getPack().has(player);
        if (!fancy || !plugin.getConfig().getBoolean("animation.enabled", true)) {
            new RevealMenu(player, banner, results).open();
            return;
        }
        int best = 3;
        for (PullResult r : results) best = Math.max(best, r.stars());
        Glyphs g = plugin.getPack().glyphs();
        String color = Ui.colorOf(best);
        final int rarity = best;
        player.closeInventory();
        plugin.getPullService().setBusy(player, true);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    return;
                }
                String dark = s(g.get("overlay_dark"));
                if (t == 0) {
                    player.sendTitle(dark, "", 6, 40, 0);
                    sound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 0.6f);
                    sound(player, Sound.BLOCK_BEACON_AMBIENT, 1f, 1.4f);
                } else if (t >= 8 && t < 28 && (t - 8) % 2 == 0) {
                    int f = (t - 8) / 2;
                    player.sendTitle(dark, s(g.get("meteor:" + color + ":" + f)), 0, 6, 0);
                    if (f == 0) sound(player, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f, rarity == 5 ? 0.5f : 0.8f);
                    if (f == 3) sound(player, Sound.ITEM_TRIDENT_RIPTIDE_1, 0.7f, rarity == 5 ? 0.7f : 1.1f);
                    if (f == 7) impact(player, rarity);
                } else if (t == 28) {
                    player.sendTitle(s(g.get("overlay_flash")), "", 0, 3, 10);
                    sound(player, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.5f);
                } else if (t == 31) {
                    plugin.getPullService().setBusy(player, false);
                    new RevealMenu(player, banner, results).open();
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private static void impact(Player p, int rarity) {
        switch (rarity) {
            case 5 -> {
                sound(p, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.6f);
                sound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
            }
            case 4 -> {
                sound(p, Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.3f);
                sound(p, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.0f);
            }
            default -> sound(p, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1f, 1.2f);
        }
    }

    static String s(Glyph g) {
        return g == null ? "" : "§f" + g.ch();
    }

    static void sound(Player p, Sound sound, float volume, float pitch) {
        p.playSound(p.getLocation(), sound, volume, pitch);
    }
}
