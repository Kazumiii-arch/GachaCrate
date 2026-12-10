package com.kazumiii.gachacrate.commands;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.GachaException;
import com.kazumiii.gachacrate.gacha.GachaReward;
import com.kazumiii.gachacrate.gacha.PullResult;
import com.kazumiii.gachacrate.gacha.engine.Odds;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.gacha.engine.Rules;
import com.kazumiii.gachacrate.profile.Profile;
import com.kazumiii.gachacrate.profile.PullRecord;
import com.kazumiii.gachacrate.util.Text;
import com.kazumiii.gachacrate.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * /gacha — pulls, banners, rates, pity, history, gems and admin tools.
 * The menus (phase 2) call the same PullService, so commands and menus always agree.
 */
public class GachaCommand implements TabExecutor {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d HH:mm", Locale.ROOT);
    private final GachaCrate plugin;

    public GachaCommand(GachaCrate plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 && sender instanceof Player p) {
            com.kazumiii.gachacrate.guis.BannerMenu.openDefault(p);
            return true;
        }
        String sub = args.length == 0 ? "banners" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "menu", "open" -> {
                if (!(sender instanceof Player p)) return true;
                Banner b = args.length >= 2 ? plugin.getBanners().get(args[1]) : null;
                if (b != null && b.isActive(LocalDateTime.now())) new com.kazumiii.gachacrate.guis.BannerMenu(p, b, null).open();
                else com.kazumiii.gachacrate.guis.BannerMenu.openDefault(p);
            }
            case "banners", "list" -> banners(sender, label);
            case "pull", "wish", "roll" -> pull(sender, label, args);
            case "rates", "odds", "info" -> rates(sender, label, args);
            case "pity" -> pity(sender, args);
            case "history" -> history(sender, args);
            case "gems", "balance", "bal" -> gems(sender, label, args);
            case "daily" -> daily(sender);
            case "shop", "buy" -> {
                if (!(sender instanceof Player p)) return true;
                if (!plugin.getGemShop().available()) Lang.send(p, "shop.unavailable");
                else new com.kazumiii.gachacrate.guis.GemShopMenu(p, null).open();
            }
            case "admin" -> admin(sender, label, Arrays.copyOfRange(args, 1, args.length));
            case "reload" -> admin(sender, label, new String[]{"reload"});
            case "help" -> help(sender, label);
            default -> {
                // "/gacha dawnfire" opens that banner.
                Banner b = plugin.getBanners().get(sub);
                if (b != null && sender instanceof Player p && b.isActive(LocalDateTime.now())) new com.kazumiii.gachacrate.guis.BannerMenu(p, b, null).open();
                else if (b != null) rates(sender, label, new String[]{"rates", sub});
                else help(sender, label);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ players
    private void help(CommandSender s, String label) {
        s.sendMessage(Text.color("&8&m                                    "));
        s.sendMessage(Text.color("  &6&lGacha &7— pull on banners for rewards"));
        line(s, label, "", "open the wish screen");
        line(s, label, "banners", "banners running now");
        line(s, label, "pull <banner> [1|10]", "pull once or ten times");
        line(s, label, "rates <banner>", "odds, pity and rewards");
        line(s, label, "pity", "your pity on every banner");
        line(s, label, "history [page]", "your last pulls");
        line(s, label, "gems", "your " + Text.strip(plugin.getPullService().gemName()));
        if (plugin.getConfig().getInt("gems.daily", 0) > 0) line(s, label, "daily", "free daily " + Text.strip(plugin.getPullService().gemName()));
        if (plugin.getGemShop().available()) line(s, label, "shop", "buy " + Text.strip(plugin.getPullService().gemName()) + " with money");
        if (s.hasPermission("gacha.admin")) line(s, label, "admin", "admin commands");
        s.sendMessage(Text.color("&8&m                                    "));
    }

    private void line(CommandSender s, String label, String usage, String what) {
        s.sendMessage(Text.color("  &e/" + label + " " + usage + " &8· &7" + what));
    }

    private void banners(CommandSender s, String label) {
        List<Banner> active = plugin.getBanners().active();
        if (active.isEmpty()) {
            Lang.send(s, "general.no-banners");
            return;
        }
        s.sendMessage(Text.color("&8&m                                    "));
        for (Banner b : active) {
            String kind = b.getType() == Banner.Type.LIMITED ? "&c&lLIMITED " : "&b&lSTANDARD ";
            s.sendMessage(Text.color("  " + kind + "&r" + b.getDisplayName() + " &8(" + b.getId() + ")"));
            Banner.Contents c = b.contents(plugin.getRewardCatalog());
            if (!c.featured5().isEmpty()) {
                s.sendMessage(Text.color("    &7Rate up: " + c.featured5().stream().map(GachaReward::getDisplayName)
                        .collect(Collectors.joining("&7, "))));
            }
            String ends = b.getEnds() == null ? "" : " &8· &7ends in &f" + left(b.getEnds());
            s.sendMessage(Text.color("    &d" + b.getCost() + " " + Text.strip(plugin.getPullService().gemName())
                    + " &7a pull" + ends + " &8· &e/" + label + " pull " + b.getId()));
        }
        s.sendMessage(Text.color("&8&m                                    "));
    }

    private void pull(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Lang.send(sender, "general.player-only");
            return;
        }
        Banner banner = args.length >= 2 ? plugin.getBanners().get(args[1]) : firstActive();
        if (banner == null) {
            Text.send(player, "&cPick a banner: &e/" + label + " pull <banner> [1|10]");
            return;
        }
        int count = 1;
        if (args.length >= 3) {
            try {
                count = Integer.parseInt(args[2].replace("x", ""));
            } catch (NumberFormatException e) {
                count = -1;
            }
        }
        if (count != 1 && count != 10) {
            Lang.send(player, "pull.one-or-ten");
            return;
        }
        try {
            List<PullResult> results = plugin.getPullService().pull(player, banner, count);
            com.kazumiii.gachacrate.guis.PullAnimation.play(player, banner, results, null);
        } catch (GachaException e) {
            Text.send(player, e.getMessage());
        }
    }

    private void rates(CommandSender s, String label, String[] args) {
        Banner b = args.length >= 2 ? plugin.getBanners().get(args[1]) : firstActive();
        if (b == null) {
            Text.send(s, "&cPick a banner: &e/" + label + " rates <banner>");
            return;
        }
        Rules r = b.getRules();
        Banner.Contents c = b.contents(plugin.getRewardCatalog());
        s.sendMessage(Text.color("&8&m                                    "));
        s.sendMessage(Text.color("  " + b.getDisplayName() + " &8· &7" + b.getType().name().toLowerCase(Locale.ROOT)
                + " banner &8· &d" + b.getCost() + " " + Text.strip(plugin.getPullService().gemName())));
        for (String d : b.getDescription()) s.sendMessage(Text.color("  &7" + d));
        s.sendMessage(Text.color("  &6★★★★★ &f" + Text.number(r.rate5) + "% &7base, &f" + Text.number(Odds.consolidated5(r))
                + "% &7with pity &8(&7guaranteed by pull " + r.hardPity5 + ", ~" + Math.round(Odds.averagePulls5(r)) + " on average&8)"));
        s.sendMessage(Text.color("  &d★★★★ &f" + Text.number(r.rate4) + "% &7base &8(&7at least one every " + r.hardPity4 + " pulls&8)"));
        if (!c.featured5().isEmpty()) {
            s.sendMessage(Text.color("  &7Rate up 5★: " + names(c.featured5()) + " &8(" + Text.number(r.featured5) + "%"
                    + (r.guarantee ? ", guaranteed after a loss" : "") + ")"));
        }
        if (!c.featured4().isEmpty()) s.sendMessage(Text.color("  &7Rate up 4★: " + names(c.featured4())));
        if (!c.other5().isEmpty()) s.sendMessage(Text.color("  &7Other 5★: " + names(c.other5())));
        if (!c.other4().isEmpty()) s.sendMessage(Text.color("  &7Other 4★: " + names(c.other4())));
        s.sendMessage(Text.color("  &7Plus " + c.three().size() + " 3★ rewards."));
        if (b.getEnds() != null) s.sendMessage(Text.color("  &7Ends in &f" + left(b.getEnds())));
        s.sendMessage(Text.color("&8&m                                    "));
    }

    private void pity(CommandSender sender, String[] args) {
        Player target = playerArg(sender, args, 1, "gacha.admin.view");
        if (target == null) return;
        Profile p = plugin.getProfiles().get(target);
        sender.sendMessage(Text.color("&8&m                                    "));
        sender.sendMessage(Text.color("  &6Pity &7— " + target.getName()));
        boolean any = false;
        for (Banner b : plugin.getBanners().active()) {
            PityState st = p.pity(b.getPityGroup());
            any = true;
            sender.sendMessage(Text.color("  " + b.getDisplayName() + " &7· 5★ in at most &f" + (b.getRules().hardPity5 - st.pity5)
                    + " &7· 4★ in at most &f" + (b.getRules().hardPity4 - st.pity4)
                    + (st.guaranteed5 ? " &6· next 5★ is rate up" : "")));
        }
        if (!any) sender.sendMessage(Text.color("  &7No banners are running."));
        sender.sendMessage(Text.color("&8&m                                    "));
    }

    private void history(CommandSender sender, String[] args) {
        Player target = sender instanceof Player self ? self : null;
        int page = 1;
        for (int i = 1; i < args.length; i++) {
            try {
                page = Math.max(1, Integer.parseInt(args[i]));
            } catch (NumberFormatException e) {
                if (!sender.hasPermission("gacha.admin.view")) continue;
                target = Bukkit.getPlayerExact(args[i]);
            }
        }
        if (target == null) {
            Lang.send(sender, "general.not-online");
            return;
        }
        List<PullRecord> all = plugin.getProfiles().get(target).getHistory();
        int per = 10, pages = Math.max(1, (all.size() + per - 1) / per);
        page = Math.min(page, pages);
        sender.sendMessage(Text.color("&8&m                                    "));
        sender.sendMessage(Text.color("  &6History &7— " + target.getName() + " &8(page " + page + "/" + pages + ")"));
        if (all.isEmpty()) sender.sendMessage(Text.color("  &7No pulls yet."));
        for (PullRecord r : all.subList((page - 1) * per, Math.min(all.size(), page * per))) {
            String when = WHEN.format(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(r.time()), ZoneId.systemDefault()));
            Banner b = plugin.getBanners().get(r.banner());
            sender.sendMessage(Text.color("  &8" + when + " " + GachaReward.starColor(r.stars()) + GachaReward.starText(r.stars())
                    + " &f" + r.name() + (r.stars() == 5 ? " &8(pity " + r.pity() + ")" : "")
                    + " &8· " + (b == null ? r.banner() : Text.strip(b.getDisplayName()))));
        }
        sender.sendMessage(Text.color("&8&m                                    "));
    }

    private void gems(CommandSender sender, String label, String[] args) {
        Player target = playerArg(sender, args, 1, "gacha.admin.view");
        if (target == null) return;
        Profile p = plugin.getProfiles().get(target);
        if (target == sender) Lang.send(sender, "gems.balance", "%amount%", com.kazumiii.gachacrate.guis.Ui.number(p.getGems()), "%gems%", plugin.getPullService().gemName());
        else Lang.send(sender, "gems.balance-other", "%player%", target.getName(), "%amount%", com.kazumiii.gachacrate.guis.Ui.number(p.getGems()), "%gems%", plugin.getPullService().gemName());
    }

    private void daily(CommandSender sender) {
        if (!(sender instanceof Player player)) return;
        int amount = plugin.getConfig().getInt("gems.daily", 0);
        if (amount <= 0) {
            Lang.send(player, "daily.off");
            return;
        }
        Profile p = plugin.getProfiles().get(player);
        String today = LocalDate.now().toString();
        if (today.equals(p.getLastDailyClaim())) {
            LocalDateTime midnight = LocalDate.now().plusDays(1).atStartOfDay();
            Lang.send(player, "daily.wait", "%time%", left(midnight));
            return;
        }
        p.setLastDailyClaim(today);
        p.addGems(amount);
        Lang.send(player, "daily.claimed", "%amount%", amount, "%gems%", plugin.getPullService().gemName(),
                "%total%", com.kazumiii.gachacrate.guis.Ui.number(p.getGems()));
    }

    // ------------------------------------------------------------------ admin
    private void admin(CommandSender s, String label, String[] a) {
        if (!s.hasPermission("gacha.admin")) {
            Lang.send(s, "general.no-permission");
            return;
        }
        if (a.length == 0 && s instanceof Player p) {
            if (!p.hasPermission("gacha.admin.edit")) {
                Text.send(p, "&cYou don't have permission to use the editor.");
                return;
            }
            new com.kazumiii.gachacrate.guis.editor.AdminMenu(p).open();
            return;
        }
        String sub = a.length == 0 ? "help" : a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "editor", "edit" -> {
                if (s instanceof Player p) new com.kazumiii.gachacrate.guis.editor.AdminMenu(p).open();
            }
            case "gems" -> adminGems(s, label, a);
            case "resetpity" -> resetPity(s, label, a);
            case "reload" -> {
                plugin.reloadAll();
                Text.send(s, "&aReloaded: " + plugin.getBanners().all().size() + " banners, "
                        + plugin.getRewardCatalog().all().size() + " rewards.");
            }
            case "backup" -> backup(s, label, a);
            case "simulate" -> simulate(s, label, a);
            case "place", "setcrate" -> place(s, label, a);
            case "remove", "removecrate" -> removeCrate(s);
            case "crates" -> listCrates(s);
            default -> {
                s.sendMessage(Text.color("&8&m                                    "));
                s.sendMessage(Text.color("  &6&lGacha admin"));
                line(s, label, "admin", "open the editor (banners, rewards, odds, animations)");
                line(s, label, "admin place <banner>", "turn the block you look at into a crate");
                line(s, label, "admin remove", "remove the crate you look at (or sneak + break it)");
                line(s, label, "admin crates", "list placed crates");
                line(s, label, "admin gems <give|take|set> <player> <amount>", "change gems (works offline)");
                line(s, label, "admin resetpity <player> [group]", "reset pity");
                line(s, label, "admin simulate <banner> [pulls]", "test the odds without giving anything");
                line(s, label, "admin backup [list|restore <name>]", "back up, list or restore rewards and banners");
                line(s, label, "admin reload", "reload config and files");
                s.sendMessage(Text.color("&8&m                                    "));
            }
        }
    }

    private void adminGems(CommandSender s, String label, String[] a) {
        if (a.length < 4) {
            Text.send(s, "&cUse &e/" + label + " admin gems <give|take|set> <player> <amount>");
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(a[3]);
        } catch (NumberFormatException e) {
            Text.send(s, "&cThat isn't a number.");
            return;
        }
        if (amount < 0) {
            Text.send(s, "&cUse a positive number.");
            return;
        }
        OfflinePlayer target = offline(a[2]);
        if (target == null) {
            Text.send(s, "&cNo player called &f" + a[2] + "&c has joined this server.");
            return;
        }
        String mode = a[1].toLowerCase(Locale.ROOT);
        if (!List.of("give", "add", "take", "remove", "set").contains(mode)) {
            Text.send(s, "&cUse give, take or set.");
            return;
        }
        Profile p = plugin.getProfiles().editOffline(target.getUniqueId(), prof -> {
            switch (mode) {
                case "give", "add" -> prof.addGems(amount);
                case "take", "remove" -> prof.addGems(-amount);
                default -> prof.setGems(amount);
            }
        });
        Text.send(s, "&a" + name(target) + " now has &d" + Text.number(p.getGems()) + " " + plugin.getPullService().gemName() + "&a.");
        if (target.getPlayer() != null && target.getPlayer() != s && mode.matches("give|add")) {
            Lang.send(target.getPlayer(), "gems.received", "%amount%", amount, "%gems%", plugin.getPullService().gemName());
        }
    }

    private void backup(CommandSender s, String label, String[] a) {
        String mode = a.length >= 2 ? a[1].toLowerCase(Locale.ROOT) : "";
        if (mode.equals("list")) {
            List<String> names = plugin.getBackupManager().list();
            if (names.isEmpty()) {
                Text.send(s, "&7No backups yet.");
                return;
            }
            Text.send(s, "&6Backups &7(newest first):");
            for (String n : names.subList(0, Math.min(10, names.size()))) s.sendMessage(Text.color("  &f" + n));
            return;
        }
        if (mode.equals("restore")) {
            if (a.length < 3) {
                Text.send(s, "&cUsage: /" + label + " admin backup restore <name> &7(see /" + label + " admin backup list)");
                return;
            }
            String error = plugin.getBackupManager().restore(a[2]);
            Text.send(s, error == null ? "&aRestored &f" + a[2] + "&a. Your previous files were backed up first." : "&c" + error);
            return;
        }
        String name = plugin.getBackupManager().create("manual");
        Text.send(s, name == null ? "&cNothing to back up." : "&aSaved backup &f" + name);
    }

    private void resetPity(CommandSender s, String label, String[] a) {
        if (a.length < 2) {
            Text.send(s, "&cUse &e/" + label + " admin resetpity <player> [group]");
            return;
        }
        OfflinePlayer target = offline(a[1]);
        if (target == null) {
            Text.send(s, "&cNo player called &f" + a[1] + "&c has joined this server.");
            return;
        }
        String group = a.length >= 3 ? a[2].toLowerCase(Locale.ROOT) : null;
        plugin.getProfiles().editOffline(target.getUniqueId(), prof -> {
            if (group == null) prof.allPity().clear();
            else prof.allPity().remove(group);
            prof.markDirty();
        });
        Text.send(s, "&aReset " + (group == null ? "all pity" : "pity group &f" + group) + " &afor " + name(target) + ".");
    }

    private org.bukkit.block.Block target(CommandSender s) {
        if (!(s instanceof Player p)) {
            Text.send(s, "&cOnly players can do this.");
            return null;
        }
        org.bukkit.block.Block b = p.getTargetBlockExact(6);
        if (b == null || b.getType().isAir()) {
            Text.send(s, "&cLook at a block (within 6 blocks).");
            return null;
        }
        return b;
    }

    private void place(CommandSender s, String label, String[] a) {
        Banner banner = a.length >= 2 ? plugin.getBanners().get(a[1]) : null;
        if (banner == null) {
            Text.send(s, "&cUse &e/" + label + " admin place <banner>&c. Banners: &f"
                    + plugin.getBanners().all().stream().map(Banner::getId).collect(Collectors.joining(", ")));
            return;
        }
        org.bukkit.block.Block b = target(s);
        if (b == null) return;
        var existing = plugin.getCrates().at(b);
        if (existing != null) {
            plugin.getHolograms().remove(existing);
            plugin.getCrates().update(existing.withBanner(banner.getId()));
            Text.send(s, "&aThat crate now uses " + banner.getDisplayName() + "&a.");
            return;
        }
        var c = plugin.getCrates().place(b, banner.getId());
        Text.send(s, "&aPlaced crate &f" + c.id() + " &afor " + banner.getDisplayName()
                + "&a. Right-click: wish · Left-click: preview · Sneak + right-click: quick wish.");
    }

    private void removeCrate(CommandSender s) {
        org.bukkit.block.Block b = target(s);
        if (b == null) return;
        var c = plugin.getCrates().remove(b);
        if (c == null) {
            Text.send(s, "&cThat block isn't a crate.");
            return;
        }
        plugin.getHolograms().remove(c);
        Text.send(s, "&eRemoved crate &f" + c.id() + "&e.");
    }

    private void listCrates(CommandSender s) {
        if (plugin.getCrates().all().isEmpty()) {
            Text.send(s, "&7No crates placed yet. Look at a block and use &e/gacha admin place <banner>&7.");
            return;
        }
        for (var c : plugin.getCrates().all()) {
            s.sendMessage(Text.color("  &e" + c.id() + " &8· &7" + c.banner() + " &8· &7" + c.world() + " " + c.x() + ", " + c.y() + ", " + c.z()));
        }
    }

    /** Runs pulls on a copy of fresh pity, to show owners what their odds really give. Nothing is handed out. */
    private void simulate(CommandSender s, String label, String[] a) {
        Banner b = a.length >= 2 ? plugin.getBanners().get(a[1]) : null;
        if (b == null) {
            Text.send(s, "&cUse &e/" + label + " admin simulate <banner> [pulls]");
            return;
        }
        int n = 100_000;
        if (a.length >= 3) {
            try {
                n = Math.max(100, Math.min(5_000_000, Integer.parseInt(a[2])));
            } catch (NumberFormatException ignored) {
            }
        }
        var pool = b.contents(plugin.getRewardCatalog()).pool();
        if (pool.isEmpty()) {
            Text.send(s, "&cThat banner has no rewards.");
            return;
        }
        PityState st = new PityState();
        java.util.SplittableRandom rnd = new java.util.SplittableRandom();
        long fives = 0, fours = 0, featured = 0;
        int longest = 0, since = 0;
        for (int i = 0; i < n; i++) {
            var o = com.kazumiii.gachacrate.gacha.engine.PullEngine.pull(b.getRules(), pool, st, rnd::nextDouble);
            since++;
            if (o.stars() == 5) {
                fives++;
                if (o.featured()) featured++;
                longest = Math.max(longest, since);
                since = 0;
            } else if (o.stars() == 4) fours++;
        }
        Text.send(s, "&7" + Text.number(n) + " test pulls on " + b.getDisplayName() + "&7: &65★ &f"
                + Text.number(100.0 * fives / n) + "% &8· &d4★ &f" + Text.number(100.0 * fours / n) + "% &8· &7"
                + (fives == 0 ? "no 5★" : Text.number((double) n / fives) + " pulls per 5★, longest " + longest
                + ", rate up " + Text.number(100.0 * featured / fives) + "%"));
    }

    // ------------------------------------------------------------------ helpers
    private Banner firstActive() {
        List<Banner> active = plugin.getBanners().active();
        return active.isEmpty() ? null : active.get(0);
    }

    private Player playerArg(CommandSender sender, String[] args, int index, String otherPerm) {
        if (args.length > index && sender.hasPermission(otherPerm)) {
            Player p = Bukkit.getPlayerExact(args[index]);
            if (p == null) Lang.send(sender, "general.not-online");
            return p;
        }
        if (sender instanceof Player p) return p;
        Text.send(sender, "&cName a player.");
        return null;
    }

    @SuppressWarnings("deprecation")
    private static OfflinePlayer offline(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        OfflinePlayer p = Bukkit.getOfflinePlayer(name);
        return p.hasPlayedBefore() ? p : null;
    }

    private static String name(OfflinePlayer p) {
        return p.getName() == null ? p.getUniqueId().toString() : p.getName();
    }

    private static String names(List<GachaReward> list) {
        return list.stream().map(GachaReward::getDisplayName).collect(Collectors.joining("&7, "));
    }

    /** "3d 4h", "5h 20m", "12m". */
    public static String left(LocalDateTime until) {
        Duration d = Duration.between(LocalDateTime.now(), until);
        if (d.isNegative()) return "0m";
        long days = d.toDays(), hours = d.toHoursPart(), minutes = Math.max(1, d.toMinutesPart());
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        return minutes + "m";
    }

    // ------------------------------------------------------------------ tab
    @Override
    public List<String> onTabComplete(CommandSender s, Command command, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.addAll(List.of("banners", "pull", "rates", "pity", "history", "gems", "help"));
            if (plugin.getGemShop().available()) out.add("shop");
            if (plugin.getConfig().getInt("gems.daily", 0) > 0) out.add("daily");
            if (s.hasPermission("gacha.admin")) out.add("admin");
        } else if (args.length == 2 && List.of("pull", "rates", "wish", "odds").contains(args[0].toLowerCase(Locale.ROOT))) {
            for (Banner b : plugin.getBanners().active()) out.add(b.getId());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("pull")) {
            out.addAll(List.of("1", "10"));
        } else if (args[0].equalsIgnoreCase("admin") && s.hasPermission("gacha.admin")) {
            if (args.length == 2) out.addAll(List.of("editor", "help", "place", "remove", "crates", "gems", "resetpity", "simulate", "backup", "reload"));
            else if (args.length == 3 && args[1].equalsIgnoreCase("place")) for (Banner b : plugin.getBanners().all()) out.add(b.getId());
            else if (args.length == 3 && args[1].equalsIgnoreCase("gems")) out.addAll(List.of("give", "take", "set"));
            else if (args.length == 3 && args[1].equalsIgnoreCase("backup")) out.addAll(List.of("list", "restore"));
            else if (args.length == 4 && args[1].equalsIgnoreCase("backup") && args[2].equalsIgnoreCase("restore")) out.addAll(plugin.getBackupManager().list());
            else if (args.length == 3 && args[1].equalsIgnoreCase("simulate")) for (Banner b : plugin.getBanners().all()) out.add(b.getId());
            else if ((args.length == 4 && args[1].equalsIgnoreCase("gems")) || (args.length == 3 && args[1].equalsIgnoreCase("resetpity"))) {
                for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            }
        }
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(o -> !o.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
