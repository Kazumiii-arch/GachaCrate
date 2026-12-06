package com.kazumiii.gachacrate.profile;

/**
 * One pull in a player's history.
 *
 * @param time     epoch milliseconds
 * @param banner   banner id
 * @param reward   reward id
 * @param name     reward name when it was pulled (plain text, in case the reward is deleted later)
 * @param stars    3, 4 or 5
 * @param featured it was a featured (rate-up) reward
 * @param pity     pulls since the previous 5-star when it happened
 */
public record PullRecord(long time, String banner, String reward, String name, int stars, boolean featured, int pity) {

    public String serialize() {
        return time + "|" + banner + "|" + reward + "|" + stars + "|" + (featured ? 1 : 0) + "|" + pity + "|" + name.replace("|", "/");
    }

    public static PullRecord parse(String line) {
        String[] p = line.split("\\|", 7);
        if (p.length < 7) return null;
        try {
            return new PullRecord(Long.parseLong(p[0]), p[1], p[2], p[6], Integer.parseInt(p[3]), "1".equals(p[4]), Integer.parseInt(p[5]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
