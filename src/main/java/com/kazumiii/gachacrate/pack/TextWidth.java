package com.kazumiii.gachacrate.pack;

/** Width of text in Minecraft's default font (GUI pixels), for centering text in titles. */
public final class TextWidth {

    private TextWidth() {
    }

    public static int of(String legacy) {
        int w = 0;
        boolean bold = false;
        for (int i = 0; i < legacy.length(); i++) {
            char c = legacy.charAt(i);
            if (c == '§' && i + 1 < legacy.length()) {
                char code = Character.toLowerCase(legacy.charAt(++i));
                if (code == 'l') bold = true;
                else if ((code >= '0' && code <= '9') || (code >= 'a' && code <= 'f') || code == 'r' || code == 'x') bold = false;
                continue;
            }
            w += advance(c) + (bold && c != ' ' ? 1 : 0);
        }
        return w;
    }

    static int advance(char c) {
        switch (c) {
            case ' ': return 4;
            case '!': case '\'': case ',': case '.': case ':': case ';': case 'i': case '|': return 2;
            case 'l': case '`': return 3;
            case '"': case '(': case ')': case '*': case 'I': case '[': case ']': case 't': case '{': case '}': return 4;
            case '<': case '>': case 'f': case 'k': return 5;
            case '@': case '~': return 7;
            default: return 6;
        }
    }
}
