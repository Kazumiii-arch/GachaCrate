package com.kazumiii.gachacrate.guis.editor;

import com.kazumiii.gachacrate.conversation.ChatPrompt;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.guis.ConfirmMenu;
import com.kazumiii.gachacrate.guis.Menu;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** One reward: stars, name, item or commands, icon, description. */
public class RewardEditorMenu extends Menu {

    private final GachaReward r;

    public RewardEditorMenu(Player player, GachaReward reward) {
        super(player);
        this.r = reward;
    }

    @Override
    protected String getTitle() {
        return Text.color("&8Reward: " + r.getId());
    }

    @Override
    protected int getSize() {
        return 45;
    }

    private void save() {
        plugin().getRewardCatalog().save();
        successSound();
    }

    private void reopen() {
        new RewardEditorMenu(player, r).open();
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        item(4, r.displayItem());

        button(19, Items.of(r.getStars() == 5 ? Material.NETHER_STAR : r.getStars() == 4 ? Material.AMETHYST_CLUSTER : Material.PRISMARINE_CRYSTALS)
                .name("&eStars: " + AdminMenu.stars(r.getStars())).lore("&7Rarity decides the odds:", "&75★ rare · 4★ uncommon · 3★ common", "", "&eClick to change").build(), e -> {
            r.setStars(r.getStars() == 5 ? 3 : r.getStars() + 1);
            save();
            refresh();
        });
        button(20, Items.of(Material.NAME_TAG).name("&eName").lore("&f" + r.getDisplayName(),
                "", "&eLeft-click &7type a name (& colors)", "&eRight-click &7use the item's own name").build(), e -> {
            if (e.isRightClick()) {
                r.setName(null);
                save();
                refresh();
                return;
            }
            ChatPrompt.ask(player, "&eType the reward's name (colors with &):", in -> {
                r.setName(in);
                save();
                return null;
            }, this::reopen);
        });
        if (r.getKind() == GachaReward.Kind.ITEM) {
            button(21, Items.of(Material.HOPPER).name("&eSet item from your hand")
                    .lore("&7Replaces the item given with the one", "&7you're holding (amount, enchants kept).").build(), e -> {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    errorSound();
                    Text.send(player, "&cHold the item first.");
                    return;
                }
                r.setItem(hand.clone());
                save();
                refresh();
            });
        } else {
            List<String> cmds = new ArrayList<>();
            for (String c : r.getCommands()) cmds.add("&f/" + c);
            if (cmds.isEmpty()) cmds.add("&8(none)");
            cmds.add("");
            cmds.add("&7%player% = the player's name");
            cmds.add("&eLeft-click &7add a command");
            cmds.add("&eRight-click &7clear all");
            button(21, Items.of(Material.COMMAND_BLOCK).name("&eCommands").lore(cmds).build(), e -> {
                if (e.isRightClick()) {
                    r.getCommands().clear();
                    save();
                    refresh();
                    return;
                }
                ChatPrompt.ask(player, "&eType a command (without /), e.g. &feco give %player% 1000&e:", in -> {
                    r.getCommands().add(in.startsWith("/") ? in.substring(1) : in);
                    save();
                    return null;
                }, this::reopen);
            });
            button(22, Items.of(Material.ITEM_FRAME).name("&eSet icon from your hand").lore("&7What players see in menus.").build(), e -> {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    errorSound();
                    Text.send(player, "&cHold the item first.");
                    return;
                }
                r.setIcon(hand.clone());
                save();
                refresh();
            });
        }
        button(23, Items.of(r.getKind() == GachaReward.Kind.ITEM ? Material.CHEST : Material.REPEATING_COMMAND_BLOCK)
                .name("&eKind: &f" + (r.getKind() == GachaReward.Kind.ITEM ? "item" : "commands"))
                .lore("&7item = gives the item", "&7commands = runs console commands", "", "&eClick to switch").build(), e -> {
            if (r.getKind() == GachaReward.Kind.ITEM) {
                r.setKind(GachaReward.Kind.COMMAND);
                if (r.getIcon() == null) r.setIcon(r.getItem() != null ? r.getItem() : new ItemStack(Material.PAPER));
            } else {
                r.setKind(GachaReward.Kind.ITEM);
            }
            save();
            refresh();
        });
        List<String> desc = new ArrayList<>();
        for (String d : r.getDescription()) desc.add("&7" + d);
        if (desc.isEmpty()) desc.add("&8(none)");
        desc.add("");
        desc.add("&eLeft-click &7add a line");
        desc.add("&eRight-click &7clear");
        button(24, Items.of(Material.PAPER).name("&eDescription").lore(desc).build(), e -> {
            if (e.isRightClick()) {
                r.getDescription().clear();
                save();
                refresh();
                return;
            }
            ChatPrompt.ask(player, "&eType a description line:", in -> {
                r.getDescription().add(in);
                save();
                return null;
            }, this::reopen);
        });
        button(25, Items.of(Material.CHEST_MINECART).name("&eTest: give it to me").lore("&7Gives you this reward now.").build(), e -> {
            r.give(player);
            successSound();
        });
        button(36, Items.of(Material.ARROW).name("&eBack").build(), e -> openLater(new RewardListMenu(player, 0)));
        button(44, Items.of(Material.TNT).name("&cDelete reward").lore("&7Also removes it from every banner.").build(),
                e -> openLater(new ConfirmMenu(player, "&cDelete " + r.getId() + "?", () -> {
                    plugin().getRewardCatalog().remove(r.getId());
                    plugin().getRewardCatalog().save();
                    plugin().getBanners().forgetReward(r.getId());
                    plugin().getBanners().save();
                    Text.send(player, "&eDeleted reward " + r.getId() + ".");
                    new RewardListMenu(player, 0).open();
                }, this::reopen)));
    }
}
