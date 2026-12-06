package com.kazumiii.gachacrate.gacha;

import com.kazumiii.gachacrate.GachaCrate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/** All rewards (rewards.yml). Banners point at rewards by id. */
public class RewardCatalog {

    private final GachaCrate plugin;
    private final File file;
    private final Map<String, GachaReward> rewards = new LinkedHashMap<>();

    public RewardCatalog(GachaCrate plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "rewards.yml");
    }

    public boolean fileExists() {
        return file.exists();
    }

    public void load() {
        rewards.clear();
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yml.getConfigurationSection("rewards");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            try {
                GachaReward r = GachaReward.load(id, s);
                rewards.put(r.getId(), r);
                if (!r.isValid()) plugin.getLogger().warning("Reward '" + id + "' has no item or commands; it won't be given.");
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Couldn't read reward '" + id + "' in rewards.yml", e);
            }
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.options().setHeader(List.of(
                "GachaCrate rewards. Edit them in-game with /gacha admin, or here.",
                "stars: 3, 4 or 5 · kind: item or command · card: picture name in the resource pack (optional)",
                "Command rewards: %player% is replaced with the player's name."));
        for (GachaReward r : rewards.values()) r.save(yml.createSection("rewards." + r.getId()));
        plugin.getBackupManager().backupIfDue(file);
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Couldn't save rewards.yml", e);
        }
    }

    public GachaReward get(String id) {
        return id == null ? null : rewards.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<GachaReward> all() {
        return rewards.values();
    }

    public void add(GachaReward reward) {
        rewards.put(reward.getId(), reward);
    }

    public GachaReward remove(String id) {
        return rewards.remove(id.toLowerCase(Locale.ROOT));
    }

    /** A free id like "diamond_sword", "diamond_sword_2"... */
    public String freeId(String base) {
        String clean = base.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_").replaceAll("^_+|_+$", "");
        if (clean.isEmpty()) clean = "reward";
        String id = clean;
        for (int i = 2; rewards.containsKey(id); i++) id = clean + "_" + i;
        return id;
    }

    /** Resolves ids to rewards, skipping unknown or broken ones. */
    public List<GachaReward> resolve(Collection<String> ids) {
        List<GachaReward> out = new ArrayList<>();
        for (String id : ids) {
            GachaReward r = get(id);
            if (r != null && r.isValid() && !out.contains(r)) out.add(r);
        }
        return out;
    }
}
