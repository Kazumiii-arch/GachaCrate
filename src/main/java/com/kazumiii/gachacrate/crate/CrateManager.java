package com.kazumiii.gachacrate.crate;

import com.kazumiii.gachacrate.GachaCrate;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/** Placed crates (placed-crates.yml). */
public class CrateManager {

    private final GachaCrate plugin;
    private final File file;
    private final Map<String, PlacedCrate> byKey = new LinkedHashMap<>();

    public CrateManager(GachaCrate plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "placed-crates.yml");
    }

    public void load() {
        byKey.clear();
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yml.getConfigurationSection("crates");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null || s.getString("world") == null) continue;
            PlacedCrate c = new PlacedCrate(id, s.getString("world"), s.getInt("x"), s.getInt("y"), s.getInt("z"),
                    s.getString("banner", "").toLowerCase(Locale.ROOT));
            byKey.put(c.key(), c);
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.options().setHeader(List.of("Crates placed in the world. Place them with /gacha admin place <banner>."));
        for (PlacedCrate c : byKey.values()) {
            ConfigurationSection s = yml.createSection("crates." + c.id());
            s.set("world", c.world());
            s.set("x", c.x());
            s.set("y", c.y());
            s.set("z", c.z());
            s.set("banner", c.banner());
        }
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Couldn't save placed-crates.yml", e);
        }
    }

    public PlacedCrate at(Block b) {
        return b == null ? null : byKey.get(PlacedCrate.key(b));
    }

    public PlacedCrate byId(String id) {
        for (PlacedCrate c : byKey.values()) if (c.id().equalsIgnoreCase(id)) return c;
        return null;
    }

    public Collection<PlacedCrate> all() {
        return byKey.values();
    }

    public PlacedCrate place(Block b, String banner) {
        String base = banner + "-" + b.getWorld().getName();
        String id = base;
        for (int n = 2; byId(id) != null; n++) id = base + "-" + n;
        PlacedCrate c = new PlacedCrate(id.toLowerCase(Locale.ROOT), b.getWorld().getName(), b.getX(), b.getY(), b.getZ(),
                banner.toLowerCase(Locale.ROOT));
        byKey.put(c.key(), c);
        save();
        return c;
    }

    public void update(PlacedCrate c) {
        byKey.put(c.key(), c);
        save();
    }

    public PlacedCrate remove(Block b) {
        PlacedCrate c = byKey.remove(PlacedCrate.key(b));
        if (c != null) save();
        return c;
    }
}
