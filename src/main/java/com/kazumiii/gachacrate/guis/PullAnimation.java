package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.anim.AltarAnimation;
import com.kazumiii.gachacrate.anim.AnimationType;
import com.kazumiii.gachacrate.anim.StarfallAnimation;
import com.kazumiii.gachacrate.anim.VortexAnimation;
import com.kazumiii.gachacrate.anim.WorldAnimation;
import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.PullResult;
import org.bukkit.entity.Player;

import java.util.List;

/** Plays the banner's wish animation after a pull. */
public final class PullAnimation {

    private PullAnimation() {
    }

    public static AnimationType typeOf(Banner banner) {
        GachaCrate plugin = GachaCrate.getInstance();
        if (!plugin.getConfig().getBoolean("animation.enabled", true)) return AnimationType.INSTANT;
        AnimationType fallback = AnimationType.of(plugin.getConfig().getString("animation.default"), AnimationType.ALTAR);
        return AnimationType.of(banner.getAnimation(), fallback);
    }

    /** {@code crate} must already be reserved (or null for "in front of the player"). */
    public static void play(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        player.closeInventory();
        // A crate in another world or far away plays the animation in front of the player instead.
        if (crate != null && (crate.top() == null || !player.getWorld().equals(crate.top().getWorld())
                || crate.top().distanceSquared(player.getLocation()) > 24 * 24)) {
            WorldAnimation.release(crate);
            crate = null;
        }
        switch (typeOf(banner)) {
            case ALTAR -> new AltarAnimation(player, banner, results, crate).start();
            case STARFALL -> new StarfallAnimation(player, banner, results, crate).start();
            case VORTEX -> new VortexAnimation(player, banner, results, crate).start();
            case ROULETTE -> new RouletteMenu(player, banner, results, crate).open();
            default -> {
                WorldAnimation.release(crate);
                new SummaryMenu(player, banner, results, crate).open();
            }
        }
    }
}
