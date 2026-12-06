package com.kazumiii.gachacrate.gacha;

import com.kazumiii.gachacrate.GachaCrate;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;

/** Writes every pull to logs/pulls-YYYY-MM.log, for checking what someone got (support, refunds). */
public class PullLog {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");
    private final GachaCrate plugin;
    private final File folder;

    public PullLog(GachaCrate plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "logs");
    }

    public void log(Player player, Banner banner, List<PullResult> results) {
        if (!plugin.getConfig().getBoolean("history.log-file", true)) return;
        LocalDateTime now = LocalDateTime.now();
        StringBuilder sb = new StringBuilder();
        for (PullResult r : results) {
            sb.append(TIME.format(now)).append(' ').append(player.getName()).append(' ').append(player.getUniqueId())
              .append(" banner=").append(banner.getId()).append(" stars=").append(r.stars())
              .append(" reward=").append(r.reward().getId()).append(r.featured() ? " featured" : "")
              .append(" pity=").append(r.pity()).append('\n');
        }
        File file = new File(folder, "pulls-" + MONTH.format(now) + ".log");
        String text = sb.toString();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                folder.mkdirs();
                Files.writeString(file.toPath(), text, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Couldn't write the pull log", e);
            }
        });
    }
}
