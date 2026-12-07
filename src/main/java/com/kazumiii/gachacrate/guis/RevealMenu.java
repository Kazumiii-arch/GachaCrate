package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.pack.Canvas;
import com.kazumiii.gachacrate.pack.Glyph;
import com.kazumiii.gachacrate.pack.Glyphs;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.kazumiii.gachacrate.pack.Layout.*;

/**
 * Shows the rewards one at a time, lowest rarity first so the best comes last: the card appears,
 * then its stars pop in. Click anywhere for the next one; » skips to the results.
 */
public class RevealMenu extends Menu {

    private static final int[] CARD_SLOTS = {12, 13, 14, 21, 22, 23, 30, 31, 32};
    private static final int[] RING = {12, 13, 14, 23, 32, 31, 30, 21};

    private final Banner banner;
    private final List<PullResult> results;
    private final List<PullResult> order;
    private int index;
    private int stage;          // 0 = burst only, 1 = card, 2.. = stars shown + 1
    private int burstFrame;
    private BukkitTask task;

    public RevealMenu(Player player, Banner banner, List<PullResult> results) {
        super(player);
        this.banner = banner;
        this.results = results;
        this.order = new ArrayList<>(results);
        order.sort(Comparator.comparingInt(PullResult::stars));
    }

    private boolean fancy() {
        return plugin().getPack().has(player);
    }

    private PullResult current() {
        return order.get(index);
    }

    @Override
    protected String getTitle() {
        PullResult r = current();
        String name = r.reward().getDisplayName();
        if (!fancy()) {
            String stars = stage >= 1 ? GachaReward.starColor(r.stars()) + GachaReward.starText(Math.min(r.stars(), Math.max(0, stage - 1))) : "";
            return Text.color((order.size() > 1 ? "&8" + (index + 1) + "/" + order.size() + " " : "") + (stage >= 1 ? name + " " + stars : "&8..."));
        }
        Glyphs g = plugin().getPack().glyphs();
        String color = Ui.colorOf(r.stars());
        Canvas c = new Canvas(g);
        c.draw(g.picture("art:reveal"), BG_X).draw(g.picture("chrome_reveal"), BG_X);
        if (r.stars() >= 4) c.draw(g.get("burst:" + color + ":" + burstFrame), BURST_X);
        Glyph icon = null;
        if (stage >= 1) {
            c.draw(g.get("card:" + color + "@reveal"), CARD_X);
            Glyph art = g.get("cardart:" + r.reward().getId() + "@reveal");
            if (art != null) c.draw(art, ART_X);
            else icon = g.get("icon:" + r.reward().displayItem().getType().name() + "@reveal");
            int shown = Math.min(r.stars(), stage - 1);
            if (shown > 0) {
                Glyph stars = g.get("stars:" + shown + ":" + color + "@reveal");
                int full = g.get("stars:" + r.stars() + ":" + color + "@reveal") == null ? 0
                        : g.get("stars:" + r.stars() + ":" + color + "@reveal").advance() - 1;
                if (stars != null) c.draw(stars, CENTER_X - full / 2);   // stars fill in left to right
            }
        }
        if (order.size() > 1) c.draw(g.get("skip"), SKIP_X);
        if (stage >= 1) {
            String tag = r.stars() == 5 && r.featured() ? " &6✦" : "";
            c.centered(Text.color(name + tag), CENTER_X);
        }
        if (order.size() > 1) c.right(Text.color("&7" + (index + 1) + "/" + order.size()), 168);
        if (icon != null) c.draw(icon, ICON_X);
        return c.build();
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        PullResult r = current();
        boolean fancy = fancy();
        boolean bigPicture = fancy && (plugin().getPack().glyphs().has("cardart:" + r.reward().getId() + "@reveal")
                || plugin().getPack().glyphs().has("icon:" + r.reward().displayItem().getType().name() + "@reveal"));
        ItemStack shown = r.reward().displayItem();
        for (int i = 0; i < 54; i++) button(i, null, e -> next());
        if (!fancy) {
            fill(Material.BLACK_STAINED_GLASS_PANE);
            for (int i = 0; i < 54; i++) button(i, inventory.getItem(i), e -> next());
            Material ring = stage >= 1 ? Ui.paneOf(r.stars()) : Material.WHITE_STAINED_GLASS_PANE;
            int lit = stage >= 1 ? RING.length : Math.min(RING.length, burstFrame * 2 + 2);
            for (int i = 0; i < lit; i++) button(RING[i], Items.filler(ring), e -> next());
            if (stage >= 1) button(22, shown, e -> next());
        } else if (stage >= 1) {
            ItemStack tip = Ui.invisibleCopy(shown);
            for (int s : CARD_SLOTS) button(s, tip, e -> next());
            if (!bigPicture) button(22, shown, e -> next());
        }
        if (order.size() > 1) {
            ItemStack skip = fancy ? Ui.invisible("&eSkip to results »", List.of())
                    : Items.of(Material.ARROW).name("&eSkip to results »").build();
            button(53, skip, e -> summary());
        }
    }

    @Override
    public void open() {
        super.open();
        startStage();
    }

    /** Runs the card-in and star-pop timeline for the current reward. */
    private void startStage() {
        if (task != null) task.cancel();
        stage = 0;
        burstFrame = 0;
        int stars = current().stars();
        task = new org.bukkit.scheduler.BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!isOpen()) {
                    cancel();
                    return;
                }
                t++;
                boolean changed = false;
                if (stage <= stars && t % 3 == 0) {
                    stage++;
                    changed = true;
                    if (stage == 1) appear(stars);
                    else PullAnimation.sound(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 0.9f + 0.15f * (stage - 1));
                } else if (stage > stars && current().stars() >= 4 && t % 5 == 0 && t < 200) {
                    burstFrame = (burstFrame + 1) % 4;   // slow spin of the light behind the card
                    changed = true;
                } else if (stage == 0 && !fancy() && t % 2 == 0) {
                    burstFrame++;
                    changed = true;
                }
                if (changed) redraw();
                if (t >= 200) cancel();
            }
        }.runTaskTimer(plugin(), 1L, 1L);
        redraw();
    }

    private void appear(int stars) {
        switch (stars) {
            case 5 -> {
                PullAnimation.sound(player, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.0f);
                PullAnimation.sound(player, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.6f);
            }
            case 4 -> PullAnimation.sound(player, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.3f);
            default -> PullAnimation.sound(player, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 1f, 1.2f);
        }
    }

    private void redraw() {
        refresh();
        retitle(getTitle());
    }

    private void next() {
        if (stage <= current().stars()) {           // still animating: show it all at once
            boolean appeared = stage >= 1;
            stage = current().stars() + 1;
            if (!appeared) appear(current().stars());
            redraw();
            return;
        }
        if (index + 1 < order.size()) {
            index++;
            startStage();
        } else {
            summary();
        }
    }

    private void summary() {
        if (task != null) task.cancel();
        openLater(new SummaryMenu(player, banner, results));
    }

    @Override
    protected void onClose() {
        if (task != null) task.cancel();
    }
}
