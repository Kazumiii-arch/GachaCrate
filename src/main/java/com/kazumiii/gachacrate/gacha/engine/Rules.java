package com.kazumiii.gachacrate.gacha.engine;

/**
 * The odds of a banner. Defaults follow the usual gacha-game numbers:
 * 0.6% for a 5-star, 5.1% for a 4-star, soft pity from pull 74, a guaranteed 5-star at 90,
 * a 4-star or better at least every 10 pulls, and a 50/50 for the featured reward.
 */
public final class Rules {

    /** Base chance of a 5-star, in percent. */
    public double rate5 = 0.6;
    /** Base chance of a 4-star, in percent. */
    public double rate4 = 5.1;
    /** From this pull on, the 5-star chance rises by {@link #softStep5} each pull. */
    public int softPity5 = 74;
    /** The pull that always gives a 5-star. */
    public int hardPity5 = 90;
    /** How much the 5-star chance rises per pull during soft pity, in percent. */
    public double softStep5 = 6.0;
    /** From this pull on, the 4-star chance rises by {@link #softStep4} each pull. */
    public int softPity4 = 9;
    /** How much the 4-star chance rises per pull during its soft pity, in percent. */
    public double softStep4 = 51.0;
    /** A 4-star (or better) is guaranteed at least every this many pulls. */
    public int hardPity4 = 10;
    /** Chance that a 5-star is the featured one, in percent (the "50/50"). */
    public double featured5 = 50;
    /** Chance that a 4-star is a featured one, in percent. */
    public double featured4 = 50;
    /** After losing the 50/50, the next 5-star (or 4-star) is the featured one. */
    public boolean guarantee = true;

    public Rules copy() {
        Rules r = new Rules();
        r.rate5 = rate5; r.rate4 = rate4; r.softPity5 = softPity5; r.hardPity5 = hardPity5; r.softStep5 = softStep5;
        r.softPity4 = softPity4; r.softStep4 = softStep4; r.hardPity4 = hardPity4; r.featured5 = featured5; r.featured4 = featured4; r.guarantee = guarantee;
        return r;
    }

    /** Keeps numbers in sane ranges so a typo in banners.yml can't break the odds. */
    public Rules clamp() {
        rate5 = clamp(rate5, 0, 100);
        rate4 = clamp(rate4, 0, 100 - rate5);
        hardPity5 = (int) clamp(hardPity5, 1, 1000);
        softPity5 = (int) clamp(softPity5, 1, hardPity5);
        softStep5 = clamp(softStep5, 0, 100);
        hardPity4 = (int) clamp(hardPity4, 1, 1000);
        softPity4 = (int) clamp(softPity4, 1, hardPity4);
        softStep4 = clamp(softStep4, 0, 100);
        featured5 = clamp(featured5, 0, 100);
        featured4 = clamp(featured4, 0, 100);
        return this;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Chance of a 4-star on the given pull number since the last 4-star or better. */
    public double chance4(int pullNumber) {
        if (pullNumber >= hardPity4) return 100;
        if (pullNumber >= softPity4) return Math.min(100, rate4 + (pullNumber - softPity4 + 1) * softStep4);
        return rate4;
    }

    /** Chance of a 5-star on the given pull number since the last 5-star (1 = first pull). */
    public double chance5(int pullNumber) {
        if (pullNumber >= hardPity5) return 100;
        if (pullNumber >= softPity5) return Math.min(100, rate5 + (pullNumber - softPity5 + 1) * softStep5);
        return rate5;
    }
}
