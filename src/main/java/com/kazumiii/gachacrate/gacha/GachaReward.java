package com.kazumiii.gachacrate.gacha;

import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Something a pull can give: an item, or commands run from the console (ranks, money, kits...).
 * Rewards live in rewards.yml and banners list them by id.
 */
public class GachaReward {

    public enum Kind { ITEM, COMMAND }

    private final String id;
    private String name;            // with '&' colors; null = item's own name
    private int stars;              // 3, 4 or 5
    private Kind kind;
    private ItemStack item;         // ITEM: what the player gets
    private final List<String> commands = new ArrayList<>(); // COMMAND: %player% is replaced
    private ItemStack icon;         // COMMAND: what menus show
    private String card;            // picture in the resource pack (cards/<card>.png), optional
    private final List<String> description = new ArrayList<>();

    public GachaReward(String id, int stars, Kind kind) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.stars = clampStars(stars);
        this.kind = kind;
    }

    public static int clampStars(int stars) {
        return Math.max(3, Math.min(5, stars));
    }

    // --- getters / setters ---------------------------------------------------
    public String getId() { return id; }
    public int getStars() { return stars; }
    public void setStars(int stars) { this.stars = clampStars(stars); }
    public Kind getKind() { return kind; }
    public void setKind(Kind kind) { this.kind = kind; }
    public ItemStack getItem() { return item == null ? null : item.clone(); }
    public void setItem(ItemStack item) { this.item = item == null ? null : item.clone(); }
    public List<String> getCommands() { return commands; }
    public ItemStack getIcon() { return icon == null ? null : icon.clone(); }
    public void setIcon(ItemStack icon) { this.icon = icon == null ? null : icon.clone(); }
    public String getCard() { return card; }
    public void setCard(String card) { this.card = card == null || card.isBlank() ? null : card.toLowerCase(Locale.ROOT); }
    public List<String> getDescription() { return description; }
    public String getRawName() { return name; }
    public void setName(String name) { this.name = name == null || name.isBlank() ? null : name; }

    /** True if this reward can actually be given. */
    public boolean isValid() {
        if (kind == Kind.ITEM) return item != null && item.getType() != Material.AIR;
        return !commands.isEmpty();
    }

    /** "&6" for 5-stars, "&d" for 4-stars, "&b" for 3-stars. */
    public static String starColor(int stars) {
        return switch (stars) {
            case 5 -> "&6";
            case 4 -> "&d";
            default -> "&b";
        };
    }

    public static String starText(int stars) {
        return "★".repeat(stars);
    }

    /** The colored name players see. */
    public String getDisplayName() {
        if (name != null) return Text.color(name);
        ItemStack base = baseItem();
        ItemMeta meta = base == null ? null : base.getItemMeta();
        if (meta != null && meta.hasDisplayName()) return meta.getDisplayName();
        String pretty = base == null ? id : pretty(base.getType());
        if (base != null && base.getAmount() > 1) pretty = base.getAmount() + "x " + pretty;
        return Text.color(starColor(stars) + pretty);
    }

    private ItemStack baseItem() {
        if (kind == Kind.ITEM && item != null) return item;
        return icon;
    }

    private static String pretty(Material material) {
        String[] words = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.toString();
    }

    /** The icon for menus: the item (or command icon) with the name, stars and description. */
    public ItemStack displayItem() {
        ItemStack base = baseItem();
        if (base == null || base.getType() == Material.AIR) {
            base = new ItemStack(kind == Kind.ITEM ? Material.BARRIER : Material.NETHER_STAR);
        }
        List<String> lore = new ArrayList<>();
        lore.add(Text.color(starColor(stars) + starText(stars)));
        for (String line : description) lore.add(Text.color("&7" + line));
        return Items.copy(base).name(getDisplayName()).lore(lore).glow(stars == 5).hideAll().build();
    }

    /** Gives the reward. Items that don't fit are dropped at the player's feet. */
    public void give(Player player) {
        if (kind == Kind.ITEM && item != null) {
            Map<Integer, ItemStack> left = player.getInventory().addItem(item.clone());
            for (ItemStack rest : left.values()) {
                Item dropped = player.getWorld().dropItem(player.getLocation(), rest);
                dropped.setOwner(player.getUniqueId());
            }
            return;
        }
        for (String command : commands) {
            String line = command.trim();
            while (line.startsWith("/")) line = line.substring(1);
            line = line.replace("%player%", player.getName()).replace("%uuid%", player.getUniqueId().toString());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
        }
    }

    // --- rewards.yml ------------------------------------------------------------
    public void save(ConfigurationSection s) {
        s.set("name", name);
        s.set("stars", stars);
        s.set("kind", kind.name().toLowerCase(Locale.ROOT));
        s.set("item", kind == Kind.ITEM ? item : null);
        s.set("commands", kind == Kind.COMMAND ? new ArrayList<>(commands) : null);
        s.set("icon", kind == Kind.COMMAND ? icon : null);
        s.set("card", card);
        s.set("description", description.isEmpty() ? null : new ArrayList<>(description));
    }

    public static GachaReward load(String id, ConfigurationSection s) {
        Kind kind = "command".equalsIgnoreCase(s.getString("kind")) ? Kind.COMMAND : Kind.ITEM;
        GachaReward r = new GachaReward(id, s.getInt("stars", 3), kind);
        r.setName(s.getString("name"));
        r.setItem(s.getItemStack("item"));
        r.commands.addAll(s.getStringList("commands"));
        r.setIcon(s.getItemStack("icon"));
        r.setCard(s.getString("card"));
        r.description.addAll(s.getStringList("description"));
        return r;
    }

    /** Small snapshot for history records (rewards can be deleted later). */
    public Map<String, Object> summary() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("stars", stars);
        m.put("name", Text.strip(getDisplayName()));
        return m;
    }
}
