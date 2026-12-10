package com.kazumiii.gachacrate.gacha;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.gacha.engine.Outcome;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.gacha.engine.PullEngine;
import com.kazumiii.gachacrate.profile.Profile;
import com.kazumiii.gachacrate.profile.PullRecord;
import com.kazumiii.gachacrate.util.Text;
import com.kazumiii.gachacrate.util.Lang;
import com.kazumiii.gachacrate.guis.Ui;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes pulls happen: checks the banner and gems, runs the engine, gives the rewards,
 * records history and announces 5-stars.
 */
public class PullService {

    private final GachaCrate plugin;
    private final SecureRandom random = new SecureRandom();
    /** Players in the middle of a pull animation can't start another. */
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    public PullService(GachaCrate plugin) {
        this.plugin = plugin;
    }

    public boolean isBusy(Player player) {
        return busy.contains(player.getUniqueId());
    }

    public void setBusy(Player player, boolean value) {
        if (value) busy.add(player.getUniqueId());
        else busy.remove(player.getUniqueId());
    }

    /** Checks if a pull is allowed, without changing anything. */
    public void check(Player player, Banner banner, int count) throws GachaException {
        if (banner == null) throw new GachaException(Lang.get("pull.no-banner"));
        if (!banner.isActive(LocalDateTime.now())) throw new GachaException(Lang.get("pull.closed", "%banner%", banner.getDisplayName()));
        String own = "gacha.pull." + banner.getId();
        // Every banner is open unless its own permission is taken away (set to false).
        if (!player.hasPermission("gacha.pull") || (player.isPermissionSet(own) && !player.hasPermission(own))) {
            throw new GachaException(Lang.get("pull.no-access"));
        }
        if (isBusy(player)) throw new GachaException(Lang.get("pull.busy"));
        Banner.Contents contents = banner.contents(plugin.getRewardCatalog());
        if (contents.size() == 0) throw new GachaException(Lang.get("pull.empty"));
        long price = (long) banner.getCost() * count;
        Profile profile = plugin.getProfiles().get(player);
        if (profile.getGems() < price) {
            throw new GachaException(Lang.get("pull.not-enough", "%price%", Ui.number(price), "%gems%", Text.strip(gemName()),
                    "%have%", Ui.number(profile.getGems())));
        }
    }

    /**
     * Pulls {@code count} times. Gems are taken, rewards given and history saved right away,
     * so nothing is lost if the player logs out during the animation.
     */
    public List<PullResult> pull(Player player, Banner banner, int count) throws GachaException {
        check(player, banner, count);
        Profile profile = plugin.getProfiles().get(player);
        long price = (long) banner.getCost() * count;
        profile.addGems(-price);
        profile.addGemsSpent(price);

        Banner.Contents c = banner.contents(plugin.getRewardCatalog());
        PityState state = profile.pity(banner.getPityGroup());
        int keep = Math.max(10, plugin.getConfig().getInt("history.keep", 100));
        List<PullResult> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Outcome o = PullEngine.pull(banner.getRules(), c.pool(), state, random::nextDouble);
            GachaReward reward = pick(c, o);
            results.add(new PullResult(reward, o.stars(), o.featured(), o.lostFiftyFifty(), o.pullNumber()));
            reward.give(player);
            profile.addPull(new PullRecord(System.currentTimeMillis(), banner.getId(), reward.getId(),
                    Text.strip(reward.getDisplayName()), o.stars(), o.featured(), o.pullNumber()), keep);
        }
        profile.markDirty();
        announce(player, banner, results);
        plugin.getPullLog().log(player, banner, results);
        return results;
    }

    private GachaReward pick(Banner.Contents c, Outcome o) {
        List<GachaReward> from = switch (o.stars()) {
            case 5 -> o.featured() ? c.featured5() : (c.other5().isEmpty() ? c.featured5() : c.other5());
            case 4 -> o.featured() ? c.featured4() : (c.other4().isEmpty() ? c.featured4() : c.other4());
            default -> c.three();
        };
        if (from.isEmpty()) {
            // The engine never picks an empty tier, but stay safe if the pool changed mid-pull.
            List<GachaReward> any = new ArrayList<>();
            any.addAll(c.three());
            any.addAll(c.other4());
            any.addAll(c.featured4());
            any.addAll(c.other5());
            any.addAll(c.featured5());
            from = any;
        }
        return from.get(random.nextInt(from.size()));
    }

    private void announce(Player player, Banner banner, List<PullResult> results) {
        String template = plugin.getConfig().getString("messages.broadcast-5-star", null);
        if (template == null) template = com.kazumiii.gachacrate.util.Lang.get("pull.broadcast-5-star");
        if (template == null || template.isBlank()) return;
        for (PullResult r : results) {
            if (r.stars() != 5) continue;
            String msg = template.replace("%player%", player.getName())
                    .replace("%reward%", r.reward().getDisplayName())
                    .replace("%banner%", banner.getDisplayName())
                    .replace("%pity%", String.valueOf(r.pity()));
            Bukkit.broadcastMessage(Text.prefix() + Text.color(msg));
        }
    }

    public String gemName() {
        return Text.color(plugin.getConfig().getString("gems.name", "&dGems"));
    }

    /** Results sorted best first (for the results screen). */
    public static List<PullResult> bestFirst(List<PullResult> results) {
        List<PullResult> copy = new ArrayList<>(results);
        Collections.sort(copy, (a, b) -> Integer.compare(b.stars(), a.stars()));
        return copy;
    }
}
