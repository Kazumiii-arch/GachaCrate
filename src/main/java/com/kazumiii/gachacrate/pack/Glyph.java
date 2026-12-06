package com.kazumiii.gachacrate.pack;

/**
 * One picture in the pack's font, drawn by putting its character in a title.
 *
 * @param ch      the private-use character
 * @param advance how far the text cursor moves after it (GUI pixels); -1 if unknown (vanilla textures)
 */
public record Glyph(char ch, int advance) {
}
