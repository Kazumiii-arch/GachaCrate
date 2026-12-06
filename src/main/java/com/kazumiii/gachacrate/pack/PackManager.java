package com.kazumiii.gachacrate.pack;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Builds the resource pack, hosts or exports it, sends it to players and remembers who has it loaded.
 * Players without it (declined, Bedrock, still loading) get the plain menus.
 * <p>
 * pack.mode in config.yml:
 * <ul>
 *   <li>self - this plugin hosts the pack on its own port (needs one open port)</li>
 *   <li>url - you upload plugins/GachaCrate/pack/GachaCrate-pack.zip somewhere and paste the link</li>
 *   <li>merged - you merge the pack into your server's own pack (ItemsAdder, Oraxen, Nexo...)</li>
 *   <li>off - no pack, everyone gets the plain menus</li>
 * </ul>
 */
public class PackManager implements Listener {

    private static final UUID PACK_ID = UUID.nameUUIDFromBytes("GachaCrate".getBytes(StandardCharsets.UTF_8));
    private static final String[] DEFAULT_ART = {"reveal.jpg", "banners/dawnfire.jpg", "banners/starlight.jpg"};

    private final GachaCrate plugin;
    private final File artFolder;
    private final File packFolder;
    private final PackServer server = new PackServer();
    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();
    private volatile Glyphs glyphs;
    private volatile PackBuilder.Result result;
    private String url;
    private String mode = "off";

    public PackManager(GachaCrate plugin) {
        this.plugin = plugin;
        this.artFolder = new File(plugin.getDataFolder(), "art");
        this.packFolder = new File(plugin.getDataFolder(), "pack");
        copyDefaultArt();
    }

    private void copyDefaultArt() {
        if (artFolder.exists()) return;
        new File(artFolder, "banners").mkdirs();
        new File(artFolder, "cards").mkdirs();
        for (String name : DEFAULT_ART) {
            try (InputStream in = plugin.getResource("art/" + name)) {
                if (in != null) Files.copy(in, new File(artFolder, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Couldn't copy default art " + name, e);
            }
        }
        try {
            Files.writeString(new File(artFolder, "README.txt").toPath(), String.join("\n",
                    "GachaCrate art - put your own pictures here, then run /gacha admin pack rebuild.",
                    "",
                    "reveal.png               background of the pull reveal and results screens (16:9)",
                    "banners/<art>.png        a banner's picture (16:9). <art> is the banner's 'art' in banners.yml",
                    "cards/<card>.png         optional picture for a reward card (2:3 portrait). <card> is the reward's 'card'",
                    "",
                    "PNG or JPG. Any size works; 1280x720 for banners and 512x768 for cards is plenty.",
                    "Keep the main subject on the right side of banners: the left side shows the featured reward.",
                    ""), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    // ------------------------------------------------------------------ building
    /** Builds the pack in the background, then hosts it and sends it to everyone online. */
    public void rebuild(Runnable done) {
        mode = plugin.getConfig().getString("pack.mode", "self").toLowerCase(Locale.ROOT);
        if (mode.equals("off")) {
            server.stop();
            glyphs = null;
            result = null;
            loaded.clear();
            if (done != null) done.run();
            return;
        }
        PackBuilder.Snapshot snap = snapshot();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                long start = System.currentTimeMillis();
                PackBuilder.Result r = new PackBuilder(snap).build();
                packFolder.mkdirs();
                Files.write(new File(packFolder, "GachaCrate-pack.zip").toPath(), r.zip());
                Bukkit.getScheduler().runTask(plugin, () -> {
                    boolean changed = result == null || !result.sha1Hex().equals(r.sha1Hex());
                    result = r;
                    glyphs = r.glyphs();
                    for (String w : r.warnings()) plugin.getLogger().warning("Pack: " + w);
                    plugin.getLogger().info("Built the resource pack (" + (r.zip().length / 1024) + " KB, "
                            + r.glyphs().count() + " pictures) in " + (System.currentTimeMillis() - start) + " ms.");
                    host(r);
                    if (changed) for (Player p : Bukkit.getOnlinePlayers()) send(p);
                    if (done != null) done.run();
                });
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "Couldn't build the resource pack; menus fall back to the plain style.", t);
                if (done != null) Bukkit.getScheduler().runTask(plugin, done);
            }
        });
    }

    private PackBuilder.Snapshot snapshot() {
        List<PackBuilder.BannerArt> banners = new ArrayList<>();
        for (Banner b : plugin.getBanners().all()) banners.add(new PackBuilder.BannerArt(b.getId(), b.getArt()));
        List<PackBuilder.RewardArt> rewards = new ArrayList<>();
        for (GachaReward r : plugin.getRewardCatalog().all()) {
            ItemStack shown = r.displayItem();
            rewards.add(new PackBuilder.RewardArt(r.getId(), shown == null ? null : shown.getType(), r.getCard()));
        }
        char spaces = (char) plugin.getConfig().getInt("pack.first-character", 0xEA00);
        return new PackBuilder.Snapshot(banners, rewards, artFolder, spaces, (char) (spaces + 0x40),
                Text.color(plugin.getConfig().getString("pack.description", "&6GachaCrate &7menus and pull animation")));
    }

    private void host(PackBuilder.Result r) {
        url = null;
        switch (mode) {
            case "self" -> {
                int port = plugin.getConfig().getInt("pack.self-host.port", 8163);
                String address = plugin.getConfig().getString("pack.self-host.public-address", "");
                if (address == null || address.isBlank()) address = Bukkit.getIp();
                if (address == null || address.isBlank()) {
                    plugin.getLogger().warning("Pack: set pack.self-host.public-address in config.yml (your server's IP "
                            + "or domain) so players can download the pack. Plain menus are used until then.");
                    return;
                }
                try {
                    if (!server.running()) server.start(plugin.getConfig().getString("pack.self-host.bind", "0.0.0.0"), port);
                    server.serve(r.zip(), r.sha1Hex());
                    url = "http://" + address + ":" + port + "/" + r.sha1Hex() + ".zip";
                } catch (IOException e) {
                    plugin.getLogger().warning("Pack: couldn't open port " + port + " (" + e.getMessage()
                            + "). Use another port, or pack.mode: url. Plain menus are used until then.");
                }
            }
            case "url" -> {
                server.stop();
                String u = plugin.getConfig().getString("pack.url", "");
                if (u == null || u.isBlank()) {
                    plugin.getLogger().warning("Pack: upload plugins/GachaCrate/pack/GachaCrate-pack.zip and put its "
                            + "direct download link in pack.url.");
                    return;
                }
                url = u;
                plugin.getLogger().info("Pack: SHA-1 of the current pack is " + r.sha1Hex()
                        + ". Upload the new zip again after every rebuild.");
            }
            default -> server.stop();   // merged
        }
    }

    // ------------------------------------------------------------------ players
    public void send(Player player) {
        if (url == null || result == null) return;
        String prompt = Text.color(plugin.getConfig().getString("pack.prompt",
                "&6GachaCrate &7uses a small resource pack for its menus and pull animation."));
        boolean force = plugin.getConfig().getBoolean("pack.force", false);
        try {
            player.addResourcePack(PACK_ID, url, result.sha1(), prompt, force);   // 1.20.3+: stacks with other packs
        } catch (NoSuchMethodError e) {
            player.setResourcePack(url, result.sha1(), prompt, force);
        }
    }

    /** True if the player sees the fancy menus. */
    public boolean has(Player player) {
        if (glyphs == null) return false;
        if (mode.equals("merged")) return !isBedrock(player);
        return loaded.contains(player.getUniqueId());
    }

    public Glyphs glyphs() {
        return glyphs;
    }

    public String getMode() {
        return mode;
    }

    public String getUrl() {
        return url;
    }

    public PackBuilder.Result getResult() {
        return result;
    }

    private static boolean isBedrock(Player p) {
        return p.getUniqueId().getMostSignificantBits() == 0;   // Geyser/Floodgate players
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        loaded.remove(p.getUniqueId());
        if (isBedrock(p)) return;
        long delay = Math.max(0, plugin.getConfig().getLong("pack.send-delay-ticks", 20));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) send(p);
        }, delay);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        loaded.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        try {
            if (!PACK_ID.equals(event.getID())) return;   // another plugin's pack
        } catch (NoSuchMethodError ignored) {
        }
        String s = event.getStatus().name();
        UUID id = event.getPlayer().getUniqueId();
        if (s.equals("SUCCESSFULLY_LOADED")) loaded.add(id);
        else if (s.equals("DECLINED") || s.startsWith("FAILED") || s.equals("INVALID_URL") || s.equals("DISCARDED")) {
            loaded.remove(id);
            if (!s.equals("DECLINED")) plugin.getLogger().warning("Pack: " + event.getPlayer().getName()
                    + " couldn't load the resource pack (" + s + "). Check that " + url + " opens in a browser.");
        }
    }

    public void shutdown() {
        server.stop();
    }
}
