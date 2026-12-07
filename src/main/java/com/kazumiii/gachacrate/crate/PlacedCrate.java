package com.kazumiii.gachacrate.crate;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * A block in the world that works as a crate for one banner.
 *
 * @param id     short name, e.g. "spawn-dawnfire"
 * @param banner the banner it pulls from
 */
public record PlacedCrate(String id, String world, int x, int y, int z, String banner) {

    public World getWorld() {
        return Bukkit.getWorld(world);
    }

    public boolean isLoaded() {
        World w = getWorld();
        return w != null && w.isChunkLoaded(x >> 4, z >> 4);
    }

    /** Top-center of the block, where the altar effects start. Null if the world is gone. */
    public Location top() {
        World w = getWorld();
        return w == null ? null : new Location(w, x + 0.5, y + 1.0, z + 0.5);
    }

    public Location center() {
        World w = getWorld();
        return w == null ? null : new Location(w, x + 0.5, y + 0.5, z + 0.5);
    }

    public boolean is(Block b) {
        return b != null && b.getX() == x && b.getY() == y && b.getZ() == z && b.getWorld().getName().equals(world);
    }

    public String key() {
        return world + ":" + x + ":" + y + ":" + z;
    }

    public static String key(Block b) {
        return b.getWorld().getName() + ":" + b.getX() + ":" + b.getY() + ":" + b.getZ();
    }

    public PlacedCrate withBanner(String banner) {
        return new PlacedCrate(id, world, x, y, z, banner);
    }
}
