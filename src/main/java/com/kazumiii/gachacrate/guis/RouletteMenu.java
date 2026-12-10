package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.anim.WorldAnimation;
import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Roulette: the classic crate spinner. Rewards scroll along the middle row and slow down until the
 * real reward stops under the arrows. Multi-pulls spin once per reward (faster), best last.
 * Click anywhere to skip to the results.
 */
public class RouletteMenu extends Menu {

    private static final int ROW = 18;          // reel = slots 18..26, winner under 22
    private final Banner banner;
    private final List<PullResult> results;
    private final List<PullResult> order;
    private final PlacedCrate crate;
    private final List<GachaReward> pool = new ArrayList<>();
    private BukkitTask task;
    private boolean done;

    public RouletteMenu(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        super(player);
        this.banner = banner;
        this.results = results;
        this.crate = crate;
        this.order = new ArrayList<>(results);
        order.sort(Comparator.comparingInt(PullResult::stars));
        Banner.Contents c = banner.contents(plugin().getRewardCatalog());
        pool.addAll(c.three());
        pool.addAll(c.other4());
        pool.addAll(c.featured4());
        pool.addAll(c.other5());
        pool.addAll(c.featured5());
    }

    @Override
    protected String getTitle() {
        return Text.color(banner.getDisplayName());
    }

    @Override
    protected int getSize() {
        return 45;
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        item(4, Items.of(Material.HOPPER).name("&e▼").build());
        item(40, Items.of(Material.LIGHTNING_ROD).name("&e▲").build());
        for (int i = 0; i < 45; i++) if (i != 4 && i != 40) button(i, inventory.getItem(i), e -> skip());
    }

    @Override
    public void open() {
        super.open();
        plugin().getPullService().setBusy(player, true);
        WorldAnimation.release(crate);   // the spinner runs in a menu, the crate is free right away
        task = new BukkitRunnable() {
            int index = 0;
            List<ItemStack> reel;
            int pos, steps, wait, shown;

            @Override
            public void run() {
                if (!isOpen()) {
                    stop(false);
                    return;
                }
                if (reel == null) {
                    if (index >= order.size()) {
                        stop(true);
                        return;
                    }
                    setup(order.get(index));
                    return;
                }
                if (wait-- > 0) return;
                if (pos < steps) {
                    pos++;
                    paint();
                    float k = (float) pos / steps;
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.35f, 1.6f - k * 0.6f);
                    int slowest = order.size() > 1 ? 4 : 7;
                    wait = (int) (k * k * slowest);
                    return;
                }
                if (shown++ == 0) land(order.get(index));
                if (shown > (order.size() > 1 ? 12 : 30)) {
                    index++;
                    reel = null;
                }
            }

            private void setup(PullResult r) {
                steps = order.size() > 1 ? 18 : 34;
                reel = new ArrayList<>();
                for (int i = 0; i < steps + 9; i++) reel.add(filler());
                ItemStack win = r.reward().displayItem();
                reel.set(steps + 4, win);
                pos = 0;
                wait = 0;
                shown = 0;
                for (int s = 9; s < 18; s++) inventory.setItem(s, Items.filler(Material.GRAY_STAINED_GLASS_PANE));
                for (int s = 27; s < 36; s++) inventory.setItem(s, Items.filler(Material.GRAY_STAINED_GLASS_PANE));
                paint();
            }

            private void paint() {
                for (int i = 0; i < 9; i++) inventory.setItem(ROW + i, reel.get(pos + i));
            }

            private void land(PullResult r) {
                Material pane = Ui.paneOf(r.stars());
                for (int s = 9; s < 18; s++) inventory.setItem(s, Items.filler(pane));
                for (int s = 27; s < 36; s++) inventory.setItem(s, Items.filler(pane));
                inventory.setItem(ROW + 4, Items.copy(r.reward().displayItem()).glow(r.stars() >= 4).build());
                switch (r.stars()) {
                    case 5 -> {
                        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
                        player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1f, 1f);
                    }
                    case 4 -> player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                    default -> player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.3f);
                }
            }
        }.runTaskTimer(plugin(), 2L, 1L);
    }

    /** A random reward for the reel, mostly 3-stars so a gold one feels special. */
    private ItemStack filler() {
        if (pool.isEmpty()) return Items.filler(Material.GLASS_PANE);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        int want = rnd.nextDouble() < 0.08 ? 5 : rnd.nextDouble() < 0.25 ? 4 : 3;
        List<GachaReward> pick = new ArrayList<>();
        for (GachaReward g : pool) if (g.getStars() == want) pick.add(g);
        if (pick.isEmpty()) pick = pool;
        ItemStack item = pick.get(rnd.nextInt(pick.size())).displayItem();
        return item;
    }

    private void skip() {
        stop(true);
    }

    private void stop(boolean openResults) {
        if (done) return;
        done = true;
        if (task != null) task.cancel();
        plugin().getPullService().setBusy(player, false);
        if (openResults && player.isOnline()) openLater(new SummaryMenu(player, banner, results, crate));
    }

    @Override
    protected void onClose() {
        if (!done) stop(false);
    }
}
