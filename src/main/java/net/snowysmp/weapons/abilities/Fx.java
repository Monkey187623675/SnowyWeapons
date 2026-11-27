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

    public static void root(LivingEntity t, int ticks) {
        t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, 6, false, true));
        t.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, ticks, 128, false, false));
        t.setFreezeTicks(t.getMaxFreezeTicks());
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
            c.getWorld().spawnParticle(p, c.getX() + Math.cos(a) * r, c.getY(), c.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void beam(Location a, Location b, Particle p, double step) {
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 0.01) return;
        d.normalize();
        for (double i = 0; i <= len; i += step)
            a.getWorld().spawnParticle(p, a.clone().add(d.clone().multiply(i)), 1, 0, 0, 0, 0);
    }

    public static void dust(Location l, int rgb, float size, int n, double spread) {
        l.getWorld().spawnParticle(Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(Color.fromRGB(rgb), size));
    }

    public static void iceBurst(Location l, int n) {
        World w = l.getWorld();
        w.spawnParticle(Particle.BLOCK, l, n, 0.6, 0.6, 0.6, 0, Material.ICE.createBlockData());
        w.spawnParticle(Particle.SNOWFLAKE, l, n / 2, 0.6, 0.6, 0.6, 0.08);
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
                w.spawnParticle(Particle.END_ROD, l, 2, 0.05, 0.4, 0.05, 0);
                w.spawnParticle(Particle.BLOCK, l, 3, 0.1, 0.5, 0.1, 0, Material.PACKED_ICE.createBlockData());
            }
        }.runTaskTimer(pl(), 0L, 1L);
    }
}
