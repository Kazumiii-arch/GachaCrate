package com.kazumiii.gachacrate.holograms;

/** Turns '&' color codes into MiniMessage tags (FancyHolograms uses MiniMessage). */
public final class MiniColors {

    private MiniColors() {
    }

    private static final String[] NAMES = {
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};

    public static String fromLegacy(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c == '&' || c == '§') && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                int idx = "0123456789abcdef".indexOf(code);
                String tag = idx >= 0 ? "<reset><" + NAMES[idx] + ">" : switch (code) {
                    case 'l' -> "<bold>";
                    case 'o' -> "<italic>";
                    case 'n' -> "<underlined>";
                    case 'm' -> "<strikethrough>";
                    case 'k' -> "<obfuscated>";
                    case 'r' -> "<reset>";
                    default -> null;
                };
                if (code == '#' && i + 7 < text.length()) {   // &#RRGGBB
                    out.append("<reset><#").append(text, i + 2, i + 8).append('>');
                    i += 7;
                    continue;
                }
                if (tag != null) {
                    out.append(tag);
                    i++;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }
}
