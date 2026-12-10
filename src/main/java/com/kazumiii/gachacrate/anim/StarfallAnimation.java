package com.kazumiii.gachacrate.anim;

import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.guis.Ui;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Starfall: the sky above the crate sparkles, then one shooting star per reward falls and lands in
 * the grid with a small impact. The best star falls last and burns in its rarity color. Then they
 * open one by one and fly to the player.
 */
public class StarfallAnimation extends WorldAnimation {

    private static final int FALL = 10;
    private final int[] landAt;
    private final int[] revealAt;
    private final int holdEnd;
    private final Location sky;

    public StarfallAnimation(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        super(player, banner, results, crate);
        sky = center.clone().add(0, 9, 0);
        landAt = new int[orbs.size()];
        for (int i = 0; i < orbs.size(); i++) landAt[i] = 22 + 5 * i + FALL;
        revealAt = revealSchedule(landAt[landAt.length - 1] + 14);
        holdEnd = revealAt[revealAt.length - 1] + 14 + holdTicks();
    }

    @Override
    protected void step(int t) {
        if (t == 1) {
            Fx.sound(audience, center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.6f);
            Fx.sound(audience, center, Sound.BLOCK_BEACON_AMBIENT, 1f, 1.6f);
        }
        if (t < 22 && t % 2 == 0) {                       // twinkling sky
            Fx.particle(audience, Fx.END_ROD, sky, 4, 2.2, 0.01);
            Fx.particle(audience, Fx.GLOW, sky, 3, 2.5, 0);
        }
        if (t == 16) tell(sky);

        for (int i = 0; i < orbs.size(); i++) {
            Orb o = orbs.get(i);
            int start = landAt[i] - FALL;
            boolean last = i == orbs.size() - 1;
            if (t == start) {
                Location from = o.at.clone().add(-2.5 + Math.random(), 8 + Math.random() * 2, -1 + Math.random() * 2);
                spawnOrb(o, from, Material.NETHER_STAR, last);
                o.scale = orbScale() * 0.8f;
                o.push(1);
                Fx.sound(audience, from, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.6f, last && best == 5 ? 0.5f : 1.1f);
            }
            if (t == start + 1) {
                o.offset.set(0, 0, 0);
                o.angle += (float) Math.PI;
                o.push(FALL - 1);
            }
            if (t > start && t < landAt[i]) {          // burning trail
                double k = (double) (t - start) / FALL;
                Location p = o.at.clone().add(o.offset.x * (1 - k), o.offset.y * (1 - k), o.offset.z * (1 - k));
                Fx.dust(audience, p, last ? Ui.colorOf(best) : NEUTRAL, 1.3f, 2, 0.05);
                Fx.particle(audience, Fx.FIREWORK, p, 1, 0.05, 0.01);
            }
            if (t == landAt[i]) {
                o.offset.set(0, 0, 0);
                Fx.dust(audience, o.at, Ui.colorOf(o.result.stars()), 1.2f, 10, 0.2);
                Fx.sound(audience, o.at, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 0.8f, 0.9f + 0.05f * i);
                if (last && best >= 4) Fx.particle(audience, Fx.END_ROD, ground, 20, 1.2, 0.05);
            }
        }
        if (t > landAt[0] && t % 10 == 5) for (Orb o : orbs) {
            if (o.display == null) continue;
            o.angle += (float) (Math.PI / 2);
            o.push(10);
        }
        for (int i = 0; i < orbs.size(); i++) if (t == revealAt[i]) reveal(orbs.get(i));
        if (t == holdEnd) collect();
        if (t == holdEnd + 9) finish(true);
    }
}
