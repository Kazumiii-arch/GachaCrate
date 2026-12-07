package com.kazumiii.gachacrate.gacha;

import com.kazumiii.gachacrate.gacha.engine.Pool;
import com.kazumiii.gachacrate.gacha.engine.Rules;
import com.kazumiii.gachacrate.util.Text;
import org.bukkit.configuration.ConfigurationSection;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A gacha banner: which rewards it has, which are featured, the odds, the price and when it runs.
 * Banners with the same pity group share pity (e.g. every "limited" banner carries pity over).
 */
public class Banner {

    public enum Type { STANDARD, LIMITED }

    private final String id;
    private String name;
    private Type type = Type.STANDARD;
    private String pityGroup;
    private int cost = 160;                 // gems per pull
    private LocalDateTime starts;           // null = always
    private LocalDateTime ends;             // null = never ends
    private boolean enabled = true;
    private String art;                     // banner picture in the resource pack (banners/<art>.png)
    private int order = 0;                  // lower shows first
    private String animation;               // null = animation.default in config.yml
    private String particles;               // crate particle style, null = crates.particles.default
    private String particleColor;           // "#RRGGBB", null = gold for limited, blue for standard
    private final List<String> featured5 = new ArrayList<>();
    private final List<String> featured4 = new ArrayList<>();
    private final List<String> pool = new ArrayList<>();      // everything else it can give
    private final List<String> description = new ArrayList<>();
    private Rules rules = new Rules();

    public Banner(String id) {
        this.id = id.toLowerCase(Locale.ROOT);
    }

    public String getId() { return id; }
    public String getRawName() { return name; }
    public String getDisplayName() { return Text.color(name == null ? "&e" + id : name); }
    public void setName(String name) { this.name = name; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public String getPityGroup() { return pityGroup != null ? pityGroup : type == Type.LIMITED ? "limited" : id; }
    public void setPityGroup(String group) { this.pityGroup = group == null || group.isBlank() ? null : group.toLowerCase(Locale.ROOT); }
    public int getCost() { return cost; }
    public void setCost(int cost) { this.cost = Math.max(0, cost); }
    public LocalDateTime getStarts() { return starts; }
    public LocalDateTime getEnds() { return ends; }
    public void setStarts(LocalDateTime starts) { this.starts = starts; }
    public void setEnds(LocalDateTime ends) { this.ends = ends; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getArt() { return art; }
    public void setArt(String art) { this.art = art == null || art.isBlank() ? null : art.toLowerCase(Locale.ROOT); }
    public String getAnimation() { return animation; }
    public void setAnimation(String animation) { this.animation = animation == null || animation.isBlank() ? null : animation.toLowerCase(Locale.ROOT); }
    public String getParticles() { return particles; }
    public void setParticles(String p) { this.particles = p == null || p.isBlank() ? null : p.toLowerCase(Locale.ROOT); }
    public String getParticleColor() { return particleColor; }
    public void setParticleColor(String c) { this.particleColor = c == null || c.isBlank() ? null : c; }
    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }
    public List<String> getFeatured5() { return featured5; }
    public List<String> getFeatured4() { return featured4; }
    public List<String> getPool() { return pool; }
    public List<String> getDescription() { return description; }
    public Rules getRules() { return rules; }
    public void setRules(Rules rules) { this.rules = rules.clamp(); }

    /** Running now: enabled and inside its dates. */
    public boolean isActive(LocalDateTime now) {
        if (!enabled) return false;
        if (starts != null && now.isBefore(starts)) return false;
        return ends == null || now.isBefore(ends);
    }

    /** The rewards split the way the engine needs them. */
    public Contents contents(RewardCatalog catalog) {
        List<GachaReward> f5 = filter(catalog.resolve(featured5), 5);
        List<GachaReward> f4 = filter(catalog.resolve(featured4), 4);
        List<GachaReward> all = catalog.resolve(pool);
        List<GachaReward> o5 = new ArrayList<>(), o4 = new ArrayList<>(), three = new ArrayList<>();
        for (GachaReward r : all) {
            if (f5.contains(r) || f4.contains(r)) continue;
            switch (r.getStars()) {
                case 5 -> o5.add(r);
                case 4 -> o4.add(r);
                default -> three.add(r);
            }
        }
        return new Contents(f5, o5, f4, o4, three);
    }

    private static List<GachaReward> filter(List<GachaReward> list, int stars) {
        list.removeIf(r -> r.getStars() != stars);
        return list;
    }

    public record Contents(List<GachaReward> featured5, List<GachaReward> other5, List<GachaReward> featured4,
                           List<GachaReward> other4, List<GachaReward> three) {
        public Pool pool() {
            return new Pool(featured5.size(), other5.size(), featured4.size(), other4.size(), three.size());
        }

        public int size() {
            return featured5.size() + other5.size() + featured4.size() + other4.size() + three.size();
        }
    }

    // --- banners.yml ----------------------------------------------------------------
    public void save(ConfigurationSection s) {
        s.set("name", name);
        s.set("type", type.name().toLowerCase(Locale.ROOT));
        s.set("pity-group", pityGroup);
        s.set("cost", cost);
        s.set("starts", starts == null ? null : starts.toString());
        s.set("ends", ends == null ? null : ends.toString());
        s.set("enabled", enabled);
        s.set("art", art);
        s.set("order", order);
        s.set("animation", animation);
        s.set("particles", particles);
        s.set("particle-color", particleColor);
        s.set("description", description.isEmpty() ? null : new ArrayList<>(description));
        s.set("featured-5", new ArrayList<>(featured5));
        s.set("featured-4", new ArrayList<>(featured4));
        s.set("pool", new ArrayList<>(pool));
        ConfigurationSection r = s.createSection("odds");
        r.set("rate-5", rules.rate5);
        r.set("rate-4", rules.rate4);
        r.set("soft-pity-5", rules.softPity5);
        r.set("hard-pity-5", rules.hardPity5);
        r.set("soft-step-5", rules.softStep5);
        r.set("soft-pity-4", rules.softPity4);
        r.set("soft-step-4", rules.softStep4);
        r.set("hard-pity-4", rules.hardPity4);
        r.set("featured-chance-5", rules.featured5);
        r.set("featured-chance-4", rules.featured4);
        r.set("guarantee", rules.guarantee);
    }

    public static Banner load(String id, ConfigurationSection s) {
        Banner b = new Banner(id);
        b.name = s.getString("name");
        b.type = "limited".equalsIgnoreCase(s.getString("type")) ? Type.LIMITED : Type.STANDARD;
        b.setPityGroup(s.getString("pity-group"));
        b.setCost(s.getInt("cost", 160));
        b.starts = time(s.getString("starts"));
        b.ends = time(s.getString("ends"));
        b.enabled = s.getBoolean("enabled", true);
        b.setArt(s.getString("art"));
        b.order = s.getInt("order", 0);
        b.setAnimation(s.getString("animation"));
        b.setParticles(s.getString("particles"));
        b.setParticleColor(s.getString("particle-color"));
        b.description.addAll(s.getStringList("description"));
        lower(s.getStringList("featured-5"), b.featured5);
        lower(s.getStringList("featured-4"), b.featured4);
        lower(s.getStringList("pool"), b.pool);
        Rules r = new Rules();
        ConfigurationSection o = s.getConfigurationSection("odds");
        if (o != null) {
            r.rate5 = o.getDouble("rate-5", r.rate5);
            r.rate4 = o.getDouble("rate-4", r.rate4);
            r.softPity5 = o.getInt("soft-pity-5", r.softPity5);
            r.hardPity5 = o.getInt("hard-pity-5", r.hardPity5);
            r.softStep5 = o.getDouble("soft-step-5", r.softStep5);
            r.softPity4 = o.getInt("soft-pity-4", r.softPity4);
            r.softStep4 = o.getDouble("soft-step-4", r.softStep4);
            r.hardPity4 = o.getInt("hard-pity-4", r.hardPity4);
            r.featured5 = o.getDouble("featured-chance-5", r.featured5);
            r.featured4 = o.getDouble("featured-chance-4", r.featured4);
            r.guarantee = o.getBoolean("guarantee", r.guarantee);
        }
        b.setRules(r);
        return b;
    }

    private static void lower(List<String> from, List<String> to) {
        for (String v : from) if (v != null && !v.isBlank()) to.add(v.trim().toLowerCase(Locale.ROOT));
    }

    /** Accepts "2026-12-22T18:00", "2026-12-22 18:00" or "2026-12-22". */
    public static LocalDateTime time(String text) {
        if (text == null || text.isBlank()) return null;
        String t = text.trim().replace(' ', 'T');
        try {
            if (t.length() == 10) return LocalDateTime.parse(t + "T00:00");
            return LocalDateTime.parse(t);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
