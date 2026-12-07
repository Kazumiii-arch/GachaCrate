package com.kazumiii.gachacrate.anim;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.guis.SummaryMenu;
import com.kazumiii.gachacrate.guis.Ui;
import com.kazumiii.gachacrate.util.Text;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The wish animation, played in the world (no resource pack):
 * <ol>
 *   <li>a ring of light traces itself on the ground and magic drifts in,</li>
 *   <li>it pulses, then turns the color of the best result (blue, purple, gold),</li>
 *   <li>one glowing orb per reward flies out of the altar into a grid facing the player,</li>
 *   <li>the orbs burst into the rewards one by one, lowest rarity first (5-stars get a golden pillar),</li>
 *   <li>the rewards fly into the player and the results menu opens.</li>
 * </ol>
 * Players can sneak to skip. The rewards were already given when the pull happened, so leaving or
 * skipping never loses anything.
 */
public class AltarAnimation extends BukkitRunnable {

    private static final Set<AltarAnimation> RUNNING = ConcurrentHashMap.newKeySet();
    private static final Set<String> BUSY_ALTARS = ConcurrentHashMap.newKeySet();
    private static final Color NEUTRAL = Color.fromRGB(225, 225, 255);
    private static final String TAG = "gachacrate_fx";

    private final GachaCrate plugin;
    private final Player player;
    private final Banner banner;
    private final List<PullResult> results;
    private final List<PullResult> order;
    private final Location center;       // altar center (top of the crate, or in front of the player)
    private final Location ground;       // where the ring is drawn
    private final PlacedCrate crate;
    private final Fx.Audience audience;
    private final int best;
    private final List<Orb> orbs = new ArrayList<>();
    private final List<Entity> spawned = new ArrayList<>();
    private int t;
    private int riseEnd;
    private int[] revealAt;
    private int holdEnd;
    private boolean wasSneaking = true;
    private boolean finished;

    private final class Orb {
        final PullResult result;
        final Location at;
        ItemDisplay display;
        TextDisplay label;
        final Vector3f offset = new Vector3f();
        float scale = 0f;
        float angle = 0f;
        boolean revealed;

        Orb(PullResult result, Location at) {
            this.result = result;
            this.at = at;
        }

        void push(int ticks) {
            if (display == null || !display.isValid()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ticks);
            display.setTransformation(new Transformation(new Vector3f(offset), new Quaternionf().rotateY(angle),
                    new Vector3f(scale, scale, scale), new Quaternionf()));
        }
    }

    private AltarAnimation(GachaCrate plugin, Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        this.plugin = plugin;
        this.player = player;
        this.banner = banner;
        this.results = results;
        this.crate = crate;
        Location altarTop = crate == null ? null : crate.top();
        this.order = new ArrayList<>(results);
        order.sort(Comparator.comparingInt(PullResult::stars));
        int b = 3;
        for (PullResult r : results) b = Math.max(b, r.stars());
        this.best = b;
        this.audience = Fx.Audience.of(player, plugin.getConfig().getBoolean("animation.visible-to-others", true));
        if (altarTop != null) {
            this.center = altarTop.clone();
            this.ground = altarTop.clone().add(0, -0.95, 0);
        } else {
            Vector dir = player.getLocation().getDirection().setY(0);
            if (dir.lengthSquared() < 1e-4) dir = new Vector(0, 0, 1);
            dir.normalize().multiply(2.6);
            this.ground = player.getLocation().add(dir).add(0, 0.05, 0);
            this.ground.setYaw(0);
            this.ground.setPitch(0);
            this.center = ground.clone().add(0, 0.9, 0);
        }
        layout();
    }

    /**
     * Plays the animation on a placed crate, or in front of the player when {@code crate} is null
     * (or its world isn't loaded). The crate must have been reserved with {@link #reserve}.
     */
    public static void play(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        GachaCrate plugin = GachaCrate.getInstance();
        if (crate != null && (crate.top() == null || !player.getWorld().equals(crate.top().getWorld())
                || crate.top().distanceSquared(player.getLocation()) > 24 * 24)) {
            release(crate);
            crate = null;
        }
        AltarAnimation a = new AltarAnimation(plugin, player, banner, results, crate);
        RUNNING.add(a);
        plugin.getPullService().setBusy(player, true);
        a.runTaskTimer(plugin, 1L, 1L);
    }

    /** Claims a crate for one wish. False if someone else is wishing on it. */
    public static boolean reserve(PlacedCrate crate) {
        return crate == null || BUSY_ALTARS.add(crate.key());
    }

    /** True while someone is wishing on this crate. */
    public static boolean isBusy(PlacedCrate crate) {
        return crate != null && BUSY_ALTARS.contains(crate.key());
    }

    public static void release(PlacedCrate crate) {
        if (crate != null) BUSY_ALTARS.remove(crate.key());
    }

    /** Ends every running animation (plugin reload/disable). */
    public static void stopAll() {
        for (AltarAnimation a : new ArrayList<>(RUNNING)) a.finish(false);
    }

    /** Grid of orb positions above the altar, facing the player (rows of up to 5). */
    private void layout() {
        Vector toPlayer = player.getLocation().toVector().subtract(center.toVector()).setY(0);
        if (toPlayer.lengthSquared() < 1e-4) toPlayer = new Vector(0, 0, -1);
        toPlayer.normalize();
        Vector side = new Vector(-toPlayer.getZ(), 0, toPlayer.getX());
        int n = order.size();
        int perRow = n <= 5 ? n : (n + 1) / 2;
        int rows = (n + perRow - 1) / perRow;
        double gap = n == 1 ? 0 : 0.62;
        for (int i = 0; i < n; i++) {
            int row = i / perRow, col = i % perRow;
            int inRow = Math.min(perRow, n - row * perRow);
            double x = (col - (inRow - 1) / 2.0) * gap;
            double y = 0.75 + (rows - 1 - row) * 0.72;
            Location at = center.clone().add(side.clone().multiply(x)).add(toPlayer.clone().multiply(0.15)).add(0, y, 0);
            at.setYaw(0);
            at.setPitch(0);
            orbs.add(new Orb(order.get(i), at));
        }
        riseEnd = 34 + 2 * n + 10;
        revealAt = new int[n];
        int when = riseEnd;
        for (int i = 0; i < n; i++) {
            if (order.get(i).stars() == 5) when += 12;   // a breath before a 5-star
            revealAt[i] = when;
            when += order.get(i).stars() == 5 ? 14 : 7;
        }
        holdEnd = when + Math.max(1, plugin.getConfig().getInt("animation.hold-seconds", 3)) * 20;
    }

    @Override
    public void run() {
        if (!player.isOnline() || !player.getWorld().equals(center.getWorld())) {
            finish(false);
            return;
        }
        t++;
        boolean sneaking = player.isSneaking();
        if (sneaking && !wasSneaking && t > 3) {      // a new sneak press skips
            finish(true);
            return;
        }
        wasSneaking = sneaking;
        if (t % 20 == 1) player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                new TextComponent(Text.color("&7Sneak to skip")));

        Color tell = Ui.colorOf(best);
        Color ringColor = t < 30 ? NEUTRAL : Fx.lerp(NEUTRAL, tell, (t - 30) / 6.0);

        // 1. the ring draws itself, magic drifts in
        if (t <= 20) {
            if (t == 1) {
                Fx.sound(audience, center, Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.4f);
                Fx.sound(audience, center, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 0.8f);
            }
            Fx.ring(audience, ground, 1.9, ringColor, t / 20.0, t * 0.05, 56);
            Fx.particle(audience, Fx.ENCHANT, center.clone().add(0, 0.6, 0), 6, 1.2, 0.6);
        } else if (t < holdEnd + 1) {
            // 2. full ring, inner ring turning the other way, slow pulse
            if (t % 2 == 0) {
                double pulse = 1.9 + Math.sin(t * 0.25) * 0.05;
                Fx.ring(audience, ground, pulse, ringColor, 1, t * 0.03, 56);
                Fx.ring(audience, ground.clone().add(0, 0.02, 0), 1.1, ringColor, 1, -t * 0.08, 28);
            }
            if (t < riseEnd && t % 3 == 0) {     // spiral rising up the altar
                double a = t * 0.5;
                Fx.particle(audience, Fx.END_ROD, ground.clone().add(Math.cos(a) * 1.3, 0.2 + (t % 30) * 0.06, Math.sin(a) * 1.3), 1, 0, 0);
            }
        }
        if (t == 24) Fx.sound(audience, center, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 0.9f);
        if (t == 30) tellSound();

        // 3. orbs fly out of the altar
        for (int i = 0; i < orbs.size(); i++) {
            int start = 34 + 2 * i;
            Orb o = orbs.get(i);
            if (t == start) spawnOrb(o);
            if (t == start + 1) {
                o.offset.set(0, 0, 0);
                o.scale = orbs.size() > 5 ? 0.5f : 0.62f;
                o.angle += (float) Math.PI;
                o.push(9);
                Fx.sound(audience, o.at, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 0.7f, 0.8f + 0.06f * i);
            }
        }

        // spin + glow trail
        if (t > 34 && t % 10 == 5) for (Orb o : orbs) {
            if (o.display == null) continue;
            o.angle += (float) (Math.PI / 2);
            o.push(10);
        }
        if (t > 34 && t % 4 == 0) for (Orb o : orbs) {
            if (o.display != null && !o.revealed) Fx.dust(audience, o.at, Ui.colorOf(o.result.stars()), 0.8f, 1, 0.12);
        }

        // 4. reveal one by one
        for (int i = 0; i < orbs.size(); i++) if (t == revealAt[i]) reveal(orbs.get(i));

        // 5. fly into the player
        if (t == holdEnd) {
            Location eye = player.getEyeLocation().add(0, -0.4, 0);
            for (Orb o : orbs) {
                if (o.display == null) continue;
                Vector d = eye.toVector().subtract(o.at.toVector());
                o.offset.set((float) d.getX(), (float) d.getY(), (float) d.getZ());
                o.scale = 0.05f;
                o.push(8);
                if (o.label != null) o.label.remove();
            }
            Fx.sound(audience, player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1f, 0.8f);
        }
        if (t == holdEnd + 9) {
            Fx.sound(audience, player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
            finish(true);
        }
    }

    private void tellSound() {
        switch (best) {
            case 5 -> {
                Fx.sound(audience, center, Sound.BLOCK_BELL_RESONATE, 1f, 1.2f);
                Fx.sound(audience, center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.35f, 1.6f);
                Fx.particle(audience, Fx.TOTEM, center.clone().add(0, 0.5, 0), 30, 0.6, 0.35);
            }
            case 4 -> {
                Fx.sound(audience, center, Sound.ENTITY_EVOKER_CAST_SPELL, 0.9f, 1.3f);
                Fx.particle(audience, Fx.WITCH, center.clone().add(0, 0.5, 0), 25, 0.7, 0.1);
            }
            default -> Fx.sound(audience, center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.0f);
        }
    }

    private void spawnOrb(Orb o) {
        Vector back = center.toVector().subtract(o.at.toVector());
        o.offset.set((float) back.getX(), (float) back.getY(), (float) back.getZ());
        o.scale = 0.05f;
        // Set up right after spawning: the entity is only sent to players on the next tick.
        ItemDisplay d = center.getWorld().spawn(o.at, ItemDisplay.class);
        d.setItemStack(new ItemStack(Material.ENDER_EYE));
        d.setBillboard(Display.Billboard.FIXED);
        d.setGlowing(true);
        d.setGlowColorOverride(Ui.colorOf(o.result.stars()));
        d.setBrightness(new Display.Brightness(15, 15));
        d.setTransformation(new Transformation(new Vector3f(o.offset), new Quaternionf(), new Vector3f(0.05f), new Quaternionf()));
        prepare(d);
        o.display = d;
        spawned.add(o.display);
    }

    private void reveal(Orb o) {
        if (o.display == null || !o.display.isValid()) return;
        o.revealed = true;
        PullResult r = o.result;
        ItemStack shown = r.reward().displayItem();
        shown.setAmount(1);
        o.display.setItemStack(shown);
        o.scale *= 1.15f;
        o.push(4);
        Color c = Ui.colorOf(r.stars());
        Fx.dust(audience, o.at, c, 1.4f, 18, 0.25);
        switch (r.stars()) {
            case 5 -> {
                for (int i = 0; i < 24; i++) Fx.dust(audience, o.at.clone().add(0, -1.5 + i * 0.25, 0), c, 1.6f, 2, 0.05);
                Fx.particle(audience, Fx.TOTEM, o.at, 40, 0.3, 0.4);
                Fx.particle(audience, Fx.FIREWORK, o.at, 20, 0.2, 0.15);
                Fx.sound(audience, o.at, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
                Fx.sound(audience, o.at, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1f, 1f);
            }
            case 4 -> {
                Fx.particle(audience, Fx.FIREWORK, o.at, 12, 0.15, 0.08);
                Fx.particle(audience, Fx.WITCH, o.at, 10, 0.2, 0.05);
                Fx.sound(audience, o.at, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
            }
            default -> Fx.sound(audience, o.at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.2f + (float) Math.random() * 0.4f);
        }
        if (r.stars() >= 4) {
            String text = GachaReward.starColor(r.stars()) + GachaReward.starText(r.stars())
                    + (r.stars() == 5 && r.featured() ? " &6✦" : "") + "\n&f" + Text.strip(r.reward().getDisplayName());
            float size = orbs.size() > 5 ? 0.42f : 0.55f;
            TextDisplay d = center.getWorld().spawn(o.at.clone().add(0, 0.38, 0), TextDisplay.class);
            d.setText(Text.color(text));
            d.setBillboard(Display.Billboard.CENTER);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setShadowed(true);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size), new Quaternionf()));
            prepare(d);
            o.label = d;
            spawned.add(o.label);
        }
    }

    /** Animation entities are never saved, and can be hidden from other players. */
    private void prepare(Entity e) {
        e.setPersistent(false);
        e.addScoreboardTag(TAG);
        if (audience.only() != null) {
            e.setVisibleByDefault(false);
            player.showEntity(plugin, e);
        }
    }

    private void finish(boolean openResults) {
        if (finished) return;
        finished = true;
        cancel();
        RUNNING.remove(this);
        release(crate);
        for (Entity e : spawned) if (e.isValid()) e.remove();
        plugin.getPullService().setBusy(player, false);
        if (openResults && player.isOnline()) new SummaryMenu(player, banner, results, crate).open();
    }

    /** Removes animation entities left behind (for example after a crash). */
    public static void cleanup(org.bukkit.World world) {
        for (Entity e : world.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
    }
}
