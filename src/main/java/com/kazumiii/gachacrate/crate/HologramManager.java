package com.kazumiii.gachacrate.crate;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.anim.Fx;
import com.kazumiii.gachacrate.commands.GachaCommand;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.guis.Ui;
import com.kazumiii.gachacrate.holograms.CommandHologramProvider;
import com.kazumiii.gachacrate.holograms.DecentHologramsHook;
import com.kazumiii.gachacrate.holograms.FancyHologramsHook;
import com.kazumiii.gachacrate.holograms.HologramProvider;
import com.kazumiii.gachacrate.holograms.MiniColors;
import com.kazumiii.gachacrate.profile.Profile;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Built-in holograms above placed crates (no hologram plugin needed):
 * <ul>
 *   <li>a shared text: banner name, limited/standard and time left, rate-up reward, how to use it</li>
 *   <li>the featured reward slowly spinning above the crate</li>
 *   <li>a personal line only that player sees: their own pity, guarantee and gems</li>
 * </ul>
 * Everything is made of display entities that are never saved, and only exist while players are near.
 */
public class HologramManager implements Listener {

    private static final String TAG = "gachacrate_holo";

    private final GachaCrate plugin;
    private HologramProvider external;            // null = built-in display entities
    private final Map<String, String> externalLines = new HashMap<>();
    private BukkitTask effects;
    private int fxTick;
    private final Map<String, Shared> shared = new HashMap<>();
    private final Map<String, Map<UUID, TextDisplay>> personal = new HashMap<>();
    private BukkitTask task;
    private int tick;

    private static final class Shared {
        TextDisplay text;
        ItemDisplay item;
        float angle;
    }

    public HologramManager(GachaCrate plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        for (org.bukkit.World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
            com.kazumiii.gachacrate.anim.WorldAnimation.cleanup(w);
        }
        external = pickProvider();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, 20L, 10L);
        effects = Bukkit.getScheduler().runTaskTimer(plugin, this::particles, 20L, 2L);
    }

    /** crates.hologram.provider: builtin, decentholograms, fancyholograms or commands. */
    private HologramProvider pickProvider() {
        String want = plugin.getConfig().getString("crates.hologram.provider", "auto").toLowerCase(java.util.Locale.ROOT);
        if (want.equals("auto")) {
            if (Bukkit.getPluginManager().isPluginEnabled("FancyHolograms")) want = "fancyholograms";
            else if (Bukkit.getPluginManager().isPluginEnabled("DecentHolograms")) want = "decentholograms";
            else want = "builtin";
        }
        plugin.getLogger().info("Crate holograms: " + want + ".");
        try {
            switch (want) {
                case "decentholograms", "decent", "dh" -> {
                    if (Bukkit.getPluginManager().isPluginEnabled("DecentHolograms")) return new DecentHologramsHook();
                    plugin.getLogger().warning("crates.hologram.provider is DecentHolograms but it isn't installed; using the built-in holograms.");
                }
                case "fancyholograms", "fancy", "fh" -> {
                    if (Bukkit.getPluginManager().isPluginEnabled("FancyHolograms")) return new FancyHologramsHook();
                    plugin.getLogger().warning("crates.hologram.provider is FancyHolograms but it isn't installed; using the built-in holograms.");
                }
                case "commands", "command", "custom" -> {
                    return new CommandHologramProvider(plugin);
                }
                default -> {
                }
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("Couldn't use " + want + " for holograms (" + t.getMessage() + "); using the built-in holograms.");
        }
        return null;
    }

    public void stop() {
        if (task != null) task.cancel();
        if (effects != null) effects.cancel();
        task = null;
        effects = null;
        for (PlacedCrate c : new ArrayList<>(plugin.getCrates().all())) remove(c);
        shared.clear();
        personal.clear();
    }

    /** Rebuilds the holograms of every crate using this banner (after it was edited). */
    public void refresh(String bannerId) {
        for (PlacedCrate c : new ArrayList<>(plugin.getCrates().all())) if (c.banner().equals(bannerId)) remove(c);
    }

    /** Removes one crate's hologram (it is rebuilt on the next update if the crate still exists). */
    public void remove(PlacedCrate c) {
        if (externalLines.remove(c.key()) != null && external != null) {
            try {
                external.remove(externalName(c));
            } catch (Throwable t) {
                plugin.getLogger().warning("Hologram plugin couldn't remove " + externalName(c) + ": " + t.getMessage());
            }
        }
        removeLocal(c);
    }

    /** Removes only GachaCrate's own entities for a crate (text, spinning item, personal lines). */
    private void removeLocal(PlacedCrate c) {
        Shared s = shared.remove(c.key());
        if (s != null) {
            if (s.text != null) s.text.remove();
            if (s.item != null) s.item.remove();
        }
        Map<UUID, TextDisplay> mine = personal.remove(c.key());
        if (mine != null) for (TextDisplay d : mine.values()) d.remove();
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("crates.hologram.enabled", true);
    }

    private void update() {
        tick++;
        if (!enabled()) return;
        boolean ext = external != null;
        if (ext && tick % 6 == 1) updateExternal();
        double view = plugin.getConfig().getDouble("crates.hologram.view-distance", 32);
        double near = plugin.getConfig().getDouble("crates.hologram.personal-distance", 10);
        for (PlacedCrate c : plugin.getCrates().all()) {
            Banner banner = plugin.getBanners().get(c.banner());
            Location top = c.top();
            // Hidden while someone is wishing, so the hologram doesn't cover the altar animation.
            if (top == null || !c.isLoaded() || banner == null || com.kazumiii.gachacrate.anim.WorldAnimation.isBusy(c)) {
                removeLocal(c);
                continue;
            }
            List<Player> watching = new ArrayList<>();
            for (Player p : top.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(top) <= view * view) watching.add(p);
            }
            if (watching.isEmpty()) {
                removeLocal(c);
                continue;
            }
            boolean open = banner.isActive(LocalDateTime.now());
            Shared s = shared.computeIfAbsent(c.key(), k -> new Shared());
            double h = plugin.getConfig().getDouble("crates.hologram.height", 1.0);

            // shared text (built-in holograms only)
            if (ext) {
                // a hologram plugin shows the text; only the spinning item is ours
            } else if (s.text == null || !s.text.isValid()) {
                s.text = text(top.clone().add(0, h + 1.15, 0), 0.9f);
                s.text.setText(sharedText(banner, open));
            } else if (tick % 4 == 0) {
                s.text.setText(sharedText(banner, open));
            }

            // featured reward spinning above the crate
            GachaReward f = featured(banner);
            if (f != null && plugin.getConfig().getBoolean("crates.hologram.show-featured-item", true)) {
                if (s.item == null || !s.item.isValid()) {
                    ItemDisplay d = top.getWorld().spawn(top.clone().add(0, h + 0.45, 0), ItemDisplay.class);
                    ItemStack shown = f.displayItem();
                    shown.setAmount(1);
                    d.setItemStack(shown);
                    d.setBillboard(Display.Billboard.FIXED);
                    d.setGlowing(true);
                    d.setGlowColorOverride(Ui.colorOf(5));
                    d.setBrightness(new Display.Brightness(15, 15));
                    d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.6f), new Quaternionf()));
                    tag(d);
                    s.item = d;
                }
                if (tick % 2 == 0) {                 // a quarter turn every second, smoothly
                    s.angle += (float) (Math.PI / 2);
                    float bob = (float) Math.sin(tick * 0.2) * 0.06f;
                    s.item.setInterpolationDelay(0);
                    s.item.setInterpolationDuration(20);
                    s.item.setTransformation(new Transformation(new Vector3f(0, bob, 0), new Quaternionf().rotateY(s.angle),
                            new Vector3f(0.6f), new Quaternionf()));
                }
            } else if (s.item != null) {
                s.item.remove();
                s.item = null;
            }

            if (ext) continue;

            // personal pity line
            Map<UUID, TextDisplay> mine = personal.computeIfAbsent(c.key(), k -> new HashMap<>());
            for (Player p : watching) {
                boolean close = p.getLocation().distanceSquared(top) <= near * near;
                TextDisplay d = mine.get(p.getUniqueId());
                if (!close || !open) {
                    if (d != null) {
                        d.remove();
                        mine.remove(p.getUniqueId());
                    }
                    continue;
                }
                if (d == null || !d.isValid()) {
                    d = text(top.clone().add(0, h - 0.62, 0), 0.75f);   // below the spinning item
                    d.setVisibleByDefault(false);
                    p.showEntity(plugin, d);
                    mine.put(p.getUniqueId(), d);
                }
                d.setText(personalText(p, banner));
            }
            mine.entrySet().removeIf(e -> {
                Player p = Bukkit.getPlayer(e.getKey());
                if (p != null && watching.contains(p)) return false;
                e.getValue().remove();
                return true;
            });

        }
    }

    // ------------------------------------------------------------------ hologram plugins
    private String externalName(PlacedCrate c) {
        return "gachacrate_" + c.id().replaceAll("[^A-Za-z0-9_-]", "_");
    }

    private void updateExternal() {
        double h = plugin.getConfig().getDouble("crates.hologram.height", 1.0);
        for (PlacedCrate c : plugin.getCrates().all()) {
            Banner banner = plugin.getBanners().get(c.banner());
            Location top = c.top();
            if (top == null || banner == null) {
                remove(c);
                continue;
            }
            List<String> lines = externalLines(banner);
            String joined = String.join("\n", lines);
            if (joined.equals(externalLines.get(c.key()))) continue;
            try {
                external.create(externalName(c), top.clone().add(0, h + 0.9 + 0.28 * lines.size(), 0), lines);
                externalLines.put(c.key(), joined);
            } catch (Throwable t) {
                plugin.getLogger().warning("Hologram plugin couldn't show crate " + c.id() + ": " + t.getMessage());
                externalLines.put(c.key(), joined);   // don't retry every few seconds
            }
        }
    }

    private List<String> externalLines(Banner b) {
        List<String> lines = plugin.getConfig().getStringList("crates.hologram.external-lines");
        if (lines.isEmpty()) lines = List.of("%banner%", "%type%", "%featured%",
                "&6★5 &fin %gacha_left_{banner}% &8· &d★4 &fin %gacha_left4_{banner}%",
                "&eRight-click &7to wish  &8·  &eLeft-click &7to preview");
        boolean open = b.isActive(LocalDateTime.now());
        GachaReward f = featured(b);
        String type = !open ? "&cClosed" : b.getType() == Banner.Type.LIMITED
                ? "&c&lLIMITED" + (b.getEnds() == null ? "" : " &7· ends in &f" + GachaCommand.left(b.getEnds())) : "&b&lSTANDARD";
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            if (line.contains("%featured%") && f == null) continue;
            String l = line.replace("%banner%", b.getRawName() == null ? "&e" + b.getId() : b.getRawName())
                    .replace("%type%", type)
                    .replace("%featured%", f == null ? "" : "&7Rate up: " + (f.getRawName() == null ? Text.strip(f.getDisplayName()) : f.getRawName()))
                    .replace("%cost%", String.valueOf(b.getCost()))
                    .replace("%gems%", Text.strip(plugin.getPullService().gemName()))
                    .replace("{banner}", b.getId());
            out.add(external instanceof FancyHologramsHook ? MiniColors.fromLegacy(l) : l);
        }
        return out;
    }

    // ------------------------------------------------------------------ particles
    private void particles() {
        fxTick++;
        double range = plugin.getConfig().getDouble("crates.particles.view-distance", 24);
        ParticleStyle fallback = ParticleStyle.of(plugin.getConfig().getString("crates.particles.default", "halo"), ParticleStyle.HALO);
        for (PlacedCrate c : plugin.getCrates().all()) {
            if (!c.isLoaded() || com.kazumiii.gachacrate.anim.WorldAnimation.isBusy(c)) continue;
            Banner banner = plugin.getBanners().get(c.banner());
            if (banner == null || !banner.isActive(LocalDateTime.now())) continue;
            ParticleStyle style = ParticleStyle.of(banner.getParticles(), fallback);
            if (style == ParticleStyle.NONE) continue;
            Location base = c.top().add(0, -1, 0);
            boolean near = false;
            for (Player p : base.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(base) <= range * range) {
                    near = true;
                    break;
                }
            }
            if (!near) continue;
            style.draw(new Fx.Audience(base.getWorld(), null), base, colorOf(banner), fxTick);
        }
    }

    /** The banner's particle color, or gold for limited and blue for standard banners. */
    public static Color colorOf(Banner b) {
        String hex = b.getParticleColor();
        if (hex != null) {
            try {
                return Color.fromRGB(Integer.parseInt(hex.replace("#", ""), 16));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return b.getType() == Banner.Type.LIMITED ? Ui.colorOf(5) : Ui.colorOf(3);
    }

    private TextDisplay text(Location at, float scale) {
        TextDisplay d = at.getWorld().spawn(at, TextDisplay.class);
        d.setBillboard(Display.Billboard.CENTER);
        d.setAlignment(TextDisplay.TextAlignment.CENTER);
        d.setShadowed(true);
        d.setDefaultBackground(false);
        d.setBackgroundColor(Color.fromARGB(plugin.getConfig().getInt("crates.hologram.background-opacity", 70), 0, 0, 0));
        d.setBrightness(new Display.Brightness(15, 15));
        d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale), new Quaternionf()));
        tag(d);
        return d;
    }

    private void tag(Entity e) {
        e.setPersistent(false);
        e.addScoreboardTag(TAG);
    }

    private GachaReward featured(Banner b) {
        List<GachaReward> f = b.contents(plugin.getRewardCatalog()).featured5();
        return f.isEmpty() ? null : f.get(0);
    }

    private String sharedText(Banner b, boolean open) {
        List<String> lines = plugin.getConfig().getStringList("crates.hologram.lines");
        if (lines.isEmpty()) lines = List.of("%banner%", "%type%", "%featured%", "&eRight-click &7to wish  &8·  &eLeft-click &7to preview");
        GachaReward f = featured(b);
        String type = !open ? "&cClosed" : b.getType() == Banner.Type.LIMITED
                ? "&c&lLIMITED" + (b.getEnds() == null ? "" : " &7· ends in &f" + GachaCommand.left(b.getEnds())) : "&b&lSTANDARD";
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            if (line.contains("%featured%") && f == null) continue;
            String l = line.replace("%banner%", b.getDisplayName())
                    .replace("%type%", type)
                    .replace("%featured%", f == null ? "" : "&7Rate up: " + f.getDisplayName())
                    .replace("%cost%", String.valueOf(b.getCost()))
                    .replace("%gems%", Text.strip(plugin.getPullService().gemName()));
            if (out.length() > 0) out.append('\n');
            out.append(l);
        }
        return Text.color(out.toString());
    }

    private String personalText(Player p, Banner b) {
        Profile prof = plugin.getProfiles().get(p);
        PityState st = prof.pity(b.getPityGroup());
        String line = plugin.getConfig().getString("crates.hologram.personal",
                "&6★5 &fin at most %left% &8· &d★4 &fin %left4%%guaranteed%\n&7You have &d%gems_amount% %gems%");
        return Text.color(line
                .replace("%left%", String.valueOf(b.getRules().hardPity5 - st.pity5))
                .replace("%left4%", String.valueOf(b.getRules().hardPity4 - st.pity4))
                .replace("%pity%", String.valueOf(st.pity5))
                .replace("%hard%", String.valueOf(b.getRules().hardPity5))
                .replace("%guaranteed%", st.guaranteed5 ? "\n&6✦ Your next 5★ is the rate-up!" : "")
                .replace("%gems_amount%", Ui.number(prof.getGems()))
                .replace("%gems%", Text.strip(plugin.getPullService().gemName())));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        forget(e.getPlayer());
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent e) {
        forget(e.getPlayer());
    }

    private void forget(Player p) {
        for (Map<UUID, TextDisplay> m : personal.values()) {
            TextDisplay d = m.remove(p.getUniqueId());
            if (d != null) d.remove();
        }
    }
}
