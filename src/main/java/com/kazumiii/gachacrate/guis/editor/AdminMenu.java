package com.kazumiii.gachacrate.guis.editor;

import com.kazumiii.gachacrate.anim.AnimationType;
import com.kazumiii.gachacrate.conversation.ChatPrompt;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.guis.Menu;
import com.kazumiii.gachacrate.guis.PullAnimation;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /gacha admin: every banner, plus buttons for rewards, new banners and reloading. */
public class AdminMenu extends Menu {

    public AdminMenu(Player player) {
        super(player);
    }

    @Override
    protected String getTitle() {
        return Text.color("&8GachaCrate editor");
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        int slot = 0;
        for (Banner b : plugin().getBanners().all()) {
            if (slot >= 36) break;
            Banner.Contents c = b.contents(plugin().getRewardCatalog());
            ItemStack base = c.featured5().isEmpty() ? new ItemStack(Material.NETHER_STAR) : c.featured5().get(0).displayItem();
            List<String> lore = new ArrayList<>();
            lore.add(b.getType() == Banner.Type.LIMITED ? "&c&lLIMITED" : "&b&lSTANDARD");
            lore.add("&7Status: " + (b.isActive(LocalDateTime.now()) ? "&arunning" : b.isEnabled() ? "&escheduled / ended" : "&cdisabled"));
            lore.add("&7Rewards: &f" + c.size() + " &8(" + c.featured5().size() + " rate-up 5★)");
            lore.add("&7Cost: &d" + b.getCost() + " &7· Animation: &f" + PullAnimation.typeOf(b).display());
            lore.add("&7Crates placed: &f" + plugin().getCrates().all().stream().filter(p -> p.banner().equals(b.getId())).count());
            lore.add("");
            lore.add("&eClick to edit");
            button(slot++, Items.copy(base).amount(1).name(b.getDisplayName() + " &8(" + b.getId() + ")").lore(lore).hideAll().build(),
                    e -> openLater(new BannerEditorMenu(player, b)));
        }
        String[] created = new String[1];
        button(45, Items.of(Material.LIME_DYE).name("&aNew banner").lore("&7Type a short id in chat, e.g. &fsummer").build(),
                e -> ChatPrompt.ask(player, "&eType an id for the new banner (letters, numbers, - and _):", input -> {
                    String id = input.toLowerCase(Locale.ROOT);
                    if (!id.matches("[a-z0-9_-]{1,32}")) return "Use letters, numbers, - and _ (max 32).";
                    if (plugin().getBanners().get(id) != null) return "There is already a banner called " + id + ".";
                    Banner b = new Banner(id);
                    b.setName("&e" + Character.toUpperCase(id.charAt(0)) + id.substring(1));
                    b.setAnimation(AnimationType.ALTAR.id());
                    plugin().getBanners().add(b);
                    plugin().getBanners().save();
                    created[0] = id;
                    Text.send(player, "&aCreated banner &f" + id + "&a. Add rewards to its pool next.");
                    return null;
                }, () -> {
                    Banner b = plugin().getBanners().get(created[0]);
                    if (b != null) new BannerEditorMenu(player, b).open();
                    else new AdminMenu(player).open();
                }));
        button(47, Items.of(Material.CHEST).name("&eRewards").lore("&7Every reward (" + plugin().getRewardCatalog().all().size() + ").",
                "&7Add the item in your hand, set stars,", "&7names and commands.").build(), e -> openLater(new RewardListMenu(player, 0)));
        button(49, Items.of(Material.ENDER_CHEST).name("&ePlaced crates").lore(
                "&7" + plugin().getCrates().all().size() + " placed.",
                "&7Place one: look at a block and use", "&f/gacha admin place <banner>",
                "&7Remove: sneak + break it.").build(), null);
        button(51, Items.of(Material.REPEATER).name("&eReload files").lore("&7config.yml, rewards.yml, banners.yml").build(), e -> {
            plugin().reloadAll();
            successSound();
            Text.send(player, "&aReloaded.");
        });
        button(53, Items.of(Material.BARRIER).name("&cClose").build(), e -> player.closeInventory());
        if (plugin().getBanners().all().isEmpty()) item(22, Items.of(Material.PAPER).name("&7No banners yet").lore("&7Click &aNew banner&7.").build());
    }

    static String stars(int n) {
        return GachaReward.starColor(n) + GachaReward.starText(n);
    }
}
