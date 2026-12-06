package com.kazumiii.gachacrate.gacha;

import com.kazumiii.gachacrate.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Starter rewards and two banners, created on first start so the plugin works right away.
 * Server owners replace them with their own in /gacha admin.
 */
public final class DefaultContent {

    private DefaultContent() {
    }

    public static void create(RewardCatalog catalog, BannerManager banners) {
        // ---------------------------------------------------------------- 5-stars
        reward(catalog, "dawnfire_blade", 5, "&6Dawnfire, the Ember Blade", "dawnfire_blade",
                item(Material.NETHERITE_SWORD, 1, "sharpness:5", "fire_aspect:2", "unbreaking:3", "looting:3"),
                "A blade forged in the first light.", "Featured on the Dawnfire banner.");
        reward(catalog, "starfall_bow", 5, "&6Starfall Longbow", "starfall_bow",
                item(Material.BOW, 1, "power:5", "flame:1", "infinity:1", "unbreaking:3"),
                "Each arrow trails a falling star.");
        reward(catalog, "aegis_of_dawn", 5, "&6Aegis of Dawn", "aegis_of_dawn",
                item(Material.NETHERITE_CHESTPLATE, 1, "protection:4", "unbreaking:3", "mending:1"),
                "Armor of the dawn guard.");
        reward(catalog, "skyward_wings", 5, "&6Skyward Wings", "skyward_wings",
                item(Material.ELYTRA, 1, "unbreaking:3", "mending:1"), "Wings that never tire.");
        reward(catalog, "heart_of_the_sea", 5, "&6Heart of the Tides", "heart_of_the_tides",
                item(Material.BEACON, 1), "A beacon that calls the tides.");

        // ---------------------------------------------------------------- 4-stars
        reward(catalog, "ashen_bow", 4, "&dAshen Bow", "ashen_bow", item(Material.BOW, 1, "power:4", "flame:1"),
                "Featured on the Dawnfire banner.");
        reward(catalog, "cinder_charm", 4, "&dCinder Charm", "cinder_charm", item(Material.TOTEM_OF_UNDYING, 1),
                "Featured on the Dawnfire banner.");
        reward(catalog, "ember_pick", 4, "&dEmber Pickaxe", "ember_pick",
                item(Material.DIAMOND_PICKAXE, 1, "efficiency:5", "fortune:3", "unbreaking:3"),
                "Featured on the Dawnfire banner.");
        reward(catalog, "knight_sword", 4, "&dKnight's Oath", "knight_sword",
                item(Material.DIAMOND_SWORD, 1, "sharpness:4", "unbreaking:3"));
        reward(catalog, "golden_feast", 4, "&dGolden Feast", "golden_feast", item(Material.ENCHANTED_GOLDEN_APPLE, 1));
        reward(catalog, "traveler_box", 4, "&dTraveler's Chest", "traveler_box", item(Material.SHULKER_BOX, 1));
        reward(catalog, "diamond_cache", 4, "&dDiamond Cache", "diamond_cache", item(Material.DIAMOND, 16));
        reward(catalog, "netherite_shard", 4, "&dNetherite Ingot", "netherite_ingot", item(Material.NETHERITE_INGOT, 1));

        // ---------------------------------------------------------------- 3-stars
        reward(catalog, "iron_bundle", 3, null, null, item(Material.IRON_INGOT, 16));
        reward(catalog, "gold_bundle", 3, null, null, item(Material.GOLD_INGOT, 12));
        reward(catalog, "pearl_pouch", 3, null, null, item(Material.ENDER_PEARL, 8));
        reward(catalog, "xp_bottles", 3, null, null, item(Material.EXPERIENCE_BOTTLE, 24));
        reward(catalog, "arrows", 3, null, null, item(Material.ARROW, 64));
        reward(catalog, "golden_carrots", 3, null, null, item(Material.GOLDEN_CARROT, 32));
        reward(catalog, "lapis", 3, null, null, item(Material.LAPIS_LAZULI, 32));
        reward(catalog, "redstone", 3, null, null, item(Material.REDSTONE, 48));
        reward(catalog, "emeralds", 3, null, null, item(Material.EMERALD, 8));
        reward(catalog, "obsidian", 3, null, null, item(Material.OBSIDIAN, 16));
        reward(catalog, "books", 3, null, null, item(Material.BOOKSHELF, 8));
        reward(catalog, "logs", 3, null, null, item(Material.OAK_LOG, 64));

        List<String> threes = List.of("iron_bundle", "gold_bundle", "pearl_pouch", "xp_bottles", "arrows",
                "golden_carrots", "lapis", "redstone", "emeralds", "obsidian", "books", "logs");
        List<String> standard4 = List.of("knight_sword", "golden_feast", "traveler_box", "diamond_cache", "netherite_shard");
        List<String> standard5 = List.of("starfall_bow", "aegis_of_dawn", "skyward_wings", "heart_of_the_sea");

        // ---------------------------------------------------------------- banners
        Banner limited = new Banner("dawnfire");
        limited.setName("&6Dawnfire Ascension");
        limited.setType(Banner.Type.LIMITED);
        limited.setCost(160);
        limited.setArt("dawnfire");
        limited.setEnds(LocalDateTime.now().plusDays(21).withHour(0).withMinute(0).withSecond(0).withNano(0));
        limited.getDescription().add("Rate up: &6Dawnfire, the Ember Blade");
        limited.getFeatured5().add("dawnfire_blade");
        limited.getFeatured4().addAll(List.of("ashen_bow", "cinder_charm", "ember_pick"));
        List<String> limitedPool = new ArrayList<>(standard5);
        limitedPool.addAll(standard4);
        limitedPool.addAll(threes);
        limited.getPool().addAll(limitedPool);
        banners.add(limited);

        Banner standard = new Banner("starlight");
        standard.setName("&bStarlight Prayer");
        standard.setType(Banner.Type.STANDARD);
        standard.setCost(160);
        standard.setArt("starlight");
        standard.setOrder(10);
        standard.getDescription().add("The permanent banner. Everything except limited rewards.");
        List<String> standardPool = new ArrayList<>(standard5);
        standardPool.addAll(standard4);
        standardPool.addAll(threes);
        standard.getPool().addAll(standardPool);
        banners.add(standard);
    }

    private static void reward(RewardCatalog catalog, String id, int stars, String name, String card, ItemStack item,
                               String... description) {
        GachaReward r = new GachaReward(id, stars, GachaReward.Kind.ITEM);
        r.setName(name);
        r.setItem(item);
        r.setCard(card);
        r.getDescription().addAll(List.of(description));
        catalog.add(r);
    }

    /** An item with enchantments written as "sharpness:5" (works on 1.20.4 and 1.21+). */
    static ItemStack item(Material material, int amount, String... enchants) {
        ItemStack stack = new ItemStack(material, amount);
        if (enchants.length == 0) return stack;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        for (String e : enchants) {
            String[] p = e.split(":");
            Enchantment ench = Enchantment.getByKey(NamespacedKey.minecraft(p[0]));
            if (ench != null) meta.addEnchant(ench, Integer.parseInt(p[1]), true);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    @SuppressWarnings("unused")
    private static String c(String s) {
        return Text.color(s);
    }
}
