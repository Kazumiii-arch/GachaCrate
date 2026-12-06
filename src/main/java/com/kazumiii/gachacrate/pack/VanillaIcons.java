package com.kazumiii.gachacrate.pack;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Items whose flat texture can be shown big on cards. The pack only points at the player's own
 * Minecraft textures (nothing from Mojang is copied into it). Only textures that exist with the same
 * name in every version from 1.20.4 to 1.21.x are listed; other items are shown normally in a slot.
 */
public final class VanillaIcons {

    private VanillaIcons() {
    }

    private static final Map<String, String> RENAMED = Map.of(
            "ENCHANTED_GOLDEN_APPLE", "golden_apple",
            "CROSSBOW", "crossbow_standby");

    private static final Set<String> SAFE = Set.of(
            // tools and weapons
            "WOODEN_SWORD", "STONE_SWORD", "IRON_SWORD", "GOLDEN_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD",
            "WOODEN_PICKAXE", "STONE_PICKAXE", "IRON_PICKAXE", "GOLDEN_PICKAXE", "DIAMOND_PICKAXE", "NETHERITE_PICKAXE",
            "WOODEN_AXE", "STONE_AXE", "IRON_AXE", "GOLDEN_AXE", "DIAMOND_AXE", "NETHERITE_AXE",
            "WOODEN_SHOVEL", "STONE_SHOVEL", "IRON_SHOVEL", "GOLDEN_SHOVEL", "DIAMOND_SHOVEL", "NETHERITE_SHOVEL",
            "WOODEN_HOE", "STONE_HOE", "IRON_HOE", "GOLDEN_HOE", "DIAMOND_HOE", "NETHERITE_HOE",
            "BOW", "CROSSBOW", "TRIDENT", "FISHING_ROD", "SHEARS", "FLINT_AND_STEEL", "SPYGLASS", "CARROT_ON_A_STICK",
            // armor
            "CHAINMAIL_HELMET", "CHAINMAIL_CHESTPLATE", "CHAINMAIL_LEGGINGS", "CHAINMAIL_BOOTS",
            "IRON_HELMET", "IRON_CHESTPLATE", "IRON_LEGGINGS", "IRON_BOOTS",
            "GOLDEN_HELMET", "GOLDEN_CHESTPLATE", "GOLDEN_LEGGINGS", "GOLDEN_BOOTS",
            "DIAMOND_HELMET", "DIAMOND_CHESTPLATE", "DIAMOND_LEGGINGS", "DIAMOND_BOOTS",
            "NETHERITE_HELMET", "NETHERITE_CHESTPLATE", "NETHERITE_LEGGINGS", "NETHERITE_BOOTS",
            "TURTLE_HELMET", "ELYTRA",
            // food
            "APPLE", "GOLDEN_APPLE", "ENCHANTED_GOLDEN_APPLE", "GOLDEN_CARROT", "BREAD", "COOKED_BEEF", "COOKIE", "CAKE",
            "HONEY_BOTTLE", "GLISTERING_MELON_SLICE",
            // materials
            "DIAMOND", "EMERALD", "IRON_INGOT", "GOLD_INGOT", "COPPER_INGOT", "NETHERITE_INGOT", "NETHERITE_SCRAP",
            "LAPIS_LAZULI", "REDSTONE", "QUARTZ", "AMETHYST_SHARD", "COAL", "CHARCOAL", "RAW_IRON", "RAW_GOLD", "RAW_COPPER",
            "IRON_NUGGET", "GOLD_NUGGET", "ECHO_SHARD", "PRISMARINE_SHARD", "PRISMARINE_CRYSTALS", "GLOWSTONE_DUST",
            // special
            "ENDER_PEARL", "ENDER_EYE", "EXPERIENCE_BOTTLE", "TOTEM_OF_UNDYING", "NETHER_STAR", "HEART_OF_THE_SEA",
            "NAUTILUS_SHELL", "BLAZE_ROD", "BLAZE_POWDER", "GHAST_TEAR", "DRAGON_BREATH", "SHULKER_SHELL",
            "PHANTOM_MEMBRANE", "RABBIT_FOOT", "SLIME_BALL", "MAGMA_CREAM", "NAME_TAG", "SADDLE", "LEAD", "BOOK",
            "ENCHANTED_BOOK", "WRITABLE_BOOK", "PAPER", "ARROW", "SPECTRAL_ARROW", "FIREWORK_ROCKET", "BUCKET",
            "WATER_BUCKET", "LAVA_BUCKET", "MILK_BUCKET", "STRING", "FEATHER", "BONE", "GUNPOWDER", "GOAT_HORN",
            "NETHERITE_UPGRADE_SMITHING_TEMPLATE", "MUSIC_DISC_CAT", "MUSIC_DISC_PIGSTEP", "MUSIC_DISC_OTHERSIDE");

    private static final Map<Material, String> CACHE = new HashMap<>();

    /** "minecraft:item/diamond_sword.png", or null if this item isn't shown big. */
    public static String texture(Material material) {
        if (material == null) return null;
        return CACHE.computeIfAbsent(material, m -> {
            if (!SAFE.contains(m.name())) return null;
            String name = RENAMED.getOrDefault(m.name(), m.name().toLowerCase(java.util.Locale.ROOT));
            return "minecraft:item/" + name + ".png";
        });
    }
}
