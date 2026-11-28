package net.snowysmp.weapons.abilities;

import net.snowysmp.weapons.SnowyWeapons;
import org.bukkit.*;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Shared helpers for abilities: targeting, damage, movement, particles. */
public final class Fx {
    private Fx() {}

    /** True while one of our abilities is dealing damage, so passives/melee bonuses are skipped. */
    public static volatile boolean inAbility = false;
    public static final Set<UUID> NOFALL = ConcurrentHashMap.newKeySet();

    public static SnowyWeapons pl() { return SnowyWeapons.get(); }

    public static void sound(Location l, String key, float vol, float pitch) {
        l.getWorld().playSound(l, key, vol, pitch);
    }

    public static boolean valid(Player src, Entity e) {
        if (!(e instanceof LivingEntity le) || e.equals(src) || e instanceof ArmorStand || le.isDead()) return false;
        if (e instanceof Player pl) {
            GameMode g = pl.getGameMode();
            if (g != GameMode.SURVIVAL && g != GameMode.ADVENTURE) return false;
        }
        return true;
    }

    public static List<LivingEntity> near(Player src, Location c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : c.getWorld().getNearbyEntities(c, r, r, r)) {
            if (valid(src, e) && e.getLocation().add(0, e.getHeight() / 2, 0).distanceSquared(c) <= (r + 0.6) * (r + 0.6))
                out.add((LivingEntity) e);
        }
        return out;
    }

    public static List<LivingEntity> cone(Player p, double range, double halfAngleDeg) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : near(p, eye, range)) {
            Vector to = e.getLocation().add(0, e.getHeight() / 2, 0).toVector().subtract(eye.toVector());
            if (to.lengthSquared() < 0.01) { out.add(e); continue; }
            if (Math.toDegrees(dir.angle(to)) <= halfAngleDeg) out.add(e);
        }
        return out;
    }

    public static List<LivingEntity> line(Player p, Location start, Vector dir, double len, double width) {
        Set<LivingEntity> out = new LinkedHashSet<>();
        Vector d = dir.clone().normalize();
        for (double i = 0; i <= len; i += 0.5) {
            Location pos = start.clone().add(d.clone().multiply(i));
            out.addAll(near(p, pos, width));
        }
        return new ArrayList<>(out);
    }

    public static LivingEntity target(Player p, double range) {
        Location eye = p.getEyeLocation();
        RayTraceResult r = p.getWorld().rayTraceEntities(eye, eye.getDirection(), range, 1.0, en -> valid(p, en));
        if (r != null && r.getHitEntity() instanceof LivingEntity le) return le;
        return null;
    }

    public static void hurt(Player src, LivingEntity t, double amount) {
        inAbility = true;
        try {
            t.setNoDamageTicks(0);
            t.damage(amount, src);
        } finally {
            inAbility = false;
        }
    }

    public static void slow(LivingEntity t, int ticks, int amp) {
        t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, amp, false, true));
    }

    public static void freeze(LivingEntity t, int addTicks) {
        t.setFreezeTicks(Math.min(t.getMaxFreezeTicks(), t.getFreezeTicks() + addTicks));
    }

    // ---- rooting (NO jump-boost trick: amplifier 128 launches entities sky-high on modern versions) ----
    private static final Map<UUID, Long> LOCK = new ConcurrentHashMap<>();

    /** Slowness + frost visuals + velocity lock. */
    public static void root(LivingEntity t, int ticks) {
        t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, 6, false, true));
        t.setFreezeTicks(t.getMaxFreezeTicks());
        lock(t, ticks);
    }

    /** Frost visuals + velocity lock, no potion effects. */
    public static void freezeLock(LivingEntity t, int ticks) {
        t.setFreezeTicks(t.getMaxFreezeTicks());
        lock(t, ticks);
    }

    private static void lock(LivingEntity t, int ticks) {
        long now = Bukkit.getCurrentTick();
        Long prev = LOCK.get(t.getUniqueId());
        long until = Math.max(now + ticks, prev == null ? 0L : prev);
        LOCK.put(t.getUniqueId(), until);
        if (prev != null && prev > now) return;   // a lock task is already running for this entity
        new BukkitRunnable() {
            @Override public void run() {
                long end = LOCK.getOrDefault(t.getUniqueId(), 0L);
                if (t.isDead() || !t.isValid() || Bukkit.getCurrentTick() >= end) {
                    LOCK.remove(t.getUniqueId());
                    cancel();
                    return;
                }
                Vector v = t.getVelocity();
                t.setVelocity(new Vector(0, Math.min(v.getY(), 0.0), 0));
            }
        }.runTaskTimer(pl(), 0L, 1L);
    }

    // ---- particle density ----
    public static volatile double mult = 1.5;

    public static void loadConfig() {
        mult = Math.max(0.0, Math.min(4.0, pl().getConfig().getDouble("effects.particle-multiplier", 1.5)));
    }

    private static int scaled(int c) {
        if (c <= 0) return c;
        if (mult <= 0) return 0;
        return Math.min(600, Math.max(1, (int) Math.round(c * mult)));
    }

    public static void sp(World w, Particle p, Location l, int c, double ox, double oy, double oz, double ex) {
        int k = scaled(c);
        if (k <= 0 && c > 0) return;
        w.spawnParticle(p, l, k, ox, oy, oz, ex);
    }

    public static <T> void sp(World w, Particle p, Location l, int c, double ox, double oy, double oz, double ex, T data) {
        int k = scaled(c);
        if (k <= 0 && c > 0) return;
        w.spawnParticle(p, l, k, ox, oy, oz, ex, data);
    }

    public static void sp(World w, Particle p, double x, double y, double z, int c, double ox, double oy, double oz, double ex) {
        int k = scaled(c);
        if (k <= 0 && c > 0) return;
        w.spawnParticle(p, x, y, z, k, ox, oy, oz, ex);
    }

    public static void noFall(Player p, int ticks) {
        NOFALL.add(p.getUniqueId());
        Bukkit.getScheduler().runTaskLater(pl(), () -> NOFALL.remove(p.getUniqueId()), ticks);
    }

    public static Vector flat(Vector v) {
        Vector f = new Vector(v.getX(), 0, v.getZ());
        if (f.lengthSquared() < 1.0E-4) return new Vector(0, 0, 1);
        return f.normalize();
    }

    public static Vector side(Vector dir) {
        return new Vector(-dir.getZ(), 0, dir.getX()).normalize();
    }

    /** Moves cur along dir by step, following terrain. Returns false if blocked. */
    public static boolean advance(Location cur, Vector dir, double step) {
        Location n = cur.clone().add(dir.clone().multiply(step));
        if (!n.getBlock().isPassable()) {
            Location up = n.clone().add(0, 1, 0);
            if (up.getBlock().isPassable() && up.clone().add(0, 1, 0).getBlock().isPassable()) n = up;
            else return false;
        } else if (n.clone().subtract(0, 1, 0).getBlock().isPassable() && !n.clone().subtract(0, 2, 0).getBlock().isPassable()) {
            n.subtract(0, 1, 0);
        }
        cur.setX(n.getX()); cur.setY(n.getY()); cur.setZ(n.getZ());
        return true;
    }

    /** First solid-surface location at or below l (within max blocks), or null. */
    public static Location ground(Location l, int max) {
        Location c = l.clone();
        for (int i = 0; i < max; i++) {
            if (!c.getBlock().isPassable()) { c.setY(c.getBlockY() + 1); return c; }
            c.subtract(0, 1, 0);
        }
        return null;
    }

    // ---------- particles ----------
    public static void ring(Location c, double r, Particle p, int pts) {
        for (int i = 0; i < pts; i++) {
            double a = 2 * Math.PI * i / pts;
            Fx.sp(c.getWorld(), p, c.getX() + Math.cos(a) * r, c.getY(), c.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void beam(Location a, Location b, Particle p, double step) {
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 0.01) return;
        d.normalize();
        for (double i = 0; i <= len; i += step)
            Fx.sp(a.getWorld(), p, a.clone().add(d.clone().multiply(i)), 1, 0, 0, 0, 0);
    }

    public static void dust(Location l, int rgb, float size, int n, double spread) {
        Fx.sp(l.getWorld(), Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(Color.fromRGB(rgb), size));
    }

    public static void iceBurst(Location l, int n) {
        World w = l.getWorld();
        Fx.sp(w, Particle.BLOCK, l, n, 0.6, 0.6, 0.6, 0, Material.ICE.createBlockData());
        Fx.sp(w, Particle.SNOWFLAKE, l, n / 2, 0.6, 0.6, 0.6, 0.08);
    }

    /** A falling icicle that lands on ground and hurts entities around it. */
    public static void icicle(Player src, Location ground, double dmg, double radius) {
        World w = ground.getWorld();
        double top = ground.getY() + 12;
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                double y = top - t * 2.4;
                if (y <= ground.getY()) {
                    cancel();
                    iceBurst(ground, 24);
                    sound(ground, "minecraft:block.glass.break", 0.7f, 1.4f);
                    for (LivingEntity e : near(src, ground, radius)) hurt(src, e, dmg);
                    return;
                }
                Location l = new Location(w, ground.getX(), y, ground.getZ());
                Fx.sp(w, Particle.END_ROD, l, 2, 0.05, 0.4, 0.05, 0);
                Fx.sp(w, Particle.BLOCK, l, 3, 0.1, 0.5, 0.1, 0, Material.PACKED_ICE.createBlockData());
            }
        }.runTaskTimer(pl(), 0L, 1L);
    }
}
