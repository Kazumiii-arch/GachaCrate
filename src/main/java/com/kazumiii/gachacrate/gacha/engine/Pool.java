package com.kazumiii.gachacrate.gacha.engine;

/** How many rewards a banner has of each kind, so the engine never picks an empty tier. */
public record Pool(int featured5, int other5, int featured4, int other4, int three) {

    boolean has5() { return featured5 + other5 > 0; }
    boolean has4() { return featured4 + other4 > 0; }
    boolean has3() { return three > 0; }
    public boolean isEmpty() { return !has5() && !has4() && !has3(); }
}
