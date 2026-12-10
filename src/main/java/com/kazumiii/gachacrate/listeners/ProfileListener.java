package com.kazumiii.gachacrate.listeners;

import com.kazumiii.gachacrate.GachaCrate;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Loads a player's gacha profile on join and saves it on quit. */
public class ProfileListener implements Listener {

    private final GachaCrate plugin;

    public ProfileListener(GachaCrate plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getProfiles().load(event.getPlayer());
        int start = plugin.getConfig().getInt("gems.starting", 0);
        var profile = plugin.getProfiles().get(event.getPlayer());
        if (start > 0 && profile.getTotalPulls() == 0 && profile.getGemsSpent() == 0 && profile.getGems() == 0
                && !event.getPlayer().hasPlayedBefore()) {
            profile.addGems(start);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getPullService().setBusy(event.getPlayer(), false);
        plugin.getProfiles().unload(event.getPlayer());
    }
}
