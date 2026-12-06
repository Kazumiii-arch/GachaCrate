package com.kazumiii.gachacrate.gacha.engine;

/**
 * The real odds once pity is counted in, worked out exactly (no simulation).
 * Shown on the rates screen, like the "consolidated rate" in big gacha games.
 */
public final class Odds {

    private Odds() {
    }

    /** Average number of pulls to get a 5-star. */
    public static double averagePulls5(Rules rules) {
        return average(rules.hardPity5, n -> rules.chance5(n));
    }

    /** Average number of pulls to get a 4-star or better. */
    public static double averagePulls4(Rules rules) {
        return average(rules.hardPity4, n -> rules.chance4(n));
    }

    /** Chance per pull of a 5-star, pity included, in percent. */
    public static double consolidated5(Rules rules) {
        return 100.0 / averagePulls5(rules);
    }

    /** Chance that a 5-star is the featured one, with the guarantee counted in, in percent. */
    public static double featuredShare5(Rules rules) {
        double p = rules.featured5 / 100.0;
        if (!rules.guarantee) return p * 100;
        // Win: featured. Lose: next one is featured. Featured per 5-star = 1 / (2 - p).
        return 100.0 / (2 - p);
    }

    private static double average(int hard, java.util.function.IntToDoubleFunction chance) {
        double expected = 0, survive = 1;
        int limit = Math.max(1, hard);
        for (int n = 1; n <= limit; n++) {
            double c = Math.max(0, Math.min(100, chance.applyAsDouble(n))) / 100.0;
            if (n == limit) c = 1;
            expected += n * survive * c;
            survive *= 1 - c;
            if (survive <= 0) break;
        }
        return expected;
    }
}
