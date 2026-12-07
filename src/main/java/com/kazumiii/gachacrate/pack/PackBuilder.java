package com.kazumiii.gachacrate.pack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.Material;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static com.kazumiii.gachacrate.pack.Layout.*;

/**
 * Builds the resource pack: the built-in UI pictures, the server's own art (banners, reveal
 * background, optional reward cards) and a font that maps characters to those pictures.
 * Runs off the main thread; it only uses the snapshot it is given.
 */
public class PackBuilder {

    public static final int INVISIBLE_MODEL = 52001;
    private static final int ART_W = 480, ART_HEIGHT = 300;
    static final String[] COLORS = {"blue", "purple", "gold"};   // 3, 4, 5 stars

    /** What the pack needs to know about the server's content. */
    public record Snapshot(List<BannerArt> banners, List<RewardArt> rewards, File artFolder,
                           char spaceStart, char glyphStart, String description) {
    }

    public record BannerArt(String id, String art) {
    }

    public record RewardArt(String id, Material material, String card) {
    }

    /** The finished pack. */
    public record Result(byte[] zip, byte[] sha1, String sha1Hex, Glyphs glyphs, List<String> warnings) {
    }

    private final Snapshot snap;
    private final Glyphs glyphs;
    private final JsonArray providers = new JsonArray();
    private final Map<String, byte[]> files = new LinkedHashMap<>();
    private final List<String> warnings = new ArrayList<>();

    public PackBuilder(Snapshot snap) {
        this.snap = snap;
        this.glyphs = new Glyphs(snap.spaceStart(), snap.glyphStart());
    }

    public Result build() throws IOException {
        // ---- spaces
        JsonObject space = new JsonObject();
        space.addProperty("type", "space");
        JsonObject adv = new JsonObject();
        for (Map.Entry<Integer, Character> e : glyphs.spaceChars().entrySet()) adv.addProperty(String.valueOf(e.getValue()), e.getKey());
        space.add("advances", adv);
        providers.add(space);

        // ---- backgrounds: the server's art (stored once, 1.25x) with sharp 2x frames drawn on top
        BufferedImage reveal = art("reveal");
        if (reveal == null) {
            warnings.add("No art/reveal.png; the reveal screen has a plain background.");
            reveal = new BufferedImage(16, 10, BufferedImage.TYPE_INT_ARGB);
        }
        picture("art:reveal", cover(reveal, ART_W, ART_HEIGHT), BG_H, ascent(BG_Y));
        for (BannerArt b : snap.banners()) {
            String name = b.art() == null ? b.id() : b.art();
            BufferedImage a = art("banners/" + name);
            if (a == null) {
                warnings.add("No picture for banner '" + b.id() + "' (art/banners/" + name + ".png); using the reveal background.");
                glyphs.putPicture("art:banner:" + b.id(), glyphs.picture("art:reveal"));
                continue;
            }
            picture("art:banner:" + b.id(), cover(a, ART_W, ART_HEIGHT), BG_H, ascent(BG_Y));
        }
        for (String chrome : new String[]{"chrome_banner", "chrome_reveal", "chrome_summary_1", "chrome_summary_10"}) {
            picture(chrome, ui(chrome), BG_H, ascent(BG_Y));
        }

        // ---- cards, stars, bursts, slot frames
        for (int s = 3; s <= 5; s++) {
            String c = COLORS[s - 3];
            glyph("card:" + c + "@reveal", ui("card_" + c), CARD_H, ascent(CARD_Y));
            for (int n = 1; n <= 5; n++) glyph("stars:" + n + ":" + c + "@reveal", ui("stars_" + n + "_" + c), STARS_H, ascent(STARS_Y));
            glyph("slot:" + c + "@row0", ui("slot_" + c), SLOT_FRAME_H, ascent(slotY(0) - 3));
            glyph("slot:" + c + "@row2", ui("slot_" + c), SLOT_FRAME_H, ascent(slotY(18) - 3));
            if (s > 3) for (int f = 0; f < 4; f++) glyph("burst:" + c + ":" + f, ui("burst_" + c + "_" + f), BURST_H, ascent(BURST_Y));
            for (int f = 0; f < 10; f++) picture("meteor:" + c + ":" + f, ui("meteor_" + c + "_" + f), 200, subtitleAscent(200));
        }
        glyph("card:gold@banner", ui("card_gold"), CARD_H, ascent(SHOW_CARD_Y));
        glyph("stars:5:gold@banner", ui("stars_5_gold"), STARS_H, ascent(SHOW_STARS_Y));
        glyph("skip", ui("skip"), 18, ascent(SKIP_Y));
        picture("overlay_dark", ui("overlay_dark"), 256, titleAscent(256));
        picture("overlay_flash", ui("overlay_flash"), 256, titleAscent(256));
        BufferedImage gem = ui("gem");
        glyph("gem@title", gem, 9, ascent(TITLE_GEM_Y));
        glyph("gem@cost", gem, 9, ascent(COST_Y));
        for (char d : "0123456789,".toCharArray()) {
            BufferedImage img = ui("digit_" + (d == ',' ? "comma" : String.valueOf(d)));
            String file = texture("digit_" + (d == ',' ? "comma" : String.valueOf(d)), img);
            char ch = glyphs.allocate();
            provider(file, ch, 9, ascent(COST_Y));
            glyphs.putDigit("cost", d, new Glyph(ch, advance(img, 9)));
        }

        // ---- reward pictures: the server's card art, or the item's own texture shown big
        Set<Material> icons = new TreeSet<>();
        for (RewardArt r : snap.rewards()) {
            BufferedImage card = r.card() == null ? null : art("cards/" + r.card());
            if (card != null) {
                BufferedImage fitted = cover(card, 104, 144);
                glyph("cardart:" + r.id() + "@reveal", fitted, ART_H, ascent(ART_Y));
                glyph("cardart:" + r.id() + "@banner", fitted, ART_H, ascent(SHOW_ART_Y));
            } else if (r.material() != null && VanillaIcons.texture(r.material()) != null) {
                icons.add(r.material());
            }
        }
        for (Material m : icons) {
            String tex = VanillaIcons.texture(m);
            vanilla("icon:" + m.name() + "@reveal", tex, ICON_H, ascent(ICON_Y));
            vanilla("icon:" + m.name() + "@banner", tex, ICON_H, ascent(SHOW_ICON_Y));
        }

        // ---- font, invisible item model, pack.mcmeta
        JsonObject font = new JsonObject();
        font.add("providers", providers);
        Gson gson = new GsonBuilder().disableHtmlEscaping().create();
        files.put("assets/minecraft/font/default.json", gson.toJson(font).getBytes(StandardCharsets.UTF_8));
        invisibleItem();
        files.put("pack.mcmeta", mcmeta().getBytes(StandardCharsets.UTF_8));
        BufferedImage icon = ui("gem");
        files.put("pack.png", png(scale(icon, 64, 64)));

        byte[] zip = zip();
        byte[] sha1;
        try {
            sha1 = MessageDigest.getInstance("SHA-1").digest(zip);
        } catch (Exception e) {
            throw new IOException(e);
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : sha1) hex.append(String.format("%02x", b));
        return new Result(zip, sha1, hex.toString(), glyphs, warnings);
    }

    // ------------------------------------------------------------------ pieces
    private String mcmeta() {
        // pack_format 22 = 1.20.4; supported_formats/min/max let 1.20.4 through 1.21.x load it without a warning.
        return "{\n  \"pack\": {\n    \"pack_format\": 22,\n    \"supported_formats\": [22, 999],\n"
                + "    \"min_format\": 22,\n    \"max_format\": 999,\n    \"description\": "
                + new Gson().toJson(snap.description()) + "\n  }\n}\n";
    }

    private void invisibleItem() throws IOException {
        // A see-through item for clickable areas over pictures. Uses structure_void, which normal play never shows.
        files.put("assets/gachacrate/textures/item/invisible.png", png(ui("invisible")));
        files.put("assets/gachacrate/models/item/invisible.json",
                "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"gachacrate:item/invisible\"}}".getBytes(StandardCharsets.UTF_8));
        // 1.20.4 - 1.21.3
        files.put("assets/minecraft/models/item/structure_void.json",
                ("{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft:item/structure_void\"},"
                        + "\"overrides\":[{\"predicate\":{\"custom_model_data\":" + INVISIBLE_MODEL + "},\"model\":\"gachacrate:item/invisible\"}]}")
                        .getBytes(StandardCharsets.UTF_8));
        // 1.21.4+
        files.put("assets/minecraft/items/structure_void.json",
                ("{\"model\":{\"type\":\"minecraft:range_dispatch\",\"property\":\"minecraft:custom_model_data\",\"index\":0,"
                        + "\"entries\":[{\"threshold\":" + INVISIBLE_MODEL + ",\"model\":{\"type\":\"minecraft:model\",\"model\":\"gachacrate:item/invisible\"}},"
                        + "{\"threshold\":" + (INVISIBLE_MODEL + 1) + ",\"model\":{\"type\":\"minecraft:model\",\"model\":\"minecraft:item/structure_void\"}}],"
                        + "\"fallback\":{\"type\":\"minecraft:model\",\"model\":\"minecraft:item/structure_void\"}}}")
                        .getBytes(StandardCharsets.UTF_8));
    }

    private void glyph(String name, BufferedImage img, int height, int ascent) throws IOException {
        if (img == null) {
            warnings.add("Missing built-in picture for " + name);
            return;
        }
        String file = texture(name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]", "_"), img);
        char ch = glyphs.allocate();
        provider(file, ch, height, Math.min(ascent, height));
        glyphs.put(name, new Glyph(ch, advance(img, height)));
    }

    /** Biggest tile Minecraft keeps (its font atlas is 256x256; a little margin to be safe). */
    static final int MAX_TILE = 248;

    /**
     * Registers a big picture as tiles of at most MAX_TILE texture pixels.
     *
     * @param height    the whole picture's height on screen (GUI pixels)
     * @param topAscent ascent that puts the picture's top edge where it belongs
     */
    private void picture(String name, BufferedImage img, int height, int topAscent) throws IOException {
        if (img == null) {
            warnings.add("Missing built-in picture for " + name);
            return;
        }
        double k = (double) img.getHeight() / height;              // texture pixels per GUI pixel
        int cols = (img.getWidth() + MAX_TILE - 1) / MAX_TILE;
        int rows = (img.getHeight() + MAX_TILE - 1) / MAX_TILE;
        String base = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        List<Picture.Tile> tiles = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            int ty0 = (int) Math.round((double) r * img.getHeight() / rows), ty1 = (int) Math.round((double) (r + 1) * img.getHeight() / rows);
            int gy0 = (int) Math.round(ty0 / k), gy1 = (int) Math.round(ty1 / k);
            for (int c = 0; c < cols; c++) {
                int tx0 = (int) Math.round((double) c * img.getWidth() / cols), tx1 = (int) Math.round((double) (c + 1) * img.getWidth() / cols);
                BufferedImage tile = new BufferedImage(tx1 - tx0, ty1 - ty0, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = tile.createGraphics();
                g.drawImage(img, -tx0, -ty0, null);
                g.dispose();
                // A nearly invisible pixel in the last column makes Minecraft measure the full tile width,
                // so the tiles always line up edge to edge.
                int corner = tile.getRGB(tile.getWidth() - 1, 0);
                if ((corner >>> 24) == 0) tile.setRGB(tile.getWidth() - 1, 0, 0x01000000);
                int h = gy1 - gy0;
                String file = texture(base + "_" + r + "_" + c, tile);
                char ch = glyphs.allocate();
                int ascent = topAscent - gy0;
                provider(file, ch, h, Math.min(ascent, h));
                tiles.add(new Picture.Tile(new Glyph(ch, advance(tile, h)), (int) Math.round(tx0 / k)));
            }
        }
        glyphs.putPicture(name, new Picture(tiles));
    }

    private void vanilla(String name, String file, int height, int ascent) {
        char ch = glyphs.allocate();
        provider(file, ch, height, Math.min(ascent, height));
        glyphs.put(name, new Glyph(ch, -1));
    }

    private void provider(String file, char ch, int height, int ascent) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "bitmap");
        p.addProperty("file", file);
        p.addProperty("height", height);
        p.addProperty("ascent", ascent);
        JsonArray chars = new JsonArray();
        chars.add(String.valueOf(ch));
        p.add("chars", chars);
        providers.add(p);
    }

    /** Stores a texture once and returns its font path. */
    private String texture(String name, BufferedImage img) throws IOException {
        String path = "assets/gachacrate/textures/gui/" + name + ".png";
        if (!files.containsKey(path)) files.put(path, png(img));
        return "gachacrate:gui/" + name + ".png";
    }

    /** Text cursor advance after a picture, worked out the same way Minecraft does. */
    static int advance(BufferedImage img, int height) {
        int actual = 0;
        outer:
        for (int x = img.getWidth() - 1; x >= 0; x--) {
            for (int y = 0; y < img.getHeight(); y++) {
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    actual = x + 1;
                    break outer;
                }
            }
        }
        float scale = (float) height / (float) img.getHeight();
        return (int) (0.5D + (double) ((float) actual * scale)) + 1;
    }

    // ------------------------------------------------------------------ images
    static BufferedImage cover(BufferedImage src, int w, int h) {
        double r = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int sw = (int) Math.ceil(src.getWidth() * r), sh = (int) Math.ceil(src.getHeight() * r);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        quality(g);
        g.drawImage(stepDown(src, sw, sh), (w - sw) / 2, (h - sh) / 2, null);
        g.dispose();
        return out;
    }

    private static BufferedImage scale(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        quality(g);
        g.drawImage(stepDown(src, w, h), 0, 0, null);
        g.dispose();
        return out;
    }

    /** Halves the size step by step before the last resize, so big pictures stay smooth. */
    private static BufferedImage stepDown(BufferedImage src, int w, int h) {
        BufferedImage cur = src;
        while (cur.getWidth() / 2 >= w && cur.getHeight() / 2 >= h) {
            BufferedImage half = new BufferedImage(cur.getWidth() / 2, cur.getHeight() / 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = half.createGraphics();
            quality(g);
            g.drawImage(cur, 0, 0, half.getWidth(), half.getHeight(), null);
            g.dispose();
            cur = half;
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        quality(g);
        g.drawImage(cur, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    /** A built-in UI picture from the plugin jar. */
    static BufferedImage ui(String name) throws IOException {
        try (InputStream in = PackBuilder.class.getResourceAsStream("/pack/ui/" + name + ".png")) {
            return in == null ? null : ImageIO.read(in);
        }
    }

    /** A picture from plugins/GachaCrate/art (png, jpg or jpeg), or null. */
    private BufferedImage art(String name) {
        for (String ext : new String[]{".png", ".jpg", ".jpeg"}) {
            File f = new File(snap.artFolder(), name + ext);
            if (!f.isFile()) continue;
            try {
                BufferedImage img = ImageIO.read(f);
                if (img != null) return img;
                warnings.add("Couldn't read " + f.getName() + " (not a picture?)");
            } catch (IOException e) {
                warnings.add("Couldn't read " + f.getName() + ": " + e.getMessage());
            }
        }
        return null;
    }

    private static byte[] png(BufferedImage img) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private byte[] zip() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, byte[]> e : files.entrySet()) {
                ZipEntry entry = new ZipEntry(e.getKey());
                entry.setTime(0);   // same content = same zip = same hash, so players don't re-download
                zip.putNextEntry(entry);
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
}
