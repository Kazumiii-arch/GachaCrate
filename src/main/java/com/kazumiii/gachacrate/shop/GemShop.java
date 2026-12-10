package com.kazumiii.gachacrate.shop;

import com.kazumiii.gachacrate.GachaCrate;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Gem packs bought with server money (Vault + an economy plugin such as EssentialsX). */
public class GemShop {

    public record Pack(String id, String name, long gems, double price, Material icon) {
    }

    private final GachaCrate plugin;
    private Object hook;   // EconomyHook, kept as Object so servers without Vault never load the class

    public GemShop(GachaCrate plugin) {
        this.plugin = plugin;
    }

    /** True if the shop is turned on and an economy is ready. */
    public boolean available() {
        if (!plugin.getConfig().getBoolean("shop.enabled", true)) return false;
        if (!Bukkit.getPluginManager().isPluginEnabled("Vault")) return false;
        try {
            if (hook == null) hook = new EconomyHook();
            return ((EconomyHook) hook).isReady();
        } catch (Throwable t) {
            return false;
        }
    }

    public List<Pack> packs() {
        List<Pack> out = new ArrayList<>();
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("shop.packs");
        if (s == null) return out;
        for (String id : s.getKeys(false)) {
            ConfigurationSection p = s.getConfigurationSection(id);
            if (p == null) continue;
            Material m = Material.matchMaterial(p.getString("icon", "AMETHYST_SHARD"));
            out.add(new Pack(id, p.getString("name", "&d" + p.getLong("gems") + " Gems"), p.getLong("gems"), p.getDouble("price"),
                    m == null ? Material.AMETHYST_SHARD : m));
        }
        return out;
    }

    public String format(double amount) {
        return available() ? ((EconomyHook) hook).format(amount) : String.valueOf(amount);
    }

    public double balance(Player p) {
        return available() ? ((EconomyHook) hook).balance(p) : 0;
    }

    /** Buys a pack. Returns null on success, or a message for the player. */
    public String buy(Player p, Pack pack) {
        if (!available()) return com.kazumiii.gachacrate.util.Lang.get("shop.unavailable");
        EconomyHook eco = (EconomyHook) hook;
        if (!eco.has(p, pack.price())) return com.kazumiii.gachacrate.util.Lang.get("shop.need-money", "%price%", eco.format(pack.price()));
        String error = eco.withdraw(p, pack.price());
        if (error != null) return "&c" + error;
        plugin.getProfiles().get(p).addGems(pack.gems());
        plugin.getLogger().info(p.getName() + " bought " + pack.gems() + " gems for " + eco.format(pack.price()) + ".");
        return null;
    }
}
