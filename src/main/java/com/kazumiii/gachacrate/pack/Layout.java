package com.kazumiii.gachacrate.pack;

/**
 * Where everything sits on the screens, in GUI pixels relative to a 6-row chest's top-left corner.
 * tools/preview.py uses the same numbers to draw mock-ups.
 */
public final class Layout {

    private Layout() {
    }

    // Full-screen background: 384x240, sticking out of the 176x222 chest on every side.
    public static final int BG_X = -104, BG_Y = -9, BG_H = 240;

    // Featured 5-star on the banner screen.
    public static final int SHOW_CARD_X = -96, SHOW_CARD_Y = 26;
    public static final int SHOW_ICON_X = -88, SHOW_ICON_Y = 36;
    public static final int SHOW_ART_X = -90, SHOW_ART_Y = 32;
    public static final int SHOW_STARS_Y = 89, SHOW_CENTER_X = -64;

    // Card on the reveal screen (centered on slot 22).
    public static final int CARD_X = 56, CARD_Y = 20, CARD_H = 84;
    public static final int ICON_X = 64, ICON_Y = 32, ICON_H = 48;
    public static final int ART_X = 62, ART_Y = 26, ART_H = 72;
    public static final int STARS_Y = 83, STARS_H = 12, CENTER_X = 88;
    public static final int BURST_X = 18, BURST_Y = -8, BURST_H = 140;
    public static final int SKIP_X = 151, SKIP_Y = 107;

    // Buttons (3x2 slots each) and their price line.
    public static final int[] LEFT_BUTTON = {37, 38, 39, 46, 47, 48};
    public static final int[] RIGHT_BUTTON = {41, 42, 43, 50, 51, 52};
    public static final int LEFT_CENTER = 52, RIGHT_CENTER = 124, COST_Y = 113;

    // Summary: two rows of five, every other column.
    public static final int[] SUMMARY_SLOTS = {0, 2, 4, 6, 8, 18, 20, 22, 24, 26};
    public static final int SLOT_FRAME_H = 22;

    // Title line: the title text's top is y=6.
    public static final int TITLE_GEM_Y = 5;

    /** Ascent that puts a picture's top edge at chest y (titles draw text with its top at y=6). */
    public static int ascent(int chestY) {
        return 13 - chestY;
    }

    public static int slotX(int slot) {
        return 8 + 18 * (slot % 9);
    }

    public static int slotY(int slot) {
        return 18 + 18 * (slot / 9);
    }

    // On-screen title (the big text in the middle of the screen).
    /** Title: drawn 4x, text top at y=-10 -> ascent centers a picture of height h on the screen. */
    public static int titleAscent(int h) {
        return h / 2 - 3;
    }

    /** Subtitle: drawn 2x, text top at y=5. */
    public static int subtitleAscent(int h) {
        return h / 2 + 12;
    }
}
