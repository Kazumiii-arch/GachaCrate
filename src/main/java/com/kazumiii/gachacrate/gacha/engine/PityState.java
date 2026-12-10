package com.kazumiii.gachacrate.gacha.engine;

/** A player's progress on one pity group (banners can share a group, like "limited"). */
public final class PityState {

    /** Pulls since the last 5-star. */
    public int pity5;
    /** Pulls since the last 4-star or better. */
    public int pity4;
    /** Lost the last 5-star 50/50, so the next 5-star is the featured one. */
    public boolean guaranteed5;
    /** Lost the last 4-star 50/50, so the next 4-star is a featured one. */
    public boolean guaranteed4;
    /** All pulls ever made in this group. */
    public long total;

    public PityState copy() {
        PityState s = new PityState();
        s.pity5 = pity5; s.pity4 = pity4; s.guaranteed5 = guaranteed5; s.guaranteed4 = guaranteed4; s.total = total;
        return s;
    }
}
