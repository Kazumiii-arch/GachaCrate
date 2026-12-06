package com.kazumiii.gachacrate.profile;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;

/**
 * Loads and saves player profiles (profiles/&lt;uuid&gt;.yml).
 * Loaded on join, saved on quit and auto-saved in the background. Every save is numbered,
 * so an older background save can never overwrite newer data.
 */
public class ProfileManager {

    private final GachaCrate plugin;
    private final File folder;
    private final Map<UUID, Profile> online = new ConcurrentHashMap<>();
    private final Map<UUID, Long> written = new ConcurrentHashMap<>();
    private final AtomicLong counter = new AtomicLong();
    private BukkitTask autosave;

    public ProfileManager(GachaCrate plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "profiles");
        if (!folder.exists()) folder.mkdirs();
    }

    public File getFolder() { return folder; }

    /** Profile of an online player (loads it if needed). */
    public Profile get(Player player) {
        return online.computeIfAbsent(player.getUniqueId(), id -> {
            Profile p = read(id);
            p.setName(player.getName());
            return p;
        });
    }

    /** Online or offline profile; null if the player never played. Not kept in memory if offline. */
    public Profile getAny(UUID uuid) {
        Profile p = online.get(uuid);
        if (p != null) return p;
        return file(uuid).exists() ? read(uuid) : null;
    }

    public void load(Player player) {
        get(player).setName(player.getName());
    }

    public void unload(Player player) {
        Profile p = online.remove(player.getUniqueId());
        if (p != null) writeNow(p);
    }

    public void saveAll() {
        for (Profile p : online.values()) writeNow(p);
    }

    /** Changes an offline player's gems directly in their file (or in memory if online). */
    public Profile editOffline(UUID uuid, java.util.function.Consumer<Profile> change) {
        Profile p = online.get(uuid);
        if (p != null) {
            change.accept(p);
            return p;
        }
        p = read(uuid);
        change.accept(p);
        writeNow(p);
        return p;
    }

    public void startAutosave() {
        stopAutosave();
        int minutes = plugin.getConfig().getInt("autosave-minutes", 5);
        if (minutes <= 0) return;
        long ticks = minutes * 60L * 20L;
        autosave = Bukkit.getScheduler().runTaskTimer(plugin, this::autosaveDirty, ticks, ticks);
    }

    public void stopAutosave() {
        if (autosave != null) autosave.cancel();
        autosave = null;
    }

    private void autosaveDirty() {
        for (Profile p : online.values()) {
            if (!p.isDirty()) continue;
            String yaml = toYaml(p);
            long n = counter.incrementAndGet();
            UUID id = p.getUuid();
            p.setDirty(false);
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(id, yaml, n));
        }
    }

    // ------------------------------------------------------------------ file format
    private File file(UUID uuid) {
        return new File(folder, uuid + ".yml");
    }

    private Profile read(UUID uuid) {
        Profile p = new Profile(uuid);
        File f = file(uuid);
        if (!f.exists()) return p;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        p.setName(y.getString("name"));
        p.setGems(y.getLong("gems"));
        p.addGemsSpent(y.getLong("gems-spent"));
        p.setLastDailyClaim(y.getString("daily-claim"));
        ConfigurationSection pity = y.getConfigurationSection("pity");
        if (pity != null) {
            for (String group : pity.getKeys(false)) {
                ConfigurationSection s = pity.getConfigurationSection(group);
                if (s == null) continue;
                PityState st = p.pity(group);
                st.pity5 = s.getInt("since-5");
                st.pity4 = s.getInt("since-4");
                st.guaranteed5 = s.getBoolean("guaranteed-5");
                st.guaranteed4 = s.getBoolean("guaranteed-4");
                st.total = s.getLong("total");
            }
        }
        ConfigurationSection stars = y.getConfigurationSection("stars");
        if (stars != null) for (String k : stars.getKeys(false)) {
            try {
                p.starCounts().put(Integer.parseInt(k), stars.getLong(k));
            } catch (NumberFormatException ignored) {
            }
        }
        for (String line : y.getStringList("history")) {
            PullRecord r = PullRecord.parse(line);
            if (r != null) p.getHistory().add(r);
        }
        p.setDirty(false);
        return p;
    }

    private String toYaml(Profile p) {
        YamlConfiguration y = new YamlConfiguration();
        y.set("name", p.getName());
        y.set("gems", p.getGems());
        y.set("gems-spent", p.getGemsSpent());
        y.set("daily-claim", p.getLastDailyClaim());
        for (Map.Entry<String, PityState> e : p.allPity().entrySet()) {
            ConfigurationSection s = y.createSection("pity." + e.getKey());
            PityState st = e.getValue();
            s.set("since-5", st.pity5);
            s.set("since-4", st.pity4);
            s.set("guaranteed-5", st.guaranteed5);
            s.set("guaranteed-4", st.guaranteed4);
            s.set("total", st.total);
        }
        for (Map.Entry<Integer, Long> e : p.starCounts().entrySet()) y.set("stars." + e.getKey(), e.getValue());
        List<String> lines = new ArrayList<>();
        for (PullRecord r : p.getHistory()) lines.add(r.serialize());
        y.set("history", lines);
        return y.saveToString();
    }

    private void writeNow(Profile p) {
        p.setDirty(false);
        write(p.getUuid(), toYaml(p), counter.incrementAndGet());
    }

    private synchronized void write(UUID uuid, String yaml, long n) {
        Long last = written.get(uuid);
        if (last != null && last > n) return;   // a newer save already happened
        written.put(uuid, n);
        File target = file(uuid);
        File tmp = new File(folder, uuid + ".yml.tmp");
        try {
            Files.writeString(tmp.toPath(), yaml, StandardCharsets.UTF_8);
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e2) {
                plugin.getLogger().log(Level.SEVERE, "Couldn't save profile " + uuid, e2);
            }
        }
    }
}
