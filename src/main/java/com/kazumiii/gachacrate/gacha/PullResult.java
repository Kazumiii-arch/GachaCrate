package com.kazumiii.gachacrate.gacha;

/** One pulled reward, ready to show. */
public record PullResult(GachaReward reward, int stars, boolean featured, boolean lostFiftyFifty, int pity) {
}
