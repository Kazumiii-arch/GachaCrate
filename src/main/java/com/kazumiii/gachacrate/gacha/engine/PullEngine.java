package com.kazumiii.gachacrate.gacha.engine;

import java.util.function.DoubleSupplier;

/**
 * The gacha math, with no Minecraft code so it can be tested on its own.
 *
 * <p>Each pull:
 * <ol>
 *   <li>The 5-star chance follows {@link Rules#chance5(int)}: the base rate, rising during soft pity,
 *       100% at hard pity.</li>
 *   <li>Otherwise a 4-star at the base rate, or for sure when {@link Rules#hardPity4} pulls passed.</li>
 *   <li>Otherwise a 3-star.</li>
 *   <li>A 5-star or 4-star on a banner with featured rewards is featured with the 50/50 chance,
 *       or for sure if the last one lost (when guarantees are on).</li>
 * </ol>
 * Tiers with no rewards in the pool are skipped downwards, so a pull always gives something.
 */
public final class PullEngine {

    private PullEngine() {
    }

    /** One pull. Updates {@code state}. {@code random} returns numbers in [0, 1). */
    public static Outcome pull(Rules rules, Pool pool, PityState state, DoubleSupplier random) {
        if (pool.isEmpty()) throw new IllegalStateException("This banner has no rewards.");
        state.pity5++;
        state.pity4++;
        state.total++;
        int pullNumber = state.pity5;

        double roll = random.getAsDouble() * 100;
        double c5 = rules.chance5(state.pity5);
        double c4 = rules.chance4(state.pity4);

        int stars;
        if (roll < c5 && pool.has5()) {
            stars = 5;
        } else if ((c4 >= 100 || roll < c5 + c4) && pool.has4()) {
            stars = 4;
        } else if (pool.has3()) {
            stars = 3;
        } else {
            // A tiny pool (e.g. only 5-stars): fall back to whatever exists.
            stars = pool.has4() ? 4 : 5;
        }

        boolean featured = false;
        boolean lost = false;
        if (stars == 5) {
            if (pool.featured5() > 0) {
                if (pool.other5() == 0 || (rules.guarantee && state.guaranteed5)
                        || random.getAsDouble() * 100 < rules.featured5) {
                    featured = true;
                    state.guaranteed5 = false;
                } else {
                    lost = true;
                    state.guaranteed5 = rules.guarantee;
                }
            }
            state.pity5 = 0;
            state.pity4 = 0;
        } else if (stars == 4) {
            if (pool.featured4() > 0) {
                if (pool.other4() == 0 || (rules.guarantee && state.guaranteed4)
                        || random.getAsDouble() * 100 < rules.featured4) {
                    featured = true;
                    state.guaranteed4 = false;
                } else {
                    lost = true;
                    state.guaranteed4 = rules.guarantee;
                }
            }
            state.pity4 = 0;
        }
        return new Outcome(stars, featured, lost, pullNumber);
    }
}
