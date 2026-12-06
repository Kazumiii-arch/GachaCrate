package com.kazumiii.gachacrate.gacha;

import com.kazumiii.gachacrate.GachaCrate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/** All banners (banners.yml). */
public class BannerManager {

    private final GachaCrate plugin;
    private final File file;
    private final Map<String, Banner> banners = new LinkedHashMap<>();

    public BannerManager(GachaCrate plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "banners.yml");
    }

    public boolean fileExists() {
        return file.exists();
    }

    public void load() {
        banners.clear();
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yml.getConfigurationSection("banners");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            try {
                Banner b = Banner.load(id, s);
                banners.put(b.getId(), b);
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Couldn't read banner '" + id + "' in banners.yml", e);
            }
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.options().setHeader(List.of(
                "GachaCrate banners. Edit them in-game with /gacha admin, or here.",
                "type: standard or limited · cost: gems per pull · starts/ends: 2026-12-22T18:00 (server time, optional)",
                "featured-5 / featured-4: rewards on rate-up · pool: every other reward the banner can give",
                "odds: rates in percent; defaults are 0.6% 5-star, 5.1% 4-star, soft pity at 74, hard pity at 90."));
        for (Banner b : banners.values()) b.save(yml.createSection("banners." + b.getId()));
        plugin.getBackupManager().backupIfDue(file);
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Couldn't save banners.yml", e);
        }
    }

    public Banner get(String id) {
        return id == null ? null : banners.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Banner> all() {
        return banners.values();
    }

    public void add(Banner banner) {
        banners.put(banner.getId(), banner);
    }

    public Banner remove(String id) {
        return banners.remove(id.toLowerCase(Locale.ROOT));
    }

    /** Banners players can pull on now, limited ones first, then by order. */
    public List<Banner> active() {
        LocalDateTime now = LocalDateTime.now();
        List<Banner> out = new ArrayList<>();
        for (Banner b : banners.values()) if (b.isActive(now)) out.add(b);
        out.sort(Comparator.comparing((Banner b) -> b.getType() != Banner.Type.LIMITED)
                .thenComparingInt(Banner::getOrder).thenComparing(Banner::getId));
        return out;
    }

    /** Removes a reward id from every banner (when the reward is deleted). */
    public void forgetReward(String rewardId) {
        String id = rewardId.toLowerCase(Locale.ROOT);
        for (Banner b : banners.values()) {
            b.getFeatured5().remove(id);
            b.getFeatured4().remove(id);
            b.getPool().remove(id);
        }
    }
}
