package com.kazumiii.gachacrate.gacha.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OddsTest {

    @Test
    void defaultOddsMatchTheSimulation() {
        Rules r = new Rules();
        assertEquals(62.3, Odds.averagePulls5(r), 0.1);
        assertEquals(1.605, Odds.consolidated5(r), 0.01);
        assertEquals(66.7, Odds.featuredShare5(r), 0.1);
        assertTrue(Odds.averagePulls4(r) < 10);
    }

    @Test
    void noPityMeansBaseRate() {
        Rules r = new Rules();
        r.rate5 = 10;
        r.softPity5 = 10_000;
        r.hardPity5 = 10_000;
        assertEquals(10.0, Odds.consolidated5(r), 0.01);
    }
}
