package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaException;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.gacha.PullService;
import com.kazumiii.gachacrate.pack.Canvas;
import com.kazumiii.gachacrate.pack.Glyphs;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.kazumiii.gachacrate.pack.Layout.*;

/** All rewards of a pull, best first, with "Back" and "Again" buttons. */
public class SummaryMenu extends Menu {

    private final Banner banner;
    private final List<PullResult> sorted;
    private final int count;

    public SummaryMenu(Player player, Banner banner, List<PullResult> results) {
        super(player);
        this.banner = banner;
        this.sorted = PullService.bestFirst(results);
        this.count = results.size();
    }

    private boolean fancy() {
        return plugin().getPack().has(player);
    }

    /** Slot of the i-th reward: one reward sits in the middle of the top row. */
    private int slot(int i) {
        return count == 1 ? 4 : SUMMARY_SLOTS[i];
    }

    @Override
    protected String getTitle() {
        int fives = 0, fours = 0;
        for (PullResult r : sorted) {
            if (r.stars() == 5) fives++;
            else if (r.stars() == 4) fours++;
        }
        String recap = (fives > 0 ? "&6" + fives + "★ " : "") + (fours > 0 ? "&d" + fours + "★" : "");
        if (!fancy()) return Text.color("&8Results " + recap);
        Glyphs g = plugin().getPack().glyphs();
        Canvas c = new Canvas(g);
        c.draw(g.picture("art:reveal"), BG_X).draw(g.picture(count == 1 ? "chrome_summary_1" : "chrome_summary_10"), BG_X);
        for (int i = 0; i < sorted.size() && i < SUMMARY_SLOTS.length; i++) {
            int s = slot(i);
            c.draw(g.get("slot:" + Ui.colorOf(sorted.get(i).stars()) + (s < 9 ? "@row0" : "@row2")), slotX(s) - 3);
        }
        BannerMenu.cost(c, g, (long) banner.getCost() * count, RIGHT_CENTER);
        c.centered(Text.color("&fResults"), CENTER_X);
        return c.build();
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        boolean fancy = fancy();
        if (!fancy) fill(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < sorted.size() && i < SUMMARY_SLOTS.length; i++) {
            PullResult r = sorted.get(i);
            ItemStack shown = r.reward().displayItem();
            if (r.stars() == 5 && r.featured()) {
                List<String> lore = new ArrayList<>();
                lore.add("&6✦ Rate up");
                shown = Items.copy(shown).addLore(Text.color(lore)).build();
            }
            item(slot(i), shown);
            if (!fancy && count > 1) {
                int below = slot(i) + 9;
                if (below < 54 && below / 9 != 4) item(below, Items.filler(Ui.paneOf(r.stars())));
            }
        }
        String again = "&6&lWish again ×" + count;
        List<String> lore = List.of("&7Cost: &d" + Ui.number((long) banner.getCost() * count) + " "
                        + Text.strip(plugin().getPullService().gemName()),
                "&7You have: &d" + Ui.number(plugin().getProfiles().get(player).getGems()));
        if (fancy) {
            ItemStack back = Ui.invisible("&eBack to the banner", List.of());
            ItemStack more = Ui.invisible(again, lore);
            for (int s : LEFT_BUTTON) button(s, back, e -> back());
            for (int s : RIGHT_BUTTON) button(s, more, e -> again());
        } else {
            button(48, Items.of(Material.ARROW).name("&eBack to the banner").build(), e -> back());
            button(50, Items.of(count == 10 ? Material.AMETHYST_CLUSTER : Material.AMETHYST_SHARD)
                    .name(again).lore(lore).amount(count).build(), e -> again());
        }
    }

    private void back() {
        openLater(new BannerMenu(player, banner));
    }

    private void again() {
        try {
            List<PullResult> next = plugin().getPullService().pull(player, banner, count);
            PullAnimation.play(player, banner, next);
        } catch (GachaException e) {
            errorSound();
            Text.send(player, e.getMessage());
        }
    }
}
