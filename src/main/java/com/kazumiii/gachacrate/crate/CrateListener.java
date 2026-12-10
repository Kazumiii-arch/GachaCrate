package com.kazumiii.gachacrate.crate;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaException;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.guis.BannerMenu;
import com.kazumiii.gachacrate.guis.PullAnimation;
import com.kazumiii.gachacrate.guis.RatesMenu;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Clicking crates and keeping them safe.
 * Right-click: wish menu · Left-click: rewards and odds · Sneak + right-click: quick single wish.
 */
public class CrateListener implements Listener {

    private final GachaCrate plugin;

    public CrateListener(GachaCrate plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action a = event.getAction();
        if (a != Action.RIGHT_CLICK_BLOCK && a != Action.LEFT_CLICK_BLOCK) return;
        PlacedCrate crate = plugin.getCrates().at(event.getClickedBlock());
        if (crate == null) return;
        Player p = event.getPlayer();
        // Admins sneaking with left-click may break it (see onBreak).
        if (a == Action.LEFT_CLICK_BLOCK && p.isSneaking() && p.hasPermission("gacha.admin")) return;
        event.setCancelled(true);

        Banner banner = plugin.getBanners().get(crate.banner());
        if (banner == null || !banner.isActive(LocalDateTime.now())) {
            com.kazumiii.gachacrate.util.Lang.send(p, "crate.closed");
            return;
        }
        if (a == Action.LEFT_CLICK_BLOCK) {
            new RatesMenu(p, banner, crate).open();
        } else if (p.isSneaking() && plugin.getConfig().getBoolean("crates.sneak-quick-wish", true)) {
            quickWish(p, banner, crate);
        } else {
            new BannerMenu(p, banner, crate).open();
        }
    }

    private void quickWish(Player p, Banner banner, PlacedCrate crate) {
        if (!com.kazumiii.gachacrate.anim.WorldAnimation.reserve(crate)) {
            com.kazumiii.gachacrate.util.Lang.send(p, "crate.in-use");
            return;
        }
        try {
            List<PullResult> results = plugin.getPullService().pull(p, banner, 1);
            PullAnimation.play(p, banner, results, crate);
        } catch (GachaException e) {
            com.kazumiii.gachacrate.anim.WorldAnimation.release(crate);
            Text.send(p, e.getMessage());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        PlacedCrate crate = plugin.getCrates().at(event.getBlock());
        if (crate == null) return;
        Player p = event.getPlayer();
        if (p.hasPermission("gacha.admin") && p.isSneaking()) {
            plugin.getCrates().remove(event.getBlock());
            plugin.getHolograms().remove(crate);
            Text.send(p, "&eRemoved crate &f" + crate.id() + "&e.");
            return;
        }
        event.setCancelled(true);
        if (p.hasPermission("gacha.admin")) Text.send(p, "&7Sneak while breaking to remove this crate.");
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(b -> plugin.getCrates().at(b) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(b -> plugin.getCrates().at(b) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block b : event.getBlocks()) if (plugin.getCrates().at(b) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block b : event.getBlocks()) if (plugin.getCrates().at(b) != null) event.setCancelled(true);
    }
}
