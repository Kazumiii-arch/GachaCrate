package com.kazumiii.gachacrate.stats;

import com.kazumiii.gachacrate.GachaCrate;
import org.bukkit.Bukkit;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.UUID;

/**
 * Anonymous usage stats, so the developer can see how many servers use GachaCrate.
 * Sends a random server ID, the server type and version, the online player count and the plugin version.
 * Nothing about players, worlds or the server's address. Turn it off with stats: false in config.yml.
 */
public final class UsageStats {

    private static final String ENDPOINT = "https://kiqjlxhdnoxwsxzcdihm.supabase.co/functions/v1/license";
    private static final long TICKS_PER_MINUTE = 60L * 20;

    private final GachaCrate plugin;

    public UsageStats(GachaCrate plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("stats", true)) return;
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::send, 2 * TICKS_PER_MINUTE, 120 * TICKS_PER_MINUTE);
    }

    private void send() {
        String body = "{\"ping\":true,\"product\":\"gachacrate\""
                + ",\"server_id\":\"" + serverId() + "\""
                + ",\"version\":\"" + json(plugin.getDescription().getVersion()) + "\""
                + ",\"platform\":\"" + json(Bukkit.getName() + " " + Bukkit.getBukkitVersion().split("-")[0]) + "\""
                + ",\"players\":" + Bukkit.getOnlinePlayers().size() + "}";
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "GachaCrate/" + plugin.getDescription().getVersion())
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            client.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (Exception e) {
            plugin.getLogger().fine("Usage stats not sent: " + e.getMessage());
        }
    }

    /** A random ID made once per server and kept in plugins/GachaCrate/.server-id. */
    private String serverId() {
        File file = new File(plugin.getDataFolder(), ".server-id");
        try {
            if (file.isFile()) {
                String id = Files.readString(file.toPath(), StandardCharsets.UTF_8).trim();
                if (id.matches("[A-Za-z0-9-]{8,40}")) return id;
            }
            String id = UUID.randomUUID().toString();
            Files.writeString(file.toPath(), id, StandardCharsets.UTF_8);
            return id;
        } catch (IOException e) {
            return UUID.nameUUIDFromBytes(plugin.getDataFolder().getAbsolutePath().getBytes(StandardCharsets.UTF_8)).toString();
        }
    }

    private static String json(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
