package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.anim.WorldAnimation;
import com.kazumiii.gachacrate.commands.GachaCommand;
import com.kazumiii.gachacrate.crate.PlacedCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaException;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.profile.Profile;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import com.kazumiii.gachacrate.util.Lang;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The wish menu of a crate (or of a banner, from /gacha):
 * <pre>
 *  row 0  banner tabs (when several are running)
 *  row 1  ░ ░ ░ ░ [5★ rate-up] ░ ░ ░ ░
 *  row 2  ░ ░ [4★] [4★] [4★] ░ ░ ░ ░      (rate-up 4-stars)
 *  row 3  ░ ░ ░ ░ [your pity] ░ ░ ░ ░
 *  row 4  ░ ░ [Wish ×1] ░ [gems] ░ [Wish ×10] ░ ░
 *  row 5  [daily] ░ [rates] ░ ░ ░ [history] ░ ░
 * </pre>
 */
public class BannerMenu extends Menu {

    private final Banner banner;
    private final PlacedCrate crate;

    public BannerMenu(Player player, Banner banner, PlacedCrate crate) {
        super(player);
        this.banner = banner;
        this.crate = crate;
    }

    /** Opens the first running banner, or tells the player there is none. */
    public static void openDefault(Player player) {
        List<Banner> active = com.kazumiii.gachacrate.GachaCrate.getInstance().getBanners().active();
        if (active.isEmpty()) {
            com.kazumiii.gachacrate.util.Lang.send(player, "general.no-banners");
            return;
        }
        new BannerMenu(player, active.get(0), null).open();
    }

    private Profile profile() {
        return plugin().getProfiles().get(player);
    }

    @Override
    protected String getTitle() {
        return Text.color(banner.getDisplayName());
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        Material frame = banner.getType() == Banner.Type.LIMITED ? Material.ORANGE_STAINED_GLASS_PANE : Material.LIGHT_BLUE_STAINED_GLASS_PANE;
        for (int s : new int[]{9, 17, 18, 26, 27, 35, 36, 44}) item(s, Items.filler(frame));
        if (crate == null) tabs();

        Banner.Contents c = banner.contents(plugin().getRewardCatalog());
        if (!c.featured5().isEmpty()) {
            GachaReward f = c.featured5().get(0);
            item(13, Items.copy(f.displayItem()).addLore(List.of("", Lang.get("menu.rate-up") + " &7(" + Text.number(banner.getRules().featured5) + "%)"))
                    .glow(true).build());
            item(12, Items.filler(Material.YELLOW_STAINED_GLASS_PANE));
            item(14, Items.filler(Material.YELLOW_STAINED_GLASS_PANE));
        } else {
            item(13, Items.of(Material.NETHER_STAR).name(banner.getDisplayName())
                    .lore(new ArrayList<>(banner.getDescription())).glow(true).build());
        }
        int[] fourSlots = {21, 22, 23};
        for (int i = 0; i < Math.min(3, c.featured4().size()); i++) {
            item(fourSlots[i], Items.copy(c.featured4().get(i).displayItem()).addLore(List.of("", Lang.get("menu.rate-up-4"))).build());
        }

        PityState st = profile().pity(banner.getPityGroup());
        List<String> pity = new ArrayList<>();
        pity.add(Lang.get("menu.pity-since", "%pity%", st.pity5));
        pity.add(Lang.get("menu.pity-5", "%left%", banner.getRules().hardPity5 - st.pity5));
        pity.add(Lang.get("menu.pity-4", "%left%", banner.getRules().hardPity4 - st.pity4));
        pity.add(Lang.get(st.guaranteed5 ? "menu.pity-guaranteed" : "menu.pity-5050"));
        if (banner.getEnds() != null) pity.add(Lang.get("menu.ends-in", "%time%", GachaCommand.left(banner.getEnds())));
        item(31, Items.of(Material.CLOCK).name(Lang.get("menu.your-pity")).lore(pity).build());

        button(38, wishItem(1, Material.AMETHYST_SHARD), e -> wish(1));
        button(42, wishItem(10, Material.AMETHYST_CLUSTER), e -> wish(10));
        boolean shop = plugin().getGemShop().available();
        button(40, Items.of(Material.AMETHYST_BLOCK).name("&d" + Ui.number(profile().getGems()) + " "
                + Text.strip(plugin().getPullService().gemName())).lore(shop ? List.of(Lang.get("menu.balance"), "", Lang.get("menu.buy-more"))
                : List.of(Lang.get("menu.balance"))).build(), shop ? e -> openLater(new GemShopMenu(player, new BannerMenu(player, banner, crate))) : null);

        button(47, Items.of(Material.BOOK).name(Lang.get("menu.rates-button"))
                .lore(Lang.get("menu.rates-lore")).build(),
                e -> openLater(new RatesMenu(player, banner, crate)));
        button(51, Items.of(Material.WRITABLE_BOOK).name(Lang.get("menu.history-button")).lore(Lang.get("menu.history-lore")).build(),
                e -> openLater(new HistoryMenu(player, banner, crate, 0)));
        int daily = plugin().getConfig().getInt("gems.daily", 0);
        if (daily > 0) {
            boolean claimed = java.time.LocalDate.now().toString().equals(profile().getLastDailyClaim());
            button(45, Items.of(claimed ? Material.MINECART : Material.CHEST_MINECART)
                    .name(claimed ? Lang.get("menu.daily-claimed") : Lang.get("menu.daily-claim", "%amount%", daily, "%gems%", Text.strip(plugin().getPullService().gemName())))
                    .lore(claimed ? Lang.get("menu.daily-tomorrow") : Lang.get("menu.daily-lore")).glow(!claimed).build(), e -> {
                player.performCommand("gacha daily");
                refresh();
            });
        }
    }

    private void tabs() {
        List<Banner> active = plugin().getBanners().active();
        if (active.size() < 2) return;
        for (int i = 0; i < Math.min(9, active.size()); i++) {
            Banner b = active.get(i);
            List<GachaReward> f = b.contents(plugin().getRewardCatalog()).featured5();
            ItemStack base = f.isEmpty() ? new ItemStack(Material.NETHER_STAR) : f.get(0).displayItem();
            List<String> lore = new ArrayList<>();
            lore.add(Lang.get(b.getType() == Banner.Type.LIMITED ? "menu.limited" : "menu.standard"));
            if (b.getEnds() != null) lore.add(Lang.get("menu.ends-in", "%time%", GachaCommand.left(b.getEnds())));
            lore.add(Lang.get(b == banner ? "menu.showing" : "menu.click-to-view"));
            ItemStack tab = Items.copy(base).amount(1).name(b.getDisplayName()).lore(lore).glow(b == banner).hideAll().build();
            button(i, tab, b == banner ? null : e -> openLater(new BannerMenu(player, b, null)));
        }
    }

    private ItemStack wishItem(int count, Material material) {
        Profile p = profile();
        long price = (long) banner.getCost() * count;
        boolean enough = p.getGems() >= price;
        List<String> lore = new ArrayList<>();
        String gems = Text.strip(plugin().getPullService().gemName());
        lore.add(Lang.get("menu.cost", "%price%", Ui.number(price), "%gems%", gems));
        lore.add(Lang.get("menu.you-have", "%amount%", (enough ? "&d" : "&c") + Ui.number(p.getGems())));
        if (count == 10) lore.add(Lang.get("menu.at-least-4"));
        lore.add("");
        lore.add(enough ? Lang.get("menu.click-to-wish") : Lang.get("menu.not-enough", "%gems%", gems));
        return Items.of(material).name(Lang.get(count == 1 ? "menu.wish-one" : "menu.wish-ten")).lore(lore).amount(count).glow(enough).build();
    }

    private void wish(int count) {
        if (!WorldAnimation.reserve(crate)) {
            errorSound();
            com.kazumiii.gachacrate.util.Lang.send(player, "crate.in-use");
            return;
        }
        try {
            List<PullResult> results = plugin().getPullService().pull(player, banner, count);
            PullAnimation.play(player, banner, results, crate);
        } catch (GachaException e) {
            WorldAnimation.release(crate);
            errorSound();
            Text.send(player, e.getMessage());
        }
    }
}
