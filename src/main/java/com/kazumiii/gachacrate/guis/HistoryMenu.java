package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.profile.Profile;
import com.kazumiii.gachacrate.profile.PullRecord;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** The player's last pulls, newest first. */
public class HistoryMenu extends Menu {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.ROOT);
    private final Banner back;
    private final com.kazumiii.gachacrate.crate.PlacedCrate crate;
    private int page;

    public HistoryMenu(Player player, Banner back, com.kazumiii.gachacrate.crate.PlacedCrate crate, int page) {
        super(player);
        this.back = back;
        this.crate = crate;
        this.page = page;
    }

    @Override
    protected String getTitle() {
        return com.kazumiii.gachacrate.util.Lang.get("menu.history-title");
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        Profile p = plugin().getProfiles().get(player);
        List<PullRecord> all = p.getHistory();
        int per = 45, pages = Math.max(1, (all.size() + per - 1) / per);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < per && page * per + i < all.size(); i++) {
            PullRecord r = all.get(page * per + i);
            GachaReward reward = plugin().getRewardCatalog().get(r.reward());
            Banner b = plugin().getBanners().get(r.banner());
            ItemStack base = reward != null ? reward.displayItem() : new ItemStack(Material.PAPER);
            item(i, Items.copy(base).name(GachaReward.starColor(r.stars()) + r.name())
                    .lore(GachaReward.starColor(r.stars()) + GachaReward.starText(r.stars()) + (r.featured() ? " &6✦ Rate up" : ""),
                            "&7" + WHEN.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(r.time()), ZoneId.systemDefault())),
                            "&7Banner: &f" + (b == null ? r.banner() : Text.strip(b.getDisplayName())),
                            r.stars() == 5 ? "&7Pity: &f" + r.pity() : "")
                    .glow(r.stars() == 5).hideAll().build());
        }
        for (int s = 45; s < 54; s++) item(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        item(47, Items.of(Material.NETHER_STAR).name("&eTotals")
                .lore("&7Pulls: &f" + p.getTotalPulls(), "&65★: &f" + p.getStarCount(5), "&d4★: &f" + p.getStarCount(4),
                        "&7Gems spent: &d" + Ui.number(p.getGemsSpent())).build());
        if (page > 0) button(45, Items.of(Material.ARROW).name("&eNewer").build(), e -> {
            page--;
            refresh();
        });
        if (page < pages - 1) button(53, Items.of(Material.ARROW).name("&eOlder").build(), e -> {
            page++;
            refresh();
        });
        button(49, Items.of(Material.OAK_DOOR).name(com.kazumiii.gachacrate.util.Lang.get("menu.back")).build(), e -> {
            if (back != null) openLater(new BannerMenu(player, back, crate));
            else player.closeInventory();
        });
        if (all.isEmpty()) item(22, Items.of(Material.PAPER).name("&7No wishes yet").build());
    }
}
