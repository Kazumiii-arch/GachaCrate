package com.kazumiii.gachacrate.anim;

import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.guis.Ui;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Altar summon: a ring of light traces itself, turns the best rarity's color, orbs fly out of the
 * crate into a grid and burst into the rewards one by one, then fly to the player.
 */
public class AltarAnimation extends WorldAnimation {

    private final int riseEnd;
    private final int[] revealAt;
    private final int holdEnd;

    public AltarAnimation(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        super(player, banner, results, crate);
        riseEnd = 34 + 2 * orbs.size() + 10;
        revealAt = revealSchedule(riseEnd);
        holdEnd = revealAt[revealAt.length - 1] + 14 + holdTicks();
    }

    @Override
    protected void step(int t) {
        Color ring = t < 30 ? NEUTRAL : Fx.lerp(NEUTRAL, Ui.colorOf(best), (t - 30) / 6.0);
        if (t <= 20) {
            if (t == 1) {
                Fx.sound(audience, center, Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.4f);
                Fx.sound(audience, center, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 0.8f);
            }
            Fx.ring(audience, ground, 1.9, ring, t / 20.0, t * 0.05, 56);
            Fx.particle(audience, Fx.ENCHANT, center.clone().add(0, 0.6, 0), 6, 1.2, 0.6);
        } else if (t <= holdEnd) {
            if (t % 2 == 0) {
                Fx.ring(audience, ground, 1.9 + Math.sin(t * 0.25) * 0.05, ring, 1, t * 0.03, 56);
                Fx.ring(audience, ground.clone().add(0, 0.02, 0), 1.1, ring, 1, -t * 0.08, 28);
            }
            if (t < riseEnd && t % 3 == 0) {
                double a = t * 0.5;
                Fx.particle(audience, Fx.END_ROD, ground.clone().add(Math.cos(a) * 1.3, 0.2 + (t % 30) * 0.06, Math.sin(a) * 1.3), 1, 0, 0);
            }
        }
        if (t == 24) Fx.sound(audience, center, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 0.9f);
        if (t == 30) tell(center.clone().add(0, 0.5, 0));

        for (int i = 0; i < orbs.size(); i++) {
            Orb o = orbs.get(i);
            int start = 34 + 2 * i;
            if (t == start) spawnOrb(o, center, Material.ENDER_EYE, true);
            if (t == start + 1) {
                o.offset.set(0, 0, 0);
                o.scale = orbScale();
                o.angle += (float) Math.PI;
                o.push(9);
                Fx.sound(audience, o.at, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 0.7f, 0.8f + 0.06f * i);
            }
        }
        if (t > 34 && t % 10 == 5) for (Orb o : orbs) {
            if (o.display == null) continue;
            o.angle += (float) (Math.PI / 2);
            o.push(10);
        }
        if (t > 34 && t % 4 == 0) for (Orb o : orbs) {
            if (o.display != null && !o.revealed) Fx.dust(audience, o.at, Ui.colorOf(o.result.stars()), 0.8f, 1, 0.12);
        }
        for (int i = 0; i < orbs.size(); i++) if (t == revealAt[i]) reveal(orbs.get(i));
        if (t == holdEnd) collect();
        if (t == holdEnd + 9) finish(true);
    }
}
