package com.kazumiii.gachacrate.pack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every picture in the pack's font, by name, plus the "space" characters used to move the cursor.
 * Built by {@link PackBuilder}; menus look pictures up here. Missing names return null (menus then
 * simply leave that picture out).
 */
public class Glyphs {

    /** Space characters: one for each power of two, both directions. */
    private final Map<Integer, Character> spaces = new LinkedHashMap<>();
    private final Map<String, Glyph> glyphs = new HashMap<>();
    private final Map<String, Map<Character, Glyph>> digits = new HashMap<>();
    private char next;

    public Glyphs(char spaceStart, char glyphStart) {
        char c = spaceStart;
        for (int p = 1; p <= 1024; p <<= 1) {
            spaces.put(p, c++);
            spaces.put(-p, c++);
        }
        this.next = glyphStart;
    }

    Map<Integer, Character> spaceChars() {
        return spaces;
    }

    char allocate() {
        return next++;
    }

    void put(String name, Glyph g) {
        glyphs.put(name, g);
    }

    void putDigit(String row, char digit, Glyph g) {
        digits.computeIfAbsent(row, r -> new HashMap<>()).put(digit, g);
    }

    public Glyph get(String name) {
        return glyphs.get(name);
    }

    public boolean has(String name) {
        return glyphs.containsKey(name);
    }

    public Glyph digit(String row, char c) {
        Map<Character, Glyph> m = digits.get(row);
        return m == null ? null : m.get(c);
    }

    public int count() {
        return glyphs.size();
    }

    /** Characters that move the cursor by {@code px} (negative = left). */
    public String space(int px) {
        if (px == 0) return "";
        StringBuilder sb = new StringBuilder();
        int sign = px < 0 ? -1 : 1;
        int left = Math.abs(px);
        for (int p = 1024; p >= 1; p >>= 1) {
            while (left >= p) {
                sb.append(spaces.get(sign * p));
                left -= p;
            }
        }
        return sb.toString();
    }
}
