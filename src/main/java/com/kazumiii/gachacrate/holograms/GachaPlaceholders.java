package com.kazumiii.gachacrate.holograms;

import com.kazumiii.gachacrate.GachaCrate;
import com.kazumiii.gachacrate.commands.GachaCommand;
import com.kazumiii.gachacrate.gacha.Banner;
import com.kazumiii.gachacrate.gacha.engine.PityState;
import com.kazumiii.gachacrate.profile.Profile;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/**
 * PlaceholderAPI placeholders:
 * %gacha_gems%, %gacha_pulls%, %gacha_5stars%, %gacha_4stars%,
 * %gacha_pity_<banner>%, %gacha_pity4_<banner>%, %gacha_guaranteed_<banner>%,
 * %gacha_left_<banner>% (pulls until the 5-star is guaranteed), %gacha_left4_<banner>%,
 * %gacha_banner_<banner>_name%, %gacha_banner_<banner>_ends%.
 */
public class GachaPlaceholders extends PlaceholderExpansion {

    private final GachaCrate plugin;

    public GachaPlaceholders(GachaCrate plugin) {
        this.plugin = plugin;
    }

    @Override public String getIdentifier() { return "gacha"; }
    @Override public String getAuthor() { return "Kazumiii"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        String p = params.toLowerCase(java.util.Locale.ROOT);
        if (p.startsWith("banner_")) {
            String rest = p.substring(7);
            int cut = rest.lastIndexOf('_');
            if (cut <= 0) return "";
            Banner b = plugin.getBanners().get(rest.substring(0, cut));
            if (b == null) return "";
            return switch (rest.substring(cut + 1)) {
                case "name" -> b.getDisplayName();
                case "ends" -> b.getEnds() == null ? "never" : GachaCommand.left(b.getEnds());
                case "cost" -> String.valueOf(b.getCost());
                default -> "";
            };
        }
        if (player == null || !player.isOnline() || player.getPlayer() == null) return "";
        Profile prof = plugin.getProfiles().get(player.getPlayer());
        switch (p) {
            case "gems": return String.valueOf(prof.getGems());
            case "gems_formatted": return String.format(java.util.Locale.ROOT, "%,d", prof.getGems());
            case "pulls": return String.valueOf(prof.getTotalPulls());
            case "5stars": return String.valueOf(prof.getStarCount(5));
            case "4stars": return String.valueOf(prof.getStarCount(4));
            default: break;
        }
        String[] parts = p.split("_", 2);
        if (parts.length < 2) return null;
        Banner b = plugin.getBanners().get(parts[1]);
        if (b == null) return "";
        PityState st = prof.pity(b.getPityGroup());
        return switch (parts[0]) {
            case "pity" -> String.valueOf(st.pity5);
            case "pity4" -> String.valueOf(st.pity4);
            case "left" -> String.valueOf(b.getRules().hardPity5 - st.pity5);
            case "left4" -> String.valueOf(b.getRules().hardPity4 - st.pity4);
            case "guaranteed" -> st.guaranteed5 ? "yes" : "no";
            default -> null;
        };
    }
}
