package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.anim.WorldAnimation;
import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaException;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.gacha.PullService;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** All rewards of a pull, best first, each above a pane in its rarity color, with Back and Again. */
public class SummaryMenu extends Menu {

    private static final int[] SLOTS = {11, 12, 13, 14, 15, 29, 30, 31, 32, 33};

    private final Banner banner;
    private final List<PullResult> sorted;
    private final PlacedCrate crate;
    private final int count;

    public SummaryMenu(Player player, Banner banner, List<PullResult> results, PlacedCrate crate) {
        super(player);
        this.banner = banner;
        this.sorted = PullService.bestFirst(results);
        this.crate = crate;
        this.count = results.size();
    }

    @Override
    protected String getTitle() {
        int fives = 0, fours = 0;
        for (PullResult r : sorted) {
            if (r.stars() == 5) fives++;
            else if (r.stars() == 4) fours++;
        }
        return Text.color(com.kazumiii.gachacrate.util.Lang.get("menu.results-title") + " " + (fives > 0 ? "&6" + fives + "★ " : "") + (fours > 0 ? "&5" + fours + "★" : ""));
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < sorted.size() && i < SLOTS.length; i++) {
            PullResult r = sorted.get(i);
            ItemStack shown = r.reward().displayItem();
            if (r.stars() == 5 && r.featured()) shown = Items.copy(shown).addLore(List.of(com.kazumiii.gachacrate.util.Lang.get("menu.rate-up"))).build();
            int slot = count == 1 ? 22 : SLOTS[i];
            item(slot, shown);
            item(slot + 9, Items.filler(Ui.paneOf(r.stars())));
            if (count == 1) item(slot - 9, Items.filler(Ui.paneOf(r.stars())));
        }
        button(48, Items.of(Material.ARROW).name(com.kazumiii.gachacrate.util.Lang.get("menu.back")).build(), e -> openLater(new BannerMenu(player, banner, crate)));
        button(50, Items.of(count == 10 ? Material.AMETHYST_CLUSTER : Material.AMETHYST_SHARD).name(com.kazumiii.gachacrate.util.Lang.get("menu.wish-again", "%count%", count))
                .lore(com.kazumiii.gachacrate.util.Lang.get("menu.cost", "%price%", Ui.number((long) banner.getCost() * count),
                                "%gems%", Text.strip(plugin().getPullService().gemName())),
                        com.kazumiii.gachacrate.util.Lang.get("menu.you-have", "%amount%", "&d" + Ui.number(plugin().getProfiles().get(player).getGems())))
                .amount(count).build(), e -> again());
    }

    private void again() {
        if (!WorldAnimation.reserve(crate)) {
            errorSound();
            com.kazumiii.gachacrate.util.Lang.send(player, "crate.in-use");
            return;
        }
        try {
            List<PullResult> next = plugin().getPullService().pull(player, banner, count);
            PullAnimation.play(player, banner, next, crate);
        } catch (GachaException e) {
            WorldAnimation.release(crate);
            errorSound();
            Text.send(player, e.getMessage());
        }
    }
}
