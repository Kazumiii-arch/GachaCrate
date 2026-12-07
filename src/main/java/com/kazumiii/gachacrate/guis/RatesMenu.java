package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.engine.Odds;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.gacha.engine.Rules;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Every reward on a banner with the real odds, pity rules and the player's own pity. */
public class RatesMenu extends Menu {

    private final Banner banner;
    private final com.kazumiii.gachacrate.crate.PlacedCrate crate;
    private int page;

    public RatesMenu(Player player, Banner banner, com.kazumiii.gachacrate.crate.PlacedCrate crate) {
        super(player);
        this.banner = banner;
        this.crate = crate;
    }

    @Override
    protected String getTitle() {
        return com.kazumiii.gachacrate.util.Lang.get("menu.rates-title", "%banner%", Text.strip(banner.getDisplayName()));
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        Rules r = banner.getRules();
        Banner.Contents c = banner.contents(plugin().getRewardCatalog());
        PityState st = plugin().getProfiles().get(player).pity(banner.getPityGroup());

        item(2, Items.of(Material.NETHER_STAR).name("&6★★★★★ &f" + Text.number(r.rate5) + "%")
                .lore("&7With pity: &f" + Text.number(Odds.consolidated5(r)) + "% &7per pull",
                        "&7Chance rises after pull &f" + r.softPity5,
                        "&7Guaranteed by pull &f" + r.hardPity5,
                        "&7About &f" + Math.round(Odds.averagePulls5(r)) + " &7pulls on average",
                        c.featured5().isEmpty() ? "" : "&7Rate up: &f" + Text.number(r.featured5) + "% &7chance"
                                + (r.guarantee ? ", then guaranteed" : "")).build());
        item(4, Items.of(Material.AMETHYST_CLUSTER).name("&d★★★★ &f" + Text.number(r.rate4) + "%")
                .lore("&7At least one every &f" + r.hardPity4 + " &7pulls").build());
        item(6, Items.of(Material.CLOCK).name("&eYour pity")
                .lore("&7Pulls since your last 5★: &f" + st.pity5,
                        "&75★ guaranteed within &f" + (r.hardPity5 - st.pity5),
                        "&7Pulls since your last 4★: &f" + st.pity4,
                        st.guaranteed5 ? "&6Next 5★ is the rate-up reward" : "&7Next 5★: 50/50",
                        "&8Shared by all '" + banner.getPityGroup() + "' banners").build());

        List<ItemStack> all = new ArrayList<>();
        add(all, c.featured5(), "&6✦ Rate up");
        add(all, c.other5(), null);
        add(all, c.featured4(), "&d✦ Rate up");
        add(all, c.other4(), null);
        add(all, c.three(), null);
        int per = 36, pages = Math.max(1, (all.size() + per - 1) / per);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < per && page * per + i < all.size(); i++) item(9 + i, all.get(page * per + i));
        if (page > 0) button(45, Items.of(Material.ARROW).name("&ePrevious page").build(), e -> {
            page--;
            refresh();
        });
        if (page < pages - 1) button(53, Items.of(Material.ARROW).name("&eNext page").build(), e -> {
            page++;
            refresh();
        });
        button(49, Items.of(Material.OAK_DOOR).name(com.kazumiii.gachacrate.util.Lang.get("menu.back")).build(), e -> openLater(new BannerMenu(player, banner, crate)));
    }

    private void add(List<ItemStack> to, List<GachaReward> rewards, String tag) {
        for (GachaReward r : rewards) {
            ItemStack shown = r.displayItem();
            if (tag != null) shown = Items.copy(shown).addLore(List.of(Text.color(tag))).build();
            to.add(shown);
        }
    }
}
