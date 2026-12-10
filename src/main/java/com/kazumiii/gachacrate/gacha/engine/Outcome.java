package com.kazumiii.gachacrate.gacha.engine;

/**
 * What one pull gave, before a concrete reward is picked.
 *
 * @param stars     3, 4 or 5
 * @param featured  the reward must come from the banner's featured list
 * @param lostFiftyFifty a 5-star or 4-star that lost the 50/50 (the next one is guaranteed)
 * @param pullNumber pulls since the previous 5-star when this happened (1 = first pull)
 */
public record Outcome(int stars, boolean featured, boolean lostFiftyFifty, int pullNumber) {
}
