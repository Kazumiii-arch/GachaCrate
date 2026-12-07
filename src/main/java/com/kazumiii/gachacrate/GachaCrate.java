package com.kazumiii.gachacrate;

import com.kazumiii.gachacrate.backup.BackupManager;
import com.kazumiii.gachacrate.commands.GachaCommand;
import com.kazumiii.gachacrate.crate.CrateListener;
import com.kazumiii.gachacrate.crate.CrateManager;
import com.kazumiii.gachacrate.crate.HologramManager;
import com.kazumiii.gachacrate.gacha.BannerManager;
import com.kazumiii.gachacrate.gacha.DefaultContent;
import com.kazumiii.gachacrate.gacha.PullLog;
import com.kazumiii.gachacrate.gacha.PullService;
import com.kazumiii.gachacrate.gacha.RewardCatalog;
import com.kazumiii.gachacrate.guis.Menu;
import com.kazumiii.gachacrate.guis.MenuListener;
import com.kazumiii.gachacrate.holograms.GachaPlaceholders;
import com.kazumiii.gachacrate.listeners.ProfileListener;
import com.kazumiii.gachacrate.profile.ProfileManager;
import com.kazumiii.gachacrate.util.UpdateChecker;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * GachaCrate 3: banner gacha with pity, rate-up rewards, gems and pull history.
 */
public final class GachaCrate extends JavaPlugin {

    private static GachaCrate instance;

    private BackupManager backupManager;
    private RewardCatalog rewardCatalog;
    private BannerManager banners;
    private ProfileManager profiles;
    private PullService pullService;
    private PullLog pullLog;
    private CrateManager crates;
    private com.kazumiii.gachacrate.shop.GemShop gemShop;
    private HologramManager holograms;
    private boolean placeholderApiEnabled;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        com.kazumiii.gachacrate.util.Lang.load(this);

        backupManager = new BackupManager(this);
        if (getConfig().getBoolean("backups.enabled", true)) backupManager.create("startup");

        rewardCatalog = new RewardCatalog(this);
        banners = new BannerManager(this);
        if (!rewardCatalog.fileExists() && !banners.fileExists()) {
            // First start: two banners and a set of rewards so the plugin works right away.
            DefaultContent.create(rewardCatalog, banners);
            rewardCatalog.save();
            banners.save();
            getLogger().info("Created starter banners (dawnfire, starlight). Change them in /gacha admin.");
        }
        loadContent();

        profiles = new ProfileManager(this);
        pullService = new PullService(this);
        pullLog = new PullLog(this);

        GachaCommand command = new GachaCommand(this);
        PluginCommand gacha = getCommand("gacha");
        if (gacha != null) {
            gacha.setExecutor(command);
            gacha.setTabCompleter(command);
        }

        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        getServer().getPluginManager().registerEvents(new ProfileListener(this), this);

        gemShop = new com.kazumiii.gachacrate.shop.GemShop(this);
        crates = new CrateManager(this);
        crates.load();
        holograms = new HologramManager(this);
        getServer().getPluginManager().registerEvents(new CrateListener(this), this);
        getServer().getPluginManager().registerEvents(holograms, this);
        holograms.start();

        UpdateChecker updateChecker = new UpdateChecker(this);
        getServer().getPluginManager().registerEvents(updateChecker, this);
        updateChecker.start();

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                placeholderApiEnabled = new GachaPlaceholders(this).register();
            } catch (Throwable t) {
                getLogger().log(Level.WARNING, "Could not hook into PlaceholderAPI.", t);
            }
        }

        for (Player player : getServer().getOnlinePlayers()) profiles.load(player);
        profiles.startAutosave();

        getLogger().info("GachaCrate " + getDescription().getVersion() + " enabled: " + banners.active().size()
                + " banners running, " + rewardCatalog.all().size() + " rewards, " + crates.all().size() + " crates placed.");
    }

    private void loadContent() {
        rewardCatalog.load();
        banners.load();
        int empty = 0;
        for (var b : banners.all()) if (b.contents(rewardCatalog).size() == 0) empty++;
        if (empty > 0) getLogger().warning(empty + " banner(s) have no rewards and can't be pulled on.");
    }

    @Override
    public void onDisable() {
        Menu.closeAll();
        if (profiles != null) {
            profiles.stopAutosave();
            profiles.saveAll();
        }
        com.kazumiii.gachacrate.anim.WorldAnimation.stopAll();
        if (holograms != null) holograms.stop();
        getLogger().info("GachaCrate disabled.");
    }

    /** /gacha reload: config.yml, rewards.yml and banners.yml. Player data stays as it is. */
    public void reloadAll() {
        Menu.closeAll();
        com.kazumiii.gachacrate.anim.WorldAnimation.stopAll();
        profiles.saveAll();
        reloadConfig();
        com.kazumiii.gachacrate.util.Lang.load(this);
        loadContent();
        holograms.stop();
        crates.load();
        holograms.start();
        profiles.startAutosave();
    }

    public static GachaCrate getInstance() { return instance; }
    public BackupManager getBackupManager() { return backupManager; }
    public RewardCatalog getRewardCatalog() { return rewardCatalog; }
    public BannerManager getBanners() { return banners; }
    public ProfileManager getProfiles() { return profiles; }
    public PullService getPullService() { return pullService; }
    public PullLog getPullLog() { return pullLog; }
    public CrateManager getCrates() { return crates; }
    public com.kazumiii.gachacrate.shop.GemShop getGemShop() { return gemShop; }
    public HologramManager getHolograms() { return holograms; }
    public boolean isPlaceholderApiEnabled() { return placeholderApiEnabled; }
}
