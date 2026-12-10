package com.kazumiii.gachacrate.guis.editor;

import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.guis.Menu;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Every reward. Click one to edit it; add new ones from the item in your hand. */
public class RewardListMenu extends Menu {

    private int page;

    public RewardListMenu(Player player, int page) {
        super(player);
        this.page = page;
    }

    @Override
    protected String getTitle() {
        return Text.color("&8Rewards");
    }

    @Override
    protected int getSize() {
        return 54;
    }

    @Override
    protected void draw() {
        List<GachaReward> all = new ArrayList<>(plugin().getRewardCatalog().all());
        all.sort(Comparator.comparingInt(GachaReward::getStars).reversed().thenComparing(GachaReward::getId));
        int per = 45, pages = Math.max(1, (all.size() + per - 1) / per);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < per && page * per + i < all.size(); i++) {
            GachaReward r = all.get(page * per + i);
            List<String> lore = new ArrayList<>();
            lore.add(AdminMenu.stars(r.getStars()) + " &8(" + r.getId() + ")");
            lore.add("&7Kind: &f" + r.getKind().name().toLowerCase(Locale.ROOT));
            if (!r.isValid()) lore.add("&cNot set up yet (no item or commands)");
            lore.add("");
            lore.add("&eClick to edit");
            button(i, Items.copy(r.displayItem()).name(r.getDisplayName()).lore(lore).hideAll().build(),
                    e -> openLater(new RewardEditorMenu(player, r)));
        }
        for (int s = 45; s < 54; s++) item(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        button(45, Items.of(Material.ARROW).name("&eBack").build(), e -> openLater(new AdminMenu(player)));
        if (page > 0) button(47, Items.of(Material.ARROW).name("&ePrevious page").build(), e -> {
            page--;
            refresh();
        });
        if (page < pages - 1) button(51, Items.of(Material.ARROW).name("&eNext page").build(), e -> {
            page++;
            refresh();
        });
        button(49, Items.of(Material.LIME_DYE).name("&aAdd the item in your hand")
                .lore("&7Hold the item (any amount, enchants,", "&7names and lore are kept), then click.").build(), e -> {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType().isAir()) {
                errorSound();
                Text.send(player, "&cHold the item you want to add first.");
                return;
            }
            GachaReward r = new GachaReward(plugin().getRewardCatalog().freeId(hand.getType().name().toLowerCase(Locale.ROOT)), 3, GachaReward.Kind.ITEM);
            r.setItem(hand.clone());
            plugin().getRewardCatalog().add(r);
            plugin().getRewardCatalog().save();
            successSound();
            openLater(new RewardEditorMenu(player, r));
        });
        button(50, Items.of(Material.COMMAND_BLOCK).name("&aNew command reward")
                .lore("&7Runs console commands (ranks, money,", "&7other plugins' items). Hold an item", "&7to use it as the icon.").build(), e -> {
            GachaReward r = new GachaReward(plugin().getRewardCatalog().freeId("command"), 3, GachaReward.Kind.COMMAND);
            ItemStack hand = player.getInventory().getItemInMainHand();
            r.setIcon(hand.getType().isAir() ? new ItemStack(Material.PAPER) : hand.clone());
            r.setName("&eNew command reward");
            plugin().getRewardCatalog().add(r);
            plugin().getRewardCatalog().save();
            openLater(new RewardEditorMenu(player, r));
        });
        if (all.isEmpty()) item(22, Items.of(Material.PAPER).name("&7No rewards yet").lore("&7Hold an item and click &aAdd&7.").build());
    }
}
