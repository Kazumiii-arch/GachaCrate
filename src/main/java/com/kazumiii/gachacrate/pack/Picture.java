package com.kazumiii.gachacrate.pack;

import java.util.List;

/**
 * A big picture split into tiles. Each tile is its own font character, with its row's height
 * already built in; {@code dx} is the tile's distance from the picture's left edge (GUI pixels).
 */
public record Picture(List<Tile> tiles) {

    public record Tile(Glyph glyph, int dx) {
    }
}
