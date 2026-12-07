package com.kazumiii.gachacrate.guis.editor;

import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.engine.Odds;
import com.kazumiii.gachacrate.gacha.engine.Rules;
import com.kazumiii.gachacrate.guis.Menu;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Rates and pity. Left-click raises, right-click lowers, shift changes 10x faster. */
public class OddsEditorMenu extends Menu {

    private final Banner b;

    public OddsEditorMenu(Player player, Banner banner) {
        super(player);
        this.b = banner;
    }

    @Override
    protected String getTitle() {
        return Text.color("&8Odds · " + Text.strip(b.getDisplayName()));
    }

    @Override
    protected int getSize() {
        return 45;
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        Rules r = b.getRules();
        item(4, Items.of(Material.BOOK).name("&eWhat players really get")
                .lore("&75★ per pull with pity: &f" + Text.number(Odds.consolidated5(r)) + "%",
                        "&7Average pulls per 5★: &f" + Math.round(Odds.averagePulls5(r)),
                        "&7Rate-up share of 5★s: &f" + Text.number(Odds.featuredShare5(r)) + "%",
                        "", "&7Test it: &f/gacha admin simulate " + b.getId()).build());

        dec(19, Material.GOLD_INGOT, "5★ base rate", "%", () -> r.rate5, v -> r.rate5 = v, 0.1, "Chance per pull before pity kicks in.");
        dec(20, Material.AMETHYST_SHARD, "4★ base rate", "%", () -> r.rate4, v -> r.rate4 = v, 0.5, "Chance per pull for a 4-star.");
        num(21, Material.CLOCK, "Soft pity starts", () -> r.softPity5, v -> r.softPity5 = v, "From this pull on, the 5★ chance", "rises every pull.");
        num(22, Material.BEACON, "Hard pity (5★)", () -> r.hardPity5, v -> r.hardPity5 = v, "A 5★ is guaranteed by this pull.");
        dec(23, Material.EXPERIENCE_BOTTLE, "Soft pity step", "%", () -> r.softStep5, v -> r.softStep5 = v, 0.5, "How much the 5★ chance rises", "each pull after soft pity.");
        num(24, Material.AMETHYST_CLUSTER, "4★ guaranteed every", () -> r.hardPity4, v -> { r.hardPity4 = v; r.softPity4 = Math.max(1, v - 1); }, "A 4★ or better at least this often.");
        dec(25, Material.NETHER_STAR, "Rate-up chance (5★)", "%", () -> r.featured5, v -> r.featured5 = v, 5, "Chance a 5★ is the rate-up one.", "50 = the classic 50/50.");
        dec(30, Material.PURPLE_DYE, "Rate-up chance (4★)", "%", () -> r.featured4, v -> r.featured4 = v, 5, "Chance a 4★ is a rate-up one.");
        button(32, Items.of(r.guarantee ? Material.LIME_DYE : Material.GRAY_DYE).name("&eGuarantee after losing: " + (r.guarantee ? "&aon" : "&coff"))
                .lore("&7On: after losing the 50/50, the next", "&75★ is always the rate-up reward.", "", "&eClick to switch").build(), e -> {
            r.guarantee = !r.guarantee;
            changed();
        });
        button(40, Items.of(Material.WATER_BUCKET).name("&eReset to defaults").lore("&70.6% 5★ · 5.1% 4★ · pity 74/90 · 50/50").build(), e -> {
            b.setRules(new Rules());
            changed();
        });
        button(36, Items.of(Material.ARROW).name("&eBack").build(), e -> openLater(new BannerEditorMenu(player, b)));
    }

    private void changed() {
        b.setRules(b.getRules().clamp());
        plugin().getBanners().save();
        plugin().getHolograms().refresh(b.getId());
        successSound();
        refresh();
    }

    private void num(int slot, Material m, String name, Supplier<Integer> get, Consumer<Integer> set, String... help) {
        java.util.List<String> lore = new java.util.ArrayList<>();
        for (String h : help) lore.add("&7" + h);
        lore.add("");
        lore.add("&eLeft &7+1 · &eRight &7-1 · &eShift &7±10");
        button(slot, Items.of(m).name("&e" + name + ": &f" + get.get()).lore(lore).build(), e -> {
            set.accept(get.get() + step(e, 1));
            changed();
        });
    }

    private void dec(int slot, Material m, String name, String unit, Supplier<Double> get, Consumer<Double> set, double step, String... help) {
        java.util.List<String> lore = new java.util.ArrayList<>();
        for (String h : help) lore.add("&7" + h);
        lore.add("");
        lore.add("&eLeft &7+" + Text.number(step) + " · &eRight &7-" + Text.number(step) + " · &eShift &7×10");
        button(slot, Items.of(m).name("&e" + name + ": &f" + Text.number(get.get()) + unit).lore(lore).build(), e -> {
            double v = get.get() + step * step(e, 1);
            set.accept(Math.round(v * 100) / 100.0);
            changed();
        });
    }

    private static int step(InventoryClickEvent e, int base) {
        int s = e.isShiftClick() ? base * 10 : base;
        return e.isRightClick() ? -s : s;
    }
}
