package com.kazumiii.gachacrate.crate;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.anim.Fx;
import com.kazumiii.gachacrate.commands.GachaCommand;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.guis.Ui;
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
            com.kazumiii.gachacrate.anim.AltarAnimation.cleanup(w);
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, 20L, 10L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (PlacedCrate c : new ArrayList<>(plugin.getCrates().all())) remove(c);
        shared.clear();
        personal.clear();
    }

    /** Removes one crate's hologram (it is rebuilt on the next update if the crate still exists). */
    public void remove(PlacedCrate c) {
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
        double view = plugin.getConfig().getDouble("crates.hologram.view-distance", 32);
        double near = plugin.getConfig().getDouble("crates.hologram.personal-distance", 10);
        for (PlacedCrate c : plugin.getCrates().all()) {
            Banner banner = plugin.getBanners().get(c.banner());
            Location top = c.top();
            // Hidden while someone is wishing, so the hologram doesn't cover the altar animation.
            if (top == null || !c.isLoaded() || banner == null || com.kazumiii.gachacrate.anim.AltarAnimation.isBusy(c)) {
                remove(c);
                continue;
            }
            List<Player> watching = new ArrayList<>();
            for (Player p : top.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(top) <= view * view) watching.add(p);
            }
            if (watching.isEmpty()) {
                remove(c);
                continue;
            }
            boolean open = banner.isActive(LocalDateTime.now());
            Shared s = shared.computeIfAbsent(c.key(), k -> new Shared());
            double h = plugin.getConfig().getDouble("crates.hologram.height", 1.0);

            // shared text
            if (s.text == null || !s.text.isValid()) {
                s.text = text(top.clone().add(0, h + 1.15, 0), 0.9f);
                s.text.setText(sharedText(banner, open));
            } else if (tick % 4 == 0) {
                s.text.setText(sharedText(banner, open));
            }

            // featured reward spinning above the crate
            GachaReward f = featured(banner);
            if (f != null && plugin.getConfig().getBoolean("crates.hologram.show-featured-item", true)) {
                if (s.item == null || !s.item.isValid()) {
                    ItemDisplay d = top.getWorld().spawn(top.clone().add(0, h + 0.35, 0), ItemDisplay.class);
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
                    d = text(top.clone().add(0, h - 0.15, 0), 0.75f);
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

            // soft idle sparkle
            if (plugin.getConfig().getBoolean("crates.particles", true) && open) {
                Color col = banner.getType() == Banner.Type.LIMITED ? Ui.colorOf(5) : Ui.colorOf(3);
                Fx.Audience all = new Fx.Audience(top.getWorld(), null);
                double a = tick * 0.4;
                Fx.dust(all, top.clone().add(Math.cos(a) * 0.7, -0.4 + Math.sin(tick * 0.3) * 0.3, Math.sin(a) * 0.7), col, 0.9f, 1, 0);
                Fx.dust(all, top.clone().add(Math.cos(a + Math.PI) * 0.7, -0.4 - Math.sin(tick * 0.3) * 0.3, Math.sin(a + Math.PI) * 0.7), col, 0.9f, 1, 0);
            }
        }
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
