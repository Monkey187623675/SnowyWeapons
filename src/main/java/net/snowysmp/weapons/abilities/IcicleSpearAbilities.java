package net.snowysmp.weapons.abilities;

import org.bukkit.*;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class IcicleSpearAbilities implements WeaponAbilities {
    private final Random rnd = new Random();

    @Override
    public boolean cast(int slot, Ctx c) {
        return switch (slot) {
            case 1 -> thrust(c);
            case 2 -> icicleThrow(c);
            case 3 -> vault(c);
            default -> volley(c);
        };
    }

    // Ability 1: long-reach piercing thrust
    private boolean thrust(Ctx c) {
        Player p = c.p;
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection();
        double len = c.range(5.5);
        Location start = eye.clone().subtract(0, 0.3, 0);
        Fx.beam(start, start.clone().add(d.clone().multiply(len)), Particle.END_ROD, 0.2);
        Fx.beam(start, start.clone().add(d.clone().multiply(len)), Particle.CRIT, 0.5);
        for (LivingEntity t : Fx.line(p, start, d, len, 1.1)) {
            Fx.hurt(p, t, c.dmg(8));
            Fx.slow(t, 40, 0);
            Fx.freeze(t, 30);
        }
        p.setVelocity(Fx.flat(d).multiply(0.4).setY(Math.max(0, p.getVelocity().getY())));
        Fx.sound(p.getLocation(), "minecraft:entity.player.attack.knockback", 1f, 1.4f);
        return true;
    }

    // Ability 2: piercing thrown icicle
    private boolean icicleThrow(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location cur = p.getEyeLocation().subtract(0, 0.2, 0);
        Vector d = cur.getDirection();
        Set<UUID> hit = new HashSet<>();
        int max = (int) (c.range(28) / 1.8);
        Fx.sound(p.getLocation(), "minecraft:item.trident.throw", 1f, 1.5f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (t > max) { cancel(); return; }
                for (int s = 0; s < 3; s++) {
                    cur.add(d.clone().multiply(0.6));
                    if (!cur.getBlock().isPassable()) {
                        cancel();
                        Fx.iceBurst(cur, 20);
                        Fx.sound(cur, "minecraft:block.glass.break", 1f, 1.5f);
                        return;
                    }
                    w.spawnParticle(Particle.END_ROD, cur, 2, 0.03, 0.03, 0.03, 0);
                    w.spawnParticle(Particle.SNOWFLAKE, cur, 1, 0.1, 0.1, 0.1, 0);
                    for (LivingEntity e : Fx.near(p, cur, 1.3)) {
                        if (!hit.add(e.getUniqueId())) continue;
                        Fx.hurt(p, e, c.dmg(7));
                        Fx.slow(e, 60, 1);
                        Fx.freeze(e, 40);
                        Fx.iceBurst(e.getLocation().add(0, 1, 0), 14);
                    }
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    // Ability 3: leap backwards, leaving ice spikes where you stood
    private boolean vault(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location o = p.getLocation();
        Vector d = Fx.flat(p.getEyeLocation().getDirection());
        double r = c.range(3.5);
        p.setVelocity(d.clone().multiply(-1.0).setY(0.85));
        Fx.noFall(p, 100);
        for (int ring = 1; ring <= 3; ring++) {
            for (int i = 0; i < 14; i++) {
                double a = 2 * Math.PI * i / 14;
                Location l = o.clone().add(Math.cos(a) * ring, 0, Math.sin(a) * ring);
                w.spawnParticle(Particle.BLOCK, l, 4, 0.1, 0.6, 0.1, 0, Material.PACKED_ICE.createBlockData());
                w.spawnParticle(Particle.END_ROD, l, 1, 0, 0.8, 0, 0.02);
            }
        }
        for (LivingEntity e : Fx.near(p, o, r)) {
            Fx.hurt(p, e, c.dmg(5));
            Fx.slow(e, 40, 2);
            e.setVelocity(new Vector(0, 0.6, 0));
        }
        Fx.sound(o, "minecraft:block.glass.break", 1f, 1.0f);
        Fx.sound(o, "minecraft:entity.player.hurt_freeze", 1f, 1.2f);
        return true;
    }

    // Ability 4: icicle rain on the target area
    private boolean volley(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        double reach = c.range(30);
        RayTraceResult rr = w.rayTraceBlocks(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true);
        Location center = rr != null
            ? rr.getHitPosition().toLocation(w)
            : eye.clone().add(eye.getDirection().multiply(reach));
        Location ground = Fx.ground(center.clone().add(0, 1, 0), 20);
        if (ground != null) center = ground;
        final Location target = center;
        double radius = c.range(5);
        Fx.sound(target, "minecraft:entity.ender_dragon.growl", 0.8f, 1.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t += 2;
                if (!p.isOnline() || t > 60) { cancel(); return; }
                Fx.ring(target.clone().add(0, 0.2, 0), radius, Particle.SNOWFLAKE, 30);
                for (int k = 0; k < 3; k++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    double rr2 = Math.sqrt(rnd.nextDouble()) * radius;
                    Location probe = target.clone().add(Math.cos(a) * rr2, 6, Math.sin(a) * rr2);
                    Location g = Fx.ground(probe, 14);
                    if (g != null) Fx.icicle(p, g, c.dmg(4), 1.6);
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 2L);
        return true;
    }
}
