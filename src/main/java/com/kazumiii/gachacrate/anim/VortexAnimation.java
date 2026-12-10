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
 * Vortex: orbs pour out of the crate and circle it in a rising spiral that speeds up, the wind
 * turns the best rarity's color, then they fan out into the grid and burst one by one.
 */
public class VortexAnimation extends WorldAnimation {

    private static final int SPIN_START = 6, SPIN_END = 60;
    private final int[] revealAt;
    private final int holdEnd;
    private double phase;

    public VortexAnimation(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        super(player, banner, results, crate);
        revealAt = revealSchedule(SPIN_END + 16);
        holdEnd = revealAt[revealAt.length - 1] + 14 + holdTicks();
    }

    private Location orbit(int i, double h) {
        double a = phase + i * 2 * Math.PI / orbs.size();
        double r = 1.3 - 0.4 * h;
        return center.clone().add(Math.cos(a) * r, 0.2 + h * 1.6, Math.sin(a) * r);
    }

    @Override
    protected void step(int t) {
        if (t == 1) {
            Fx.sound(audience, center, Sound.ITEM_TRIDENT_RIPTIDE_1, 0.8f, 0.7f);
            Fx.sound(audience, center, Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.2f);
        }
        if (t == SPIN_START) for (Orb o : orbs) spawnOrb(o, center, Material.ENDER_PEARL, false);
        if (t >= SPIN_START && t < SPIN_END) {
            double k = (double) (t - SPIN_START) / (SPIN_END - SPIN_START);
            phase += 0.12 + 0.5 * k * k;                  // speeds up
            if (t % 2 == 0) for (int i = 0; i < orbs.size(); i++) {
                Orb o = orbs.get(i);
                o.offsetTo(orbit(i, k));
                o.scale = orbScale() * 0.75f;
                o.angle += 0.6f;
                o.push(2);
            }
            if (t % 2 == 0) {
                org.bukkit.Color wind = t < 40 ? NEUTRAL : Fx.lerp(NEUTRAL, Ui.colorOf(best), (t - 40) / 10.0);
                for (int j = 0; j < 6; j++) {
                    double a = phase * 1.3 + j * Math.PI / 3, h = (t % 20) / 20.0 + j * 0.1;
                    Fx.dust(audience, center.clone().add(Math.cos(a) * (1.5 - h * 0.5), h * 2, Math.sin(a) * (1.5 - h * 0.5)), wind, 1f, 1, 0);
                }
            }
            if (t % 8 == 0) Fx.sound(audience, center, Sound.ENTITY_PHANTOM_FLAP, 0.4f, 0.8f + (float) k);
        }
        if (t == 50) tell(center.clone().add(0, 1, 0));
        if (t == SPIN_END) {                               // fan out into the grid
            for (Orb o : orbs) {
                o.offset.set(0, 0, 0);
                o.scale = orbScale();
                o.push(8);
            }
            Fx.particle(audience, Fx.END_ROD, center.clone().add(0, 1, 0), 30, 0.2, 0.15);
            Fx.sound(audience, center, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1f, 1.2f);
        }
        if (t > SPIN_END + 8 && t % 10 == 5) for (Orb o : orbs) {
            o.angle += (float) (Math.PI / 2);
            o.push(10);
        }
        for (int i = 0; i < orbs.size(); i++) if (t == revealAt[i]) reveal(orbs.get(i));
        if (t == holdEnd) collect();
        if (t == holdEnd + 9) finish(true);
    }
}
