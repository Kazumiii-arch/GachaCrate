package com.kazumiii.gachacrate.profile;

import com.kazumiii.gachacrate.gacha.engine.PityState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A player's gacha data: gems, pity per group, pull history and totals. */
public class Profile {

    private final UUID uuid;
    private String name;
    private long gems;
    private long gemsSpent;
    private final Map<String, PityState> pity = new HashMap<>();
    private final List<PullRecord> history = new ArrayList<>();   // newest first
    private final Map<Integer, Long> starCounts = new HashMap<>();
    private String lastDailyClaim;   // yyyy-MM-dd
    private boolean dirty;

    public Profile(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public long getGems() { return gems; }
    public void setGems(long gems) { this.gems = Math.max(0, gems); dirty = true; }
    public void addGems(long amount) { setGems(gems + amount); }
    public long getGemsSpent() { return gemsSpent; }
    public void addGemsSpent(long amount) { gemsSpent += amount; dirty = true; }

    /** Pity for a group, created when first used. */
    public PityState pity(String group) {
        return pity.computeIfAbsent(group, g -> new PityState());
    }

    public Map<String, PityState> allPity() { return pity; }

    public List<PullRecord> getHistory() { return history; }

    public void addPull(PullRecord record, int keep) {
        history.add(0, record);
        while (history.size() > keep) history.remove(history.size() - 1);
        starCounts.merge(record.stars(), 1L, Long::sum);
        dirty = true;
    }

    public long getStarCount(int stars) { return starCounts.getOrDefault(stars, 0L); }
    public Map<Integer, Long> starCounts() { return starCounts; }

    public long getTotalPulls() {
        long total = 0;
        for (long n : starCounts.values()) total += n;
        return total;
    }

    public String getLastDailyClaim() { return lastDailyClaim; }
    public void setLastDailyClaim(String day) { this.lastDailyClaim = day; dirty = true; }

    public boolean isDirty() { return dirty; }
    public void setDirty(boolean dirty) { this.dirty = dirty; }
    public void markDirty() { this.dirty = true; }
}
