package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.commands.GachaCommand;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaException;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.pack.Canvas;
import com.kazumiii.gachacrate.pack.Glyph;
import com.kazumiii.gachacrate.pack.Glyphs;
import com.kazumiii.gachacrate.profile.Profile;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.kazumiii.gachacrate.pack.Layout.*;

/** The main screen: the banner's art, its featured reward and the Wish x1 / x10 buttons. */
public class BannerMenu extends Menu {

    private final Banner banner;

    public BannerMenu(Player player, Banner banner) {
        super(player);
        this.banner = banner;
    }

    /** Opens the first running banner, or tells the player there is none. */
    public static void openDefault(Player player) {
        List<Banner> active = com.kazumiii.gachacrate.GachaCrate.getInstance().getBanners().active();
        if (active.isEmpty()) {
            Text.send(player, "&7No banners are running right now.");
            return;
        }
        new BannerMenu(player, active.get(0)).open();
    }

    private boolean fancy() {
        return plugin().getPack().has(player);
    }

    private Profile profile() {
        return plugin().getProfiles().get(player);
    }

    private GachaReward featured() {
        List<GachaReward> f = banner.contents(plugin().getRewardCatalog()).featured5();
        return f.isEmpty() ? null : f.get(0);
    }

    @Override
    protected String getTitle() {
        if (!fancy()) return Text.color(banner.getDisplayName() + " &8· &d" + Ui.number(profile().getGems()) + " ◆");
        Glyphs g = plugin().getPack().glyphs();
        Canvas c = new Canvas(g);
        c.draw(g.picture("art:banner:" + banner.getId()), BG_X).draw(g.picture("chrome_banner"), BG_X);
        GachaReward f = featured();
        Glyph icon = null;
        if (f != null) {
            c.draw(g.get("card:gold@banner"), SHOW_CARD_X);
            Glyph art = g.get("cardart:" + f.getId() + "@banner");
            if (art != null) c.draw(art, SHOW_ART_X);
            else icon = g.get("icon:" + f.displayItem().getType().name() + "@banner");
            Glyph stars = g.get("stars:5:gold@banner");
            if (stars != null) c.draw(stars, SHOW_CENTER_X - (stars.advance() - 1) / 2);
        }
        cost(c, g, banner.getCost(), LEFT_CENTER);
        cost(c, g, banner.getCost() * 10L, RIGHT_CENTER);
        c.text(banner.getDisplayName(), -96);
        String gems = Text.color("&d" + Ui.number(profile().getGems()));
        Glyph gem = g.get("gem@title");
        int w = com.kazumiii.gachacrate.pack.TextWidth.of(gems) + (gem == null ? 0 : gem.advance() + 2);
        if (gem != null) c.draw(gem, 272 - w);
        c.text(gems, 272 - com.kazumiii.gachacrate.pack.TextWidth.of(gems));
        if (icon != null) c.draw(icon, SHOW_ICON_X);   // must be last: its width is unknown
        return c.build();
    }

    static void cost(Canvas c, Glyphs g, long amount, int centerX) {
        Glyph gem = g.get("gem@cost");
        String n = Ui.number(amount);
        int w = c.width("cost", n) + (gem == null ? 0 : gem.advance() + 1);
        int x = centerX - w / 2;
        if (gem != null) {
            c.draw(gem, x);
            x += gem.advance() + 1;
        }
        c.digits("cost", n, x);
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        boolean fancy = fancy();
        if (!fancy) fill(Material.BLACK_STAINED_GLASS_PANE);
        tabs(fancy);

        ItemStack one = wishItem(1, fancy ? null : Material.AMETHYST_SHARD);
        ItemStack ten = wishItem(10, fancy ? null : Material.AMETHYST_CLUSTER);
        if (fancy) {
            for (int s : LEFT_BUTTON) button(s, one, e -> wish(1));
            for (int s : RIGHT_BUTTON) button(s, ten, e -> wish(10));
        } else {
            button(39, one, e -> wish(1));
            button(41, ten, e -> wish(10));
            GachaReward f = featured();
            if (f != null) item(13, f.displayItem());
            List<GachaReward> f4 = banner.contents(plugin().getRewardCatalog()).featured4();
            int[] slots = {21, 22, 23};
            for (int i = 0; i < Math.min(3, f4.size()); i++) item(slots[i], f4.get(i).displayItem());
            item(49, Items.of(Material.AMETHYST_SHARD).name("&d" + Ui.number(profile().getGems()) + " "
                    + Text.strip(plugin().getPullService().gemName())).build());
        }
        button(45, Items.of(Material.BOOK).name("&eDetails & rates")
                .lore("&7Every reward, the odds and how", "&7pity works on this banner.").build(),
                e -> openLater(new RatesMenu(player, banner)));
        button(53, Items.of(Material.CLOCK).name("&eWish history").lore("&7Your last pulls.").build(),
                e -> openLater(new HistoryMenu(player, banner, 0)));
        int daily = plugin().getConfig().getInt("gems.daily", 0);
        if (daily > 0) {
            boolean claimed = java.time.LocalDate.now().toString().equals(profile().getLastDailyClaim());
            button(36, Items.of(claimed ? Material.MINECART : Material.CHEST_MINECART)
                    .name(claimed ? "&7Daily gems claimed" : "&aClaim " + daily + " free " + Text.strip(plugin().getPullService().gemName()))
                    .lore(claimed ? "&7Come back tomorrow." : "&7Once a day.").glow(!claimed).build(), e -> {
                player.performCommand("gacha daily");
                refreshAll();
            });
        }
    }

    private void tabs(boolean fancy) {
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
            button(i, tab, b == banner ? null : e -> openLater(new BannerMenu(player, b)));
        }
    }

    private ItemStack wishItem(int count, Material plainMaterial) {
        Profile p = profile();
        PityState st = p.pity(banner.getPityGroup());
        long price = (long) banner.getCost() * count;
        boolean enough = p.getGems() >= price;
        List<String> lore = new ArrayList<>();
        lore.add("&7Cost: &d" + Ui.number(price) + " " + Text.strip(plugin().getPullService().gemName()));
        lore.add("&7You have: " + (enough ? "&d" : "&c") + Ui.number(p.getGems()));
        lore.add("");
        lore.add("&75★ guaranteed within &f" + (banner.getRules().hardPity5 - st.pity5) + " &7pulls");
        if (count == 10) lore.add("&7At least one &d4★ &7or better");
        if (st.guaranteed5) lore.add("&6Your next 5★ is the rate-up reward!");
        if (banner.getEnds() != null) lore.add("&7Banner ends in &f" + GachaCommand.left(banner.getEnds()));
        lore.add("");
        lore.add(enough ? "&eClick to wish" : "&cNot enough " + Text.strip(plugin().getPullService().gemName()));
        String name = "&6&lWish ×" + count;
        if (plainMaterial == null) return Ui.invisible(name, lore);
        return Items.of(plainMaterial).name(name).lore(lore).amount(count).glow(enough).build();
    }

    private void wish(int count) {
        try {
            List<PullResult> results = plugin().getPullService().pull(player, banner, count);
            PullAnimation.play(player, banner, results);
        } catch (GachaException e) {
            errorSound();
            Text.send(player, e.getMessage());
        }
    }

    /** Redraws items and the title (gem count changes). */
    private void refreshAll() {
        refresh();
        retitle(getTitle());
    }
}
