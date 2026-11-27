package net.snowysmp.weapons;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Temporary blocks that always restore whatever was there before. */
public final class TempBlocks {
    private TempBlocks() {}

    private record Key(UUID world, int x, int y, int z) {}
    private static final class Entry {
        final Block block; final BlockData original; long expire;
        Entry(Block b, BlockData o, long e) { block = b; original = o; expire = e; }
    }
    private static final Map<Key, Entry> MAP = new HashMap<>();

    private static Key key(Block b) { return new Key(b.getWorld().getUID(), b.getX(), b.getY(), b.getZ()); }

    public static void start(Plugin pl) {
        Bukkit.getScheduler().runTaskTimer(pl, () -> {
            long now = Bukkit.getCurrentTick();
            Iterator<Map.Entry<Key, Entry>> it = MAP.entrySet().iterator();
            while (it.hasNext()) {
                Entry e = it.next().getValue();
                if (e.expire <= now) {
                    e.block.setBlockData(e.original, false);
                    it.remove();
                }
            }
        }, 20L, 4L);
    }

    public static boolean canReplace(Block b) {
        Material t = b.getType();
        if (t == Material.LAVA) return false;
        return t.isAir() || t == Material.WATER || b.isReplaceable();
    }

    public static boolean isTemp(Block b) { return MAP.containsKey(key(b)); }

    public static boolean set(Block b, Material m, int ticks) {
        long exp = Bukkit.getCurrentTick() + ticks;
        Entry e = MAP.get(key(b));
        if (e != null) { e.expire = Math.max(e.expire, exp); return true; }
        if (!canReplace(b)) return false;
        MAP.put(key(b), new Entry(b, b.getBlockData(), exp));
        b.setType(m, false);
        return true;
    }

    public static void restoreAll() {
        for (Entry e : MAP.values()) e.block.setBlockData(e.original, false);
        MAP.clear();
    }
}
