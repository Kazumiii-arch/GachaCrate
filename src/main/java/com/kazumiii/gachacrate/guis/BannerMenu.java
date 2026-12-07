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
            Text.send(player, "&7No banners are running right now.");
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
            item(13, Items.copy(f.displayItem()).addLore(List.of("", "&6✦ Rate up &7(" + Text.number(banner.getRules().featured5) + "%)"))
                    .glow(true).build());
            item(12, Items.filler(Material.YELLOW_STAINED_GLASS_PANE));
            item(14, Items.filler(Material.YELLOW_STAINED_GLASS_PANE));
        } else {
            item(13, Items.of(Material.NETHER_STAR).name(banner.getDisplayName())
                    .lore(new ArrayList<>(banner.getDescription())).glow(true).build());
        }
        int[] fourSlots = {21, 22, 23};
        for (int i = 0; i < Math.min(3, c.featured4().size()); i++) {
            item(fourSlots[i], Items.copy(c.featured4().get(i).displayItem()).addLore(List.of("", "&d✦ Rate up")).build());
        }

        PityState st = profile().pity(banner.getPityGroup());
        List<String> pity = new ArrayList<>();
        pity.add("&7Pulls since your last 5★: &f" + st.pity5);
        pity.add("&65★ &7guaranteed within &f" + (banner.getRules().hardPity5 - st.pity5) + " &7pulls");
        pity.add("&d4★ &7guaranteed within &f" + (banner.getRules().hardPity4 - st.pity4) + " &7pulls");
        pity.add(st.guaranteed5 ? "&6✦ Your next 5★ is the rate-up reward!" : "&7Next 5★: 50/50 for the rate-up");
        if (banner.getEnds() != null) pity.add("&7Ends in &f" + GachaCommand.left(banner.getEnds()));
        item(31, Items.of(Material.CLOCK).name("&eYour pity").lore(pity).build());

        button(38, wishItem(1, Material.AMETHYST_SHARD), e -> wish(1));
        button(42, wishItem(10, Material.AMETHYST_CLUSTER), e -> wish(10));
        boolean shop = plugin().getGemShop().available();
        button(40, Items.of(Material.AMETHYST_BLOCK).name("&d" + Ui.number(profile().getGems()) + " "
                + Text.strip(plugin().getPullService().gemName())).lore(shop ? List.of("&7Your balance", "", "&eClick to buy more")
                : List.of("&7Your balance")).build(), shop ? e -> openLater(new GemShopMenu(player, new BannerMenu(player, banner, crate))) : null);

        button(47, Items.of(Material.BOOK).name("&eRewards & odds")
                .lore("&7Every reward, the real odds", "&7and how pity works.").build(),
                e -> openLater(new RatesMenu(player, banner, crate)));
        button(51, Items.of(Material.WRITABLE_BOOK).name("&eWish history").lore("&7Your last pulls.").build(),
                e -> openLater(new HistoryMenu(player, banner, crate, 0)));
        int daily = plugin().getConfig().getInt("gems.daily", 0);
        if (daily > 0) {
            boolean claimed = java.time.LocalDate.now().toString().equals(profile().getLastDailyClaim());
            button(45, Items.of(claimed ? Material.MINECART : Material.CHEST_MINECART)
                    .name(claimed ? "&7Daily gems claimed" : "&aClaim " + daily + " free " + Text.strip(plugin().getPullService().gemName()))
                    .lore(claimed ? "&7Come back tomorrow." : "&7Once a day.").glow(!claimed).build(), e -> {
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
            lore.add(b.getType() == Banner.Type.LIMITED ? "&c&lLIMITED" : "&b&lSTANDARD");
            if (b.getEnds() != null) lore.add("&7Ends in &f" + GachaCommand.left(b.getEnds()));
            lore.add(b == banner ? "&aShowing now" : "&eClick to view");
            ItemStack tab = Items.copy(base).amount(1).name(b.getDisplayName()).lore(lore).glow(b == banner).hideAll().build();
            button(i, tab, b == banner ? null : e -> openLater(new BannerMenu(player, b, null)));
        }
    }

    private ItemStack wishItem(int count, Material material) {
        Profile p = profile();
        long price = (long) banner.getCost() * count;
        boolean enough = p.getGems() >= price;
        List<String> lore = new ArrayList<>();
        lore.add("&7Cost: &d" + Ui.number(price) + " " + Text.strip(plugin().getPullService().gemName()));
        lore.add("&7You have: " + (enough ? "&d" : "&c") + Ui.number(p.getGems()));
        if (count == 10) lore.add("&7At least one &d4★ &7or better");
        lore.add("");
        lore.add(enough ? "&eClick to wish" : "&cNot enough " + Text.strip(plugin().getPullService().gemName()));
        return Items.of(material).name("&6&lWish ×" + count).lore(lore).amount(count).glow(enough).build();
    }

    private void wish(int count) {
        if (!WorldAnimation.reserve(crate)) {
            errorSound();
            Text.send(player, "&7Someone is wishing on this crate. One moment!");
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
