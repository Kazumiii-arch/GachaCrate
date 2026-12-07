package com.kazumiii.gachacrate.pack;

/**
 * Builds an inventory title that draws pictures at exact spots.
 * Positions are in GUI pixels relative to the chest's top-left corner (the title starts at x=8).
 * Pictures are placed with "space" characters that move the text cursor left or right.
 */
public class Canvas {

    private final Glyphs glyphs;
    private final StringBuilder out = new StringBuilder("§f");
    private int x = 8;          // where the cursor is now (chest x)
    private boolean unknown;    // a picture with an unknown width was drawn: nothing may follow

    public Canvas(Glyphs glyphs) {
        this.glyphs = glyphs;
    }

    /** Moves the cursor to chest x. */
    public Canvas at(int chestX) {
        if (unknown) throw new IllegalStateException("nothing can follow a picture with an unknown width");
        out.append(glyphs.space(chestX - x));
        x = chestX;
        return this;
    }

    /** Draws a picture at chest x (its height and y were fixed when it was registered). */
    public Canvas draw(Glyph g, int chestX) {
        if (g == null) return this;
        at(chestX);
        out.append(g.ch());
        if (g.advance() < 0) unknown = true;
        else x += g.advance();
        return this;
    }

    /** Draws a tiled picture with its left edge at chest x. */
    public Canvas draw(Picture p, int chestX) {
        if (p == null) return this;
        for (Picture.Tile t : p.tiles()) draw(t.glyph(), chestX + t.dx());
        return this;
    }

    /** Writes normal text (already colored with §) at chest x on the title line. */
    public Canvas text(String legacy, int chestX) {
        at(chestX);
        out.append(legacy).append("§f");
        x += TextWidth.of(legacy);
        return this;
    }

    /** Text centered on chest x. */
    public Canvas centered(String legacy, int centerX) {
        return text(legacy, centerX - TextWidth.of(legacy) / 2);
    }

    /** Text that ends at chest x. */
    public Canvas right(String legacy, int endX) {
        return text(legacy, endX - TextWidth.of(legacy));
    }

    /** Big number made of the pack's digit pictures, drawn on a fixed line (see Glyphs#digits). */
    public Canvas digits(String row, String number, int chestX) {
        at(chestX);
        for (char c : number.toCharArray()) {
            Glyph g = glyphs.digit(row, c);
            if (g == null) continue;
            out.append(g.ch());
            x += g.advance();
        }
        return this;
    }

    public int width(String row, String number) {
        int w = 0;
        for (char c : number.toCharArray()) {
            Glyph g = glyphs.digit(row, c);
            if (g != null) w += g.advance();
        }
        return w;
    }

    public String build() {
        return out.toString();
    }
}
