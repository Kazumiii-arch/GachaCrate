package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.anim.AltarAnimation;
import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.PullResult;
import org.bukkit.entity.Player;

import java.util.List;

/** Shows a finished pull: the altar animation, or straight to the results when it is turned off. */
public final class PullAnimation {

    private PullAnimation() {
    }

    /** {@code crate} must already be reserved (or null for "in front of the player"). */
    public static void play(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        player.closeInventory();
        if (GachaCrate.getInstance().getConfig().getBoolean("animation.enabled", true)) {
            AltarAnimation.play(player, banner, results, crate);
        } else {
            AltarAnimation.release(crate);
            new SummaryMenu(player, banner, results, crate).open();
        }
    }
}
