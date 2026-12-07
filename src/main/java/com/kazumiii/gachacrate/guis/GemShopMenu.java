package com.kazumiii.gachacrate.guis;

import com.kazumiii.gachacrate.shop.GemShop;
import com.kazumiii.gachacrate.util.Items;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** Buy gem packs with server money. */
public class GemShopMenu extends Menu {

    private final Menu back;

    public GemShopMenu(Player player, Menu back) {
        super(player);
        this.back = back;
    }

    @Override
    protected String getTitle() {
        return com.kazumiii.gachacrate.util.Lang.get("menu.shop-title");
    }

    @Override
    protected int getSize() {
        return 36;
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
        GemShop shop = plugin().getGemShop();
        List<GemShop.Pack> packs = shop.packs();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        for (int i = 0; i < Math.min(slots.length, packs.size()); i++) {
            GemShop.Pack p = packs.get(i);
            button(slots[i], Items.of(p.icon()).name(p.name())
                    .lore("&d+" + Ui.number(p.gems()) + " " + Text.strip(plugin().getPullService().gemName()),
                            com.kazumiii.gachacrate.util.Lang.get("menu.shop-pack-lore", "%price%", shop.format(p.price())), "",
                            com.kazumiii.gachacrate.util.Lang.get("menu.shop-click")).glow(i == packs.size() - 1).build(), e -> {
                String error = shop.buy(player, p);
                if (error != null) {
                    errorSound();
                    Text.send(player, error);
                    return;
                }
                successSound();
                com.kazumiii.gachacrate.util.Lang.send(player, "shop.bought", "%amount%", Ui.number(p.gems()), "%gems%", plugin().getPullService().gemName());
                refresh();
            });
        }
        item(4, Items.of(Material.AMETHYST_BLOCK).name("&d" + Ui.number(plugin().getProfiles().get(player).getGems()) + " "
                + Text.strip(plugin().getPullService().gemName())).lore("&7Money: &a" + shop.format(shop.balance(player))).build());
        if (back != null) button(31, Items.of(Material.ARROW).name(com.kazumiii.gachacrate.util.Lang.get("menu.back")).build(), e -> openLater(back));
        else button(31, Items.of(Material.BARRIER).name(com.kazumiii.gachacrate.util.Lang.get("menu.close")).build(), e -> player.closeInventory());
    }
}
