package com.kazumiii.gachacrate.gacha.engine;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** The odds players are promised. Runs on every build. */
class PullEngineTest {

    private final Rules rules = new Rules();
    private final Pool limited = new Pool(1, 7, 3, 18, 13);

    @Test
    void fiveStarRateAndHardPity() {
        Random rnd = new Random(7);
        PityState s = new PityState();
        int n = 2_000_000, fives = 0, longest = 0;
        for (int i = 0; i < n; i++) {
            Outcome o = PullEngine.pull(rules, limited, s, rnd::nextDouble);
            if (o.stars() == 5) {
                fives++;
                longest = Math.max(longest, o.pullNumber());
            }
        }
        double rate = 100.0 * fives / n;
        assertTrue(rate > 1.5 && rate < 1.7, "5-star rate " + rate);
        assertTrue(longest <= rules.hardPity5, "waited " + longest);
    }

    @Test
    void fourStarEveryTenPulls() {
        Random rnd = new Random(8);
        PityState s = new PityState();
        int since = 0;
        for (int i = 0; i < 500_000; i++) {
            Outcome o = PullEngine.pull(rules, limited, s, rnd::nextDouble);
            since++;
            if (o.stars() >= 4) since = 0;
            assertTrue(since < rules.hardPity4, "no 4-star for " + since + " pulls");
        }
    }

    @Test
    void fiftyFiftyAndGuarantee() {
        Random rnd = new Random(9);
        PityState s = new PityState();
        int fives = 0, featured = 0;
        boolean lastLost = false;
        for (int i = 0; i < 2_000_000; i++) {
            Outcome o = PullEngine.pull(rules, limited, s, rnd::nextDouble);
            if (o.stars() != 5) continue;
            fives++;
            if (o.featured()) featured++;
            assertFalse(lastLost && o.lostFiftyFifty(), "lost the 50/50 twice in a row");
            lastLost = o.lostFiftyFifty();
        }
        double share = 100.0 * featured / fives;
        assertTrue(share > 64 && share < 69, "featured share " + share);
    }

    @Test
    void standardBannerHasNoFeatured() {
        Random rnd = new Random(10);
        PityState s = new PityState();
        Pool standard = new Pool(0, 8, 0, 21, 13);
        for (int i = 0; i < 100_000; i++) {
            assertFalse(PullEngine.pull(rules, standard, s, rnd::nextDouble).featured());
        }
    }

    @Test
    void smallPoolsAlwaysGiveSomething() {
        PityState s = new PityState();
        assertEquals(5, PullEngine.pull(rules, new Pool(1, 0, 0, 0, 0), s, () -> 0.99).stars());
        assertEquals(3, PullEngine.pull(rules, new Pool(0, 0, 0, 0, 4), s, () -> 0.0).stars());
        assertThrows(IllegalStateException.class, () -> PullEngine.pull(rules, new Pool(0, 0, 0, 0, 0), s, () -> 0.5));
    }

    @Test
    void softPityRaisesTheChance() {
        assertEquals(0.6, rules.chance5(1), 1e-9);
        assertEquals(0.6, rules.chance5(73), 1e-9);
        assertEquals(6.6, rules.chance5(74), 1e-9);
        assertEquals(100, rules.chance5(90), 1e-9);
    }
}
