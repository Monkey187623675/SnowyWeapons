package net.snowysmp.weapons.abilities;

import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.TempBlocks;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Whiteout Designator. Every strike: telegraphed warning -> impact -> blizzard zone.
 * Terrain changes use TempBlocks only (always restored). No knockback, freeze has an immunity window.
 */
public final class WhiteoutDesignatorAbilities implements WeaponAbilities {
    private static final Random R = new Random();
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> MARKED = new ConcurrentHashMap<>();      // Uplink: target lock expiry (tick)
    private static final Map<UUID, Long> FREEZE_IMMUNE = new ConcurrentHashMap<>();

    // ---------- Uplink passive helpers (used by CombatListener) ----------
    public static boolean isMarked(LivingEntity e) {
        Long until = MARKED.get(e.getUniqueId());
        return until != null && until > Bukkit.getCurrentTick();
    }

    public static void mark(LivingEntity e, int ticks) {
        MARKED.put(e.getUniqueId(), (long) Bukkit.getCurrentTick() + ticks);
        e.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, ticks, 0, false, false));
    }

    @Override
    public boolean cast(int slot, Ctx c) {
        Player p = c.p;
        if (Fx.pl().getConfig().getStringList("designator.disabled-worlds").contains(p.getWorld().getName())) {
            p.sendActionBar(ItemFactory.line("<red>The Designator can't be used in this world."));
            return false;
        }
        if (!ACTIVE.add(p.getUniqueId())) {
            p.sendActionBar(ItemFactory.line("<red>A strike is already incoming."));
            return false;
        }
        boolean ok;
        try {
            ok = switch (slot) {
                case 1 -> snowfall(c);
                case 2 -> coldFront(c);
                case 3 -> barrage(c);
                default -> orbitalBlizzard(c);
            };
        } catch (RuntimeException ex) {
            ACTIVE.remove(p.getUniqueId());
            throw ex;
        }
        if (!ok) ACTIVE.remove(p.getUniqueId());
        return ok;
    }

    private static void done(Player p, int afterTicks) {
        Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> ACTIVE.remove(p.getUniqueId()), afterTicks);
    }

    // =====================================================================
    // targeting
    // =====================================================================
    private static Location aim(Player p, double reach) {
        Location eye = p.getEyeLocation();
        World w = p.getWorld();
        RayTraceResult rr = w.rayTraceBlocks(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true);
        Location hit = rr != null ? rr.getHitPosition().toLocation(w) : eye.clone().add(eye.getDirection().multiply(reach));
        Location g = Fx.ground(hit.clone().add(0, 1.5, 0), 40);
        return g != null ? g : hit;
    }

    // =====================================================================
    // Ability 1: Snowfall Strike
    // =====================================================================
    private boolean snowfall(Ctx c) {
        Player p = c.p;
        Location target = aim(p, c.range(40));
        double r = c.range(5);
        int warn = 60;
        Fx.sound(p.getLocation(), "minecraft:block.beacon.activate", 1f, 1.8f);
        strike(c, target, r, warn, c.ticks(6), c.dmg(5), 14);
        done(p, warn + 4);
        return true;
    }

    // =====================================================================
    // Ability 2: Cold Front (drifting snow cloud)
    // =====================================================================
    private boolean coldFront(Ctx c) {
        Player p = c.p;
        Location start = aim(p, c.range(30));
        Vector dir = Fx.flat(p.getEyeLocation().getDirection());
        Location cur = start.clone();
        double r = c.range(4);
        int dur = 160;
        World w = p.getWorld();
        Fx.sound(start, "minecraft:entity.breeze.wind_burst", 1.2f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline() || t > dur || !Fx.advance(cur, dir, 0.12)) { finish(); return; }
                Location cloud = cur.clone().add(0, 5.5, 0);
                for (int k = 0; k < 4; k++) {
                    double a = R.nextDouble() * Math.PI * 2, d = Math.sqrt(R.nextDouble()) * r;
                    Fx.sp(w, Particle.CLOUD, cloud.clone().add(Math.cos(a) * d, R.nextDouble() * 0.8, Math.sin(a) * d), 1, 0, 0, 0, 0.005);
                }
                Vfx.ring(cur.clone().add(0, 0.1, 0), r, 28, t * 0.1, Vfx.ICE, Vfx.SNOW);
                for (int k = 0; k < 10; k++) {
                    double a = R.nextDouble() * Math.PI * 2, d = Math.sqrt(R.nextDouble()) * r;
                    Fx.sp(w, Particle.SNOWFLAKE, cur.clone().add(Math.cos(a) * d, 0.5 + R.nextDouble() * 4.5, Math.sin(a) * d), 1, 0, -0.1, 0, 0.02);
                }
                if (t % 6 == 0) {
                    Block b = cur.getBlock();
                    if (b.getType().isAir()) TempBlocks.set(b, Material.SNOW, 50);
                }
                if (t % 5 == 0) tick(c, cur, r, 0.5, 5);
                if (t % 20 == 0) Fx.sound(cur, "minecraft:entity.breeze.idle_air", 0.8f, 0.7f);
            }
            private void finish() { cancel(); done(p, 1); }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    // =====================================================================
    // Ability 3 (Tier III): Whiteout Barrage - line of 5 strikes
    // =====================================================================
    private boolean barrage(Ctx c) {
        Player p = c.p;
        Location start = aim(p, c.range(32));
        Vector dir = Fx.flat(p.getEyeLocation().getDirection());
        double r = c.range(3);
        Fx.sound(p.getLocation(), "minecraft:block.beacon.power_select", 1f, 1.6f);
        for (int i = 0; i < 5; i++) {
            Location t = start.clone().add(dir.clone().multiply(i * 4.5));
            Location g = Fx.ground(t.clone().add(0, 4, 0), 12);
            Location target = g != null ? g : t;
            final int ii = i;
            Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> strike(c, target, r, 40, c.ticks(4), c.dmg(3), 6), ii * 10L);
        }
        done(p, 4 * 10 + 44);
        return true;
    }

    // =====================================================================
    // Ability 4 (Tier V): Orbital Blizzard
    // =====================================================================
    private boolean orbitalBlizzard(Ctx c) {
        Player p = c.p;
        Location target = aim(p, c.range(45));
        double r = c.range(15);
        int warn = 100;
        String msg = "<red><bold>ORBITAL BLIZZARD incoming at " + target.getBlockX() + " " + target.getBlockY() + " " + target.getBlockZ()
            + " <gray>(5s, radius " + (int) r + ")";
        for (Player o : target.getWorld().getPlayers())
            if (o.getLocation().distanceSquared(target) <= 80 * 80) {
                o.sendMessage(ItemFactory.line(msg));
                o.playSound(o.getLocation(), "minecraft:block.beacon.activate", 1f, 0.6f);
            }
        strike(c, target, r, warn, 240, c.dmg(10), 60);
        done(p, warn + 4);
        return true;
    }

    // =====================================================================
    // core: telegraph -> impact -> whiteout zone
    // =====================================================================
    private void strike(Ctx c, Location target, double r, int warnTicks, int zoneTicks, double impactDmg, int snowBlocksPerTick) {
        Player p = c.p;
        World w = target.getWorld();
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t += 2;
                if (!p.isOnline()) { cancel(); return; }
                double f = Math.min(1.0, t / (double) warnTicks);
                Vfx.circle(target, r * (0.35 + 0.65 * f), t * 0.08);
                Vfx.ring(target.clone().add(0, 0.12, 0), r, (int) (r * 6) + 12, 0, Vfx.CYAN, Vfx.SNOW);
                for (double y = 0; y < 30; y += 1.2) {
                    Vfx.dot(target.clone().add(0, y, 0), Vfx.SNOW, Vfx.CYAN);
                    if (y < 30 * f) Fx.sp(w, Particle.END_ROD, target.clone().add(0, y, 0), 1, 0.15 * (1 - f), 0, 0.15 * (1 - f), 0);
                }
                if (t % 20 == 0) Fx.sound(target, "minecraft:block.note_block.chime", 1.2f, 0.6f + (float) f * 1.4f);
                if (t >= warnTicks) { cancel(); impact(c, target, r, zoneTicks, impactDmg, snowBlocksPerTick); }
            }
        }.runTaskTimer(Fx.pl(), 0L, 2L);
    }

    private void impact(Ctx c, Location target, double r, int zoneTicks, double dmg, int snowBlocksPerTick) {
        Player p = c.p;
        World w = target.getWorld();
        Fx.sound(target, "minecraft:entity.generic.explode", 1.2f, 1.5f);
        Fx.sound(target, "minecraft:block.glass.break", 1.5f, 0.5f);
        for (double y = 0; y < 34; y += 0.6) Fx.sp(w, Particle.END_ROD, target.clone().add(0, y, 0), 2, 0.2, 0, 0.2, 0.02);
        Fx.sp(w, Particle.FIREWORK, target.clone().add(0, 1, 0), 60, r * 0.25, 0.8, r * 0.25, 0.12);
        Vfx.shockwave(target, r, 8);
        Vfx.sphereDust(target.clone().add(0, 1, 0), Math.min(4, r * 0.5), 60, Vfx.SNOW, Vfx.ICE);
        for (LivingEntity e : Fx.near(p, target, r * 0.6)) {
            hurtNoKb(p, e, dmg);
            addFrost(e, 40);
        }
        placeSnow(target, r, zoneTicks, snowBlocksPerTick);
        zone(c, target, r, zoneTicks);
    }

    /** The blizzard: frost build-up, freeze at full stacks (with immunity afterwards), tiny damage over time. */
    private void zone(Ctx c, Location center, double r, int ticks) {
        Player p = c.p;
        World w = center.getWorld();
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t += 2;
                if (!p.isOnline() || t > ticks) { cancel(); return; }
                int dens = (int) Math.min(40, 8 + r * 2);
                for (int k = 0; k < dens; k++) {
                    double a = R.nextDouble() * Math.PI * 2, d = Math.sqrt(R.nextDouble()) * r;
                    Location l = center.clone().add(Math.cos(a) * d, 1 + R.nextDouble() * 6, Math.sin(a) * d);
                    Fx.sp(w, Particle.SNOWFLAKE, l, 1, 0, -0.3, 0, 0.05);
                    if (k % 4 == 0) Fx.sp(w, Particle.WHITE_ASH, l, 1, 0.1, 0.1, 0.1, 0.02);
                }
                if (t % 6 == 0) Vfx.ring(center.clone().add(0, 0.2, 0), r * (0.5 + 0.5 * ((t % 40) / 40.0)), (int) (r * 5) + 10, t * 0.1, Vfx.ICE, Vfx.SNOW);
                if (t % 10 == 0) tick(c, center, r, 1.0, 10);
                if (t % 40 == 0) Fx.sound(center, "minecraft:entity.breeze.idle_air", 1f, 0.5f);
            }
        }.runTaskTimer(Fx.pl(), 0L, 2L);
    }

    /** One application of the zone effect to everyone inside. */
    private void tick(Ctx c, Location center, double r, double dot, int frostAdd) {
        Player p = c.p;
        long now = Bukkit.getCurrentTick();
        for (LivingEntity e : Fx.near(p, center, r)) {
            hurtNoKb(p, e, c.dmg(dot));
            Long imm = FREEZE_IMMUNE.get(e.getUniqueId());
            if (imm != null && imm > now) continue;
            addFrost(e, frostAdd * 2);
            if (e.getFreezeTicks() >= e.getMaxFreezeTicks()) {
                Fx.freezeLock(e, 30);                                    // 1.5s frozen solid
                FREEZE_IMMUNE.put(e.getUniqueId(), now + 30 + 100);      // then 5s immune: no stunlock
                e.setFreezeTicks(0);
                Fx.iceBurst(e.getLocation().add(0, 1, 0), 30);
                Fx.sound(e.getLocation(), "minecraft:block.glass.place", 1f, 0.6f);
            }
        }
    }

    private static void addFrost(LivingEntity e, int add) {
        e.setFreezeTicks(Math.min(e.getMaxFreezeTicks(), e.getFreezeTicks() + add));
    }

    /** Damage without knockback: damage() applies a push, so restore the velocity afterwards. */
    private static void hurtNoKb(Player src, LivingEntity e, double amount) {
        Vector v = e.getVelocity().clone();
        Fx.hurt(src, e, amount);
        e.setVelocity(v);
    }

    // =====================================================================
    // terrain: snow layers + ice over water, all temporary, melting from the outside in
    // =====================================================================
    private void placeSnow(Location center, double r, int zoneTicks, int perTick) {
        World w = center.getWorld();
        int cx = center.getBlockX(), cz = center.getBlockZ(), cy = center.getBlockY();
        int ri = (int) Math.ceil(r);
        int melt = Math.max(20, zoneTicks / 4);
        new BukkitRunnable() {
            int dx = -ri, dz = -ri, placed = 0, budget = 0;
            @Override public void run() {
                budget = 0;
                while (budget < Math.max(1, perTick) * 4) {
                    if (dx > ri) { cancel(); return; }
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= r) {
                        Block top = surface(w, cx + dx, cy, cz + dz);
                        if (top != null && placed < 1400) {
                            int life = (int) (zoneTicks + 20 - melt * (d / r));   // outer blocks melt first
                            Block above = top.getRelative(0, 1, 0);
                            if (top.getType() == Material.WATER) {
                                if (above.getType().isAir() && TempBlocks.set(top, Material.ICE, life)) placed++;
                            } else if (above.getType().isAir() && top.getType().isSolid()
                                && top.getType() != Material.SNOW && !top.getType().name().endsWith("_SLAB")) {
                                if (TempBlocks.set(above, Material.SNOW, life)) placed++;
                            }
                            budget++;
                        }
                    }
                    if (++dz > ri) { dz = -ri; dx++; }
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
    }

    private static Block surface(World w, int x, int y, int z) {
        for (int yy = y + 4; yy >= y - 6; yy--) {
            Block b = w.getBlockAt(x, yy, z);
            Material m = b.getType();
            if (m.isAir() || m == Material.SNOW || b.isPassable() && m != Material.WATER) continue;
            if (m == Material.LAVA || m == Material.CHEST || m == Material.TRAPPED_CHEST || m == Material.SPAWNER) return null;
            return b;
        }
        return null;
    }
}
