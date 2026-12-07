package com.kazumiii.gachacrate.guis.editor;

import com.kazumiii.gachacrate.anim.AnimationType;
import com.kazumiii.gachacrate.conversation.ChatPrompt;
import com.kazumiii.gachacrate.crate.HologramManager;
import com.kazumiii.gachacrate.crate.ParticleStyle;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.guis.ConfirmMenu;
import com.kazumiii.gachacrate.guis.Menu;
import com.kazumiii.gachacrate.guis.PullAnimation;
import com.kazumiii.gachacrate.guis.RatesMenu;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Everything about one banner: name, type, price, dates, animation, particles, odds and rewards. */
public class BannerEditorMenu extends Menu {

    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT);
    private static final String[][] COLORS = {
            {"Gold", "#FFC450"}, {"Purple", "#C478FF"}, {"Blue", "#6EAAFF"}, {"Aqua", "#55FFFF"}, {"Green", "#55FF7F"},
            {"Red", "#FF5555"}, {"Pink", "#FF8AD8"}, {"White", "#FFFFFF"}};

    private final Banner b;

    public BannerEditorMenu(Player player, Banner banner) {
        super(player);
        this.b = banner;
    }

    @Override
    protected String getTitle() {
        return Text.color("&8Edit: " + Text.strip(b.getDisplayName()));
    }

    @Override
    protected int getSize() {
        return 54;
    }

    private void save() {
        plugin().getBanners().save();
        plugin().getHolograms().refresh(b.getId());
        successSound();
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        Banner.Contents c = b.contents(plugin().getRewardCatalog());

        button(10, Items.of(Material.NAME_TAG).name("&eName").lore("&f" + b.getDisplayName(), "", "&7Click to type a new name (& colors work).").build(),
                e -> ChatPrompt.ask(player, "&eType the banner's name (colors with &):", in -> {
                    b.setName(in);
                    save();
                    return null;
                }, this::reopen));
        button(11, Items.of(b.getType() == Banner.Type.LIMITED ? Material.CLOCK : Material.COMPASS)
                .name("&eType: " + (b.getType() == Banner.Type.LIMITED ? "&c&lLIMITED" : "&b&lSTANDARD"))
                .lore("&7Limited banners share pity with each", "&7other and can have an end date.", "", "&eClick to switch").build(), e -> {
            b.setType(b.getType() == Banner.Type.LIMITED ? Banner.Type.STANDARD : Banner.Type.LIMITED);
            save();
            refresh();
        });
        button(12, Items.of(Material.AMETHYST_SHARD).name("&ePrice: &d" + b.getCost() + " &7gems a pull")
                .lore("&7A 10-pull costs &d" + b.getCost() * 10, "", "&eClick to type a price").build(),
                e -> ChatPrompt.ask(player, "&eType the price of one pull in gems:", in -> {
                    try {
                        int v = Integer.parseInt(in);
                        if (v < 0) return "Use 0 or more.";
                        b.setCost(v);
                        save();
                        return null;
                    } catch (NumberFormatException ex) {
                        return "That isn't a number.";
                    }
                }, this::reopen));
        button(13, Items.of(b.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE).name(b.isEnabled() ? "&aEnabled" : "&cDisabled")
                .lore("&7Disabled banners can't be pulled on", "&7and their crates show 'Closed'.", "", "&eClick to switch").build(), e -> {
            b.setEnabled(!b.isEnabled());
            save();
            refresh();
        });
        button(14, Items.of(Material.WRITABLE_BOOK).name("&eDates")
                .lore("&7Starts: &f" + (b.getStarts() == null ? "now" : SHOW.format(b.getStarts())),
                        "&7Ends: &f" + (b.getEnds() == null ? "never" : SHOW.format(b.getEnds())),
                        "", "&eLeft-click &7set the start", "&eRight-click &7set the end").build(), e -> {
            boolean end = e.isRightClick();
            ChatPrompt.ask(player, "&eType the " + (end ? "end" : "start") + " as &f2026-12-31 18:00&e (server time), or &fnone&e:", in -> {
                LocalDateTime when = in.equalsIgnoreCase("none") ? null : Banner.time(in);
                if (when == null && !in.equalsIgnoreCase("none")) return "Use the form 2026-12-31 18:00, or none.";
                if (end) b.setEnds(when);
                else b.setStarts(when);
                save();
                return null;
            }, this::reopen);
        });
        AnimationType anim = PullAnimation.typeOf(b);
        List<String> animLore = new ArrayList<>(List.of(anim.description()));
        animLore.add("");
        animLore.add("&eClick &7for the next animation");
        button(15, Items.of(anim.icon()).name("&eAnimation: &f" + anim.display()).lore(animLore).build(), e -> {
            b.setAnimation(AnimationType.of(b.getAnimation(), anim).next().id());
            save();
            refresh();
        });
        ParticleStyle style = ParticleStyle.of(b.getParticles(), ParticleStyle.of(plugin().getConfig().getString("crates.particles.default"), ParticleStyle.HALO));
        button(16, Items.of(style.icon()).name("&eCrate particles: &f" + style.display())
                .lore("&7" + style.description(), "&7Color: &f" + colorName(), "",
                        "&eLeft-click &7next style", "&eRight-click &7next color").build(), e -> {
            if (e.isRightClick()) b.setParticleColor(nextColor());
            else b.setParticles(style.next().id());
            save();
            refresh();
        });

        button(28, Items.of(Material.COMPARATOR).name("&eOdds & pity")
                .lore("&75★ &f" + Text.number(b.getRules().rate5) + "% &7· 4★ &f" + Text.number(b.getRules().rate4) + "%",
                        "&7Hard pity &f" + b.getRules().hardPity5 + " &7· rate-up &f" + Text.number(b.getRules().featured5) + "%",
                        "", "&eClick to change").build(), e -> openLater(new OddsEditorMenu(player, b)));
        button(29, Items.of(Material.NETHER_STAR).name("&6Rate-up 5★ &7(" + c.featured5().size() + ")")
                .lore("&7The 5-stars on rate-up (the 50/50).", "", "&eClick to choose").glow(true).build(),
                e -> openLater(new RewardPickerMenu(player, b, RewardPickerMenu.Mode.FEATURED_5, 0)));
        button(30, Items.of(Material.AMETHYST_CLUSTER).name("&dRate-up 4★ &7(" + c.featured4().size() + ")")
                .lore("&7The 4-stars on rate-up.", "", "&eClick to choose").build(),
                e -> openLater(new RewardPickerMenu(player, b, RewardPickerMenu.Mode.FEATURED_4, 0)));
        button(31, Items.of(Material.CHEST).name("&eReward pool &7(" + b.getPool().size() + ")")
                .lore("&7Every other reward this banner can give:", "&7" + c.other5().size() + " &65★&7, " + c.other4().size()
                        + " &d4★&7, " + c.three().size() + " &b3★", "", "&eClick to choose").build(),
                e -> openLater(new RewardPickerMenu(player, b, RewardPickerMenu.Mode.POOL, 0)));
        button(32, Items.of(Material.LEAD).name("&ePity group: &f" + b.getPityGroup())
                .lore("&7Banners in the same group share pity.", "&7Limited banners default to 'limited'.", "", "&eClick to type a group").build(),
                e -> ChatPrompt.ask(player, "&eType a pity group name (or &fdefault&e):", in -> {
                    b.setPityGroup(in.equalsIgnoreCase("default") ? null : in);
                    save();
                    return null;
                }, this::reopen));
        List<String> desc = new ArrayList<>();
        for (String d : b.getDescription()) desc.add("&7" + d);
        if (desc.isEmpty()) desc.add("&8(none)");
        desc.add("");
        desc.add("&eLeft-click &7add a line");
        desc.add("&eRight-click &7clear");
        button(33, Items.of(Material.PAPER).name("&eDescription").lore(desc).build(), e -> {
            if (e.isRightClick()) {
                b.getDescription().clear();
                save();
                refresh();
                return;
            }
            ChatPrompt.ask(player, "&eType a description line:", in -> {
                b.getDescription().add(in);
                save();
                return null;
            }, this::reopen);
        });
        button(34, Items.of(Material.SPYGLASS).name("&ePreview").lore("&7What players see when they left-click.").build(),
                e -> openLater(new RatesMenu(player, b, null)));
        button(45, Items.of(Material.ARROW).name("&eBack").build(), e -> openLater(new AdminMenu(player)));
        button(49, Items.of(Material.ENDER_CHEST).name("&ePlace a crate")
                .lore("&7Look at a block and run:", "&f/gacha admin place " + b.getId()).build(), null);
        button(53, Items.of(Material.TNT).name("&cDelete banner").lore("&7Placed crates for it stop working.").build(),
                e -> openLater(new ConfirmMenu(player, "&cDelete " + b.getId() + "?", () -> {
                    plugin().getBanners().remove(b.getId());
                    plugin().getBanners().save();
                    Text.send(player, "&eDeleted banner " + b.getId() + ".");
                    new AdminMenu(player).open();
                }, this::reopen)));
    }

    private void reopen() {
        new BannerEditorMenu(player, b).open();
    }

    private String colorName() {
        if (b.getParticleColor() == null) return "automatic";
        for (String[] c : COLORS) if (c[1].equalsIgnoreCase(b.getParticleColor())) return c[0];
        return b.getParticleColor();
    }

    private String nextColor() {
        String cur = b.getParticleColor();
        for (int i = 0; i < COLORS.length; i++) {
            if (COLORS[i][1].equalsIgnoreCase(cur)) return i + 1 < COLORS.length ? COLORS[i + 1][1] : null;
        }
        return COLORS[0][1];
    }

    @SuppressWarnings("unused")
    private Color color() {
        return HologramManager.colorOf(b);
    }
}
