package com.kazumiii.gachacrate.guis.editor;

import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.guis.Menu;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Choose which rewards are in a banner's pool, or on rate-up. Click to add or remove. */
public class RewardPickerMenu extends Menu {

    public enum Mode { POOL, FEATURED_5, FEATURED_4 }

    private final Banner b;
    private final Mode mode;
    private int page;

    public RewardPickerMenu(Player player, Banner banner, Mode mode, int page) {
        super(player);
        this.b = banner;
        this.mode = mode;
        this.page = page;
    }

    private List<String> target() {
        return switch (mode) {
            case FEATURED_5 -> b.getFeatured5();
            case FEATURED_4 -> b.getFeatured4();
            default -> b.getPool();
        };
    }

    @Override
    protected String getTitle() {
        return Text.color("&8" + switch (mode) {
            case FEATURED_5 -> "Rate-up 5★";
            case FEATURED_4 -> "Rate-up 4★";
            default -> "Reward pool";
        } + " · " + Text.strip(b.getDisplayName()));
    }

    @Override
    protected int getSize() {
        return 54;
    }

    private List<GachaReward> choices() {
        List<GachaReward> list = new ArrayList<>();
        for (GachaReward r : plugin().getRewardCatalog().all()) {
            if (mode == Mode.FEATURED_5 && r.getStars() != 5) continue;
            if (mode == Mode.FEATURED_4 && r.getStars() != 4) continue;
            list.add(r);
        }
        list.sort(Comparator.comparingInt(GachaReward::getStars).reversed().thenComparing(GachaReward::getId));
        return list;
    }

    @Override
    protected void draw() {
        List<GachaReward> all = choices();
        int per = 45, pages = Math.max(1, (all.size() + per - 1) / per);
        page = Math.min(page, pages - 1);
        List<String> in = target();
        for (int i = 0; i < per && page * per + i < all.size(); i++) {
            GachaReward r = all.get(page * per + i);
            boolean has = in.contains(r.getId());
            List<String> lore = new ArrayList<>();
            lore.add(AdminMenu.stars(r.getStars()) + " &8(" + r.getId() + ")");
            lore.add(has ? "&a✔ Included" : "&7Not included");
            if (mode == Mode.POOL && (b.getFeatured5().contains(r.getId()) || b.getFeatured4().contains(r.getId()))) lore.add("&6On rate-up");
            lore.add("");
            lore.add("&eClick to " + (has ? "remove" : "add"));
            button(i, Items.copy(r.displayItem()).amount(1).name(r.getDisplayName()).lore(lore).glow(has).hideAll().build(), e -> {
                if (!in.remove(r.getId())) in.add(r.getId());
                plugin().getBanners().save();
        plugin().getHolograms().refresh(b.getId());
                refresh();
            });
        }
        for (int s = 45; s < 54; s++) item(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        button(45, Items.of(Material.ARROW).name("&eBack").build(), e -> openLater(new BannerEditorMenu(player, b)));
        if (page > 0) button(48, Items.of(Material.ARROW).name("&ePrevious page").build(), e -> {
            page--;
            refresh();
        });
        if (page < pages - 1) button(50, Items.of(Material.ARROW).name("&eNext page").build(), e -> {
            page++;
            refresh();
        });
        button(52, Items.of(Material.LIME_DYE).name("&aAdd all shown").build(), e -> {
            for (GachaReward r : all) if (!in.contains(r.getId())) in.add(r.getId());
            plugin().getBanners().save();
        plugin().getHolograms().refresh(b.getId());
            refresh();
        });
        button(53, Items.of(Material.RED_DYE).name("&cRemove all").build(), e -> {
            in.clear();
            plugin().getBanners().save();
        plugin().getHolograms().refresh(b.getId());
            refresh();
        });
        button(49, Items.of(Material.CHEST).name("&eEdit rewards").lore("&7Add new rewards (item in hand),", "&7change stars and names.").build(),
                e -> openLater(new RewardListMenu(player, 0)));
        if (all.isEmpty()) item(22, Items.of(Material.PAPER).name("&7No " + (mode == Mode.FEATURED_5 ? "5★ " : mode == Mode.FEATURED_4 ? "4★ " : "")
                + "rewards yet").lore("&7Click &eEdit rewards &7to add some.").build());
    }
}
