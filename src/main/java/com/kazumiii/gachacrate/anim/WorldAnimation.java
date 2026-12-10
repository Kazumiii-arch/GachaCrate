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
import org.bukkit.World;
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
 * Base for the in-world wish animations (no resource pack): floating orbs made of display entities
 * that burst into the rewards. Subclasses only write the choreography in {@link #step(int)}.
 * <p>
 * The rewards were already given when the pull happened, so skipping (sneak), logging out or a
 * reload never loses anything.
 */
public abstract class WorldAnimation extends BukkitRunnable {

    private static final Set<WorldAnimation> RUNNING = ConcurrentHashMap.newKeySet();
    private static final Set<String> BUSY_CRATES = ConcurrentHashMap.newKeySet();
    protected static final Color NEUTRAL = Color.fromRGB(225, 225, 255);
    static final String TAG = "gachacrate_fx";

    protected final GachaCrate plugin;
    protected final Player player;
    protected final Banner banner;
    protected final List<PullResult> results;
    protected final PlacedCrate crate;
    protected final Location center;      // top of the crate, or a spot in front of the player
    protected final Location ground;      // floor level around it
    protected final Fx.Audience audience;
    protected final int best;
    protected final List<Orb> orbs = new ArrayList<>();
    private final List<Entity> spawned = new ArrayList<>();
    private boolean wasSneaking = true;
    private boolean finished;
    protected int t;

    /** One reward floating in the air. */
    protected final class Orb {
        public final PullResult result;
        public final Location at;          // final spot in the grid
        public ItemDisplay display;
        public TextDisplay label;
        public final Vector3f offset = new Vector3f();
        public float scale = 0f;
        public float angle = 0f;
        public boolean revealed;

        Orb(PullResult result, Location at) {
            this.result = result;
            this.at = at;
        }

        /** Smoothly moves to the current offset/scale/angle over {@code ticks}. */
        public void push(int ticks) {
            if (display == null || !display.isValid()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ticks);
            display.setTransformation(new Transformation(new Vector3f(offset), new Quaternionf().rotateY(angle),
                    new Vector3f(scale, scale, scale), new Quaternionf()));
        }

        /** Offset that puts the orb at a world location (instead of its grid spot). */
        public void offsetTo(Location where) {
            Vector d = where.toVector().subtract(at.toVector());
            offset.set((float) d.getX(), (float) d.getY(), (float) d.getZ());
        }

        public Location now() {
            return at.clone().add(offset.x, offset.y, offset.z);
        }
    }

    protected WorldAnimation(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        this.plugin = GachaCrate.getInstance();
        this.player = player;
        this.banner = banner;
        this.results = results;
        this.crate = crate;
        int b = 3;
        for (PullResult r : results) b = Math.max(b, r.stars());
        this.best = b;
        this.audience = Fx.Audience.of(player, plugin.getConfig().getBoolean("animation.visible-to-others", true));
        Location top = crate == null ? null : crate.top();
        if (top != null) {
            center = top;
            ground = top.clone().add(0, -0.95, 0);
        } else {
            Vector dir = player.getLocation().getDirection().setY(0);
            if (dir.lengthSquared() < 1e-4) dir = new Vector(0, 0, 1);
            dir.normalize().multiply(2.6);
            Location g = player.getLocation().add(dir).add(0, 0.05, 0);
            g.setYaw(0);
            g.setPitch(0);
            ground = g;
            center = g.clone().add(0, 0.9, 0);
        }
        List<PullResult> order = new ArrayList<>(results);
        order.sort(Comparator.comparingInt(PullResult::stars));   // best comes last
        layout(order);
    }

    // ------------------------------------------------------------------ registry
    /** Claims a crate for one wish. False if someone else is wishing on it. */
    public static boolean reserve(PlacedCrate crate) {
        return crate == null || BUSY_CRATES.add(crate.key());
    }

    public static void release(PlacedCrate crate) {
        if (crate != null) BUSY_CRATES.remove(crate.key());
    }

    public static boolean isBusy(PlacedCrate crate) {
        return crate != null && BUSY_CRATES.contains(crate.key());
    }

    public static void stopAll() {
        for (WorldAnimation a : new ArrayList<>(RUNNING)) a.finish(false);
    }

    public static void cleanup(World world) {
        for (Entity e : world.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
    }

    public void start() {
        RUNNING.add(this);
        plugin.getPullService().setBusy(player, true);
        runTaskTimer(plugin, 1L, 1L);
    }

    // ------------------------------------------------------------------ loop
    @Override
    public final void run() {
        if (!player.isOnline() || !player.getWorld().equals(center.getWorld())) {
            finish(false);
            return;
        }
        t++;
        boolean sneaking = player.isSneaking();
        if (sneaking && !wasSneaking && t > 3) {
            finish(true);
            return;
        }
        wasSneaking = sneaking;
        if (t % 20 == 1) player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(com.kazumiii.gachacrate.util.Lang.get("pull.skip-hint")));
        step(t);
    }

    /** One tick of the choreography. Call {@link #finish(boolean)} when done. */
    protected abstract void step(int t);

    /** Grid of spots above the altar facing the player (rows of up to 5). */
    private void layout(List<PullResult> order) {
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
    }

    protected float orbScale() {
        return orbs.size() > 5 ? 0.5f : 0.62f;
    }

    // ------------------------------------------------------------------ building blocks
    /** Spawns an orb (a glowing mystery item) that starts at {@code from}, tiny. */
    protected void spawnOrb(Orb o, Location from, Material look, boolean rarityGlow) {
        o.offsetTo(from);
        o.scale = 0.05f;
        ItemDisplay d = center.getWorld().spawn(o.at, ItemDisplay.class);
        d.setItemStack(new ItemStack(look));
        d.setBillboard(Display.Billboard.FIXED);
        d.setGlowing(true);
        d.setGlowColorOverride(rarityGlow ? Ui.colorOf(o.result.stars()) : NEUTRAL);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setTransformation(new Transformation(new Vector3f(o.offset), new Quaternionf(), new Vector3f(o.scale), new Quaternionf()));
        prepare(d);
        o.display = d;
    }

    /** Turns an orb into its reward, with a burst sized to the rarity. */
    protected void reveal(Orb o) {
        if (o.display == null || !o.display.isValid() || o.revealed) return;
        o.revealed = true;
        PullResult r = o.result;
        ItemStack shown = r.reward().displayItem();
        shown.setAmount(1);
        o.display.setItemStack(shown);
        o.display.setGlowColorOverride(Ui.colorOf(r.stars()));
        o.scale = orbScale() * 1.15f;
        o.push(4);
        Location at = o.now();
        Color c = Ui.colorOf(r.stars());
        Fx.dust(audience, at, c, 1.4f, 18, 0.25);
        switch (r.stars()) {
            case 5 -> {
                for (int i = 0; i < 24; i++) Fx.dust(audience, at.clone().add(0, -1.5 + i * 0.25, 0), c, 1.6f, 2, 0.05);
                Fx.particle(audience, Fx.TOTEM, at, 40, 0.3, 0.4);
                Fx.particle(audience, Fx.FIREWORK, at, 20, 0.2, 0.15);
                Fx.sound(audience, at, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
                Fx.sound(audience, at, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1f, 1f);
            }
            case 4 -> {
                Fx.particle(audience, Fx.FIREWORK, at, 12, 0.15, 0.08);
                Fx.particle(audience, Fx.WITCH, at, 10, 0.2, 0.05);
                Fx.sound(audience, at, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
            }
            default -> Fx.sound(audience, at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.2f + (float) Math.random() * 0.4f);
        }
        if (r.stars() >= 4) {
            String text = GachaReward.starColor(r.stars()) + GachaReward.starText(r.stars())
                    + (r.stars() == 5 && r.featured() ? " &6✦" : "") + "\n&f" + Text.strip(r.reward().getDisplayName());
            float size = orbs.size() > 5 ? 0.42f : 0.55f;
            TextDisplay d = center.getWorld().spawn(at.clone().add(0, 0.38, 0), TextDisplay.class);
            d.setText(Text.color(text));
            d.setBillboard(Display.Billboard.CENTER);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setShadowed(true);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size), new Quaternionf()));
            prepare(d);
            o.label = d;
        }
    }

    /** Ticks at which each orb is revealed, starting at {@code from}: 7 apart, a pause before 5-stars. */
    protected int[] revealSchedule(int from) {
        int[] at = new int[orbs.size()];
        int when = from;
        for (int i = 0; i < orbs.size(); i++) {
            if (orbs.get(i).result.stars() == 5) when += 12;
            at[i] = when;
            when += orbs.get(i).result.stars() == 5 ? 14 : 7;
        }
        return at;
    }

    protected int holdTicks() {
        return Math.max(1, plugin.getConfig().getInt("animation.hold-seconds", 3)) * 20;
    }

    /** Sends every orb into the player. Call {@link #finish} about 9 ticks later. */
    protected void collect() {
        Location eye = player.getEyeLocation().add(0, -0.4, 0);
        for (Orb o : orbs) {
            if (o.display == null) continue;
            o.offsetTo(eye);
            o.scale = 0.05f;
            o.push(8);
            if (o.label != null) o.label.remove();
        }
        Fx.sound(audience, player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1f, 0.8f);
    }

    /** The rarity "tell": sound and particles in the best rarity's color. */
    protected void tell(Location at) {
        switch (best) {
            case 5 -> {
                Fx.sound(audience, at, Sound.BLOCK_BELL_RESONATE, 1f, 1.2f);
                Fx.sound(audience, at, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.35f, 1.6f);
                Fx.particle(audience, Fx.TOTEM, at, 30, 0.6, 0.35);
            }
            case 4 -> {
                Fx.sound(audience, at, Sound.ENTITY_EVOKER_CAST_SPELL, 0.9f, 1.3f);
                Fx.particle(audience, Fx.WITCH, at, 25, 0.7, 0.1);
            }
            default -> Fx.sound(audience, at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.0f);
        }
    }

    /** Animation entities are never saved, and can be hidden from other players. */
    protected void prepare(Entity e) {
        e.setPersistent(false);
        e.addScoreboardTag(TAG);
        if (audience.only() != null) {
            e.setVisibleByDefault(false);
            player.showEntity(plugin, e);
        }
        spawned.add(e);
    }

    protected void finish(boolean openResults) {
        if (finished) return;
        finished = true;
        cancel();
        RUNNING.remove(this);
        release(crate);
        for (Entity e : spawned) if (e.isValid()) e.remove();
        plugin.getPullService().setBusy(player, false);
        if (openResults && player.isOnline()) {
            Fx.sound(audience, player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
            new SummaryMenu(player, banner, results, crate).open();
        }
    }
}
