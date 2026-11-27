package net.snowysmp.weapons.abilities;

import org.bukkit.*;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

public final class BlizzardBladeAbilities implements WeaponAbilities {
    private final Random rnd = new Random();

    @Override
    public boolean cast(int slot, Ctx c) {
        return switch (slot) {
            case 1 -> gale(c);
            case 2 -> phantom(c);
            case 3 -> tornado(c);
            default -> wrath(c);
        };
    }

    // Ability 1: three piercing wind crescents
    private boolean gale(Ctx c) {
        Player p = c.p;
        Location eye = p.getEyeLocation();
        Vector base = eye.getDirection();
        Fx.sound(p.getLocation(), "minecraft:entity.breeze.shoot", 1f, 1.3f);
        for (int i = -1; i <= 1; i++) {
            Vector d = base.clone().rotateAroundY(Math.toRadians(i * 18)).normalize();
            crescent(c, eye.clone().subtract(0, 0.3, 0), d);
        }
        return true;
    }

    private void crescent(Ctx c, Location start, Vector d) {
        Player p = c.p;
        World w = p.getWorld();
        Set<UUID> hit = new HashSet<>();
        Location cur = start.clone();
        int max = (int) (c.range(18) / 1.2);
        Vector side = Fx.side(d);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                cur.add(d.clone().multiply(1.2));
                if (t > max || !cur.getBlock().isPassable()) { cancel(); return; }
                for (double s = -1.6; s <= 1.6; s += 0.4) {
                    double curve = Math.abs(s) * 0.5;
                    Location l = cur.clone().add(side.clone().multiply(s)).subtract(d.clone().multiply(curve));
                    w.spawnParticle(Particle.SNOWFLAKE, l, 1, 0, 0, 0, 0);
                    if (Math.abs(s) < 0.5) w.spawnParticle(Particle.END_ROD, l, 1, 0, 0, 0, 0);
                }
                w.spawnParticle(Particle.CLOUD, cur, 3, 0.4, 0.3, 0.4, 0.01);
                for (LivingEntity e : Fx.near(p, cur, 1.8)) {
                    if (!hit.add(e.getUniqueId())) continue;
                    Fx.hurt(p, e, c.dmg(6));
                    Fx.slow(e, 40, 1);
                    Fx.freeze(e, 30);
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
    }

    // Ability 2: blink through enemies, delayed slash on all of them
    private boolean phantom(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection();
        double dist = c.range(10);
        RayTraceResult rr = w.rayTraceBlocks(eye, d, dist, FluidCollisionMode.NEVER, true);
        double use = rr == null ? dist : Math.max(0, eye.distance(rr.getHitPosition().toLocation(w)) - 1.0);
        Location start = p.getLocation();
        Location dest = start.clone().add(d.clone().multiply(use));
        for (int i = 0; i < 8 && use > 0 && (!dest.getBlock().isPassable() || !dest.clone().add(0, 1, 0).getBlock().isPassable()); i++) {
            use = Math.max(0, use - 0.5);
            dest = start.clone().add(d.clone().multiply(use));
        }
        if (use < 1) { p.sendActionBar(net.snowysmp.weapons.ItemFactory.line("<red>No room to blink!")); return false; }
        List<LivingEntity> targets = Fx.line(p, start.clone().add(0, 1, 0), d, use, 1.6);
        Fx.beam(start.clone().add(0, 1, 0), dest.clone().add(0, 1, 0), Particle.END_ROD, 0.25);
        Fx.beam(start.clone().add(0, 1.3, 0), dest.clone().add(0, 1.3, 0), Particle.SNOWFLAKE, 0.3);
        dest.setYaw(start.getYaw());
        dest.setPitch(start.getPitch());
        p.teleport(dest);
        Fx.sound(dest, "minecraft:entity.enderman.teleport", 1f, 1.6f);
        Fx.noFall(p, 40);
        for (LivingEntity e : targets) e.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 14, 0, false, false));
        Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> {
            for (LivingEntity e : targets) {
                if (e.isDead()) continue;
                Location l = e.getLocation().add(0, e.getHeight() / 2, 0);
                w.spawnParticle(Particle.SWEEP_ATTACK, l, 3, 0.5, 0.4, 0.5, 0);
                w.spawnParticle(Particle.CRIT, l, 25, 0.4, 0.5, 0.4, 0.3);
                Fx.hurt(p, e, c.dmg(11));
                Fx.freeze(e, 60);
                Fx.sound(l, "minecraft:entity.player.attack.sweep", 1f, 0.6f);
            }
        }, 12L);
        return true;
    }

    // Ability 3: moving snow tornado that pulls and lifts enemies
    private boolean tornado(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Vector dir = Fx.flat(p.getEyeLocation().getDirection());
        Location cur = p.getLocation().add(dir.clone().multiply(3));
        int dur = 80;
        double radius = c.range(3.5);
        Fx.sound(cur, "minecraft:entity.breeze.wind_burst", 1.2f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (t > dur || !p.isOnline() || !Fx.advance(cur, dir, 0.45)) { cancel(); return; }
                for (double y = 0; y < 5; y += 0.25) {
                    double r = 0.5 + y * 0.45;
                    double a = t * 0.5 + y * 2.2;
                    Location l = cur.clone().add(Math.cos(a) * r, y, Math.sin(a) * r);
                    w.spawnParticle(Particle.SNOWFLAKE, l, 1, 0, 0, 0, 0);
                    if (((int) (y * 4)) % 2 == 0) w.spawnParticle(Particle.CLOUD, l, 1, 0, 0, 0, 0);
                }
                for (LivingEntity e : Fx.near(p, cur.clone().add(0, 2, 0), radius + 1.5)) {
                    Vector pull = cur.toVector().subtract(e.getLocation().toVector()).setY(0);
                    if (pull.lengthSquared() > 0.01) pull.normalize().multiply(0.25);
                    e.setVelocity(new Vector(pull.getX(), 0.35, pull.getZ()).add(e.getVelocity().multiply(0.3)));
                    if (t % 10 == 0) { Fx.hurt(p, e, c.dmg(3)); Fx.slow(e, 40, 1); }
                }
                if (t % 15 == 0) Fx.sound(cur, "minecraft:entity.breeze.idle_air", 1f, 0.7f);
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    // Ability 4: big storm with frost lightning, ends in a shatter slam
    private boolean wrath(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        double r = c.range(10);
        int dur = 160;
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, dur, 2, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, dur, 1, false, true));
        Fx.sound(p.getLocation(), "minecraft:entity.ender_dragon.growl", 1.2f, 1.4f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (!p.isOnline() || p.isDead()) { cancel(); return; }
                t++;
                Location o = p.getLocation();
                for (int i = 0; i < 24; i++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    double rr = Math.sqrt(rnd.nextDouble()) * r;
                    w.spawnParticle(Particle.SNOWFLAKE, o.getX() + Math.cos(a) * rr, o.getY() + rnd.nextDouble() * 8,
                        o.getZ() + Math.sin(a) * rr, 1, 0, -0.1, 0, 0.05);
                }
                if (t % 4 == 0) Fx.ring(o.clone().add(0, 0.3, 0), r, Particle.CLOUD, 40);
                if (t % 10 == 0) {
                    for (LivingEntity e : Fx.near(p, o, r)) {
                        e.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, false, false));
                        Fx.slow(e, 40, 2);
                        Fx.hurt(p, e, c.dmg(1.5));
                    }
                }
                if (t % 20 == 0) {
                    List<LivingEntity> l = Fx.near(p, o, r);
                    if (!l.isEmpty()) {
                        LivingEntity e = l.get(rnd.nextInt(l.size()));
                        Location el = e.getLocation();
                        w.strikeLightningEffect(el);
                        Fx.hurt(p, e, c.dmg(7));
                        w.spawnParticle(Particle.ELECTRIC_SPARK, el, 30, 0.5, 1, 0.5, 0.1);
                    }
                }
                if (t >= dur) {
                    cancel();
                    for (LivingEntity e : Fx.near(p, o, r)) {
                        Fx.hurt(p, e, c.dmg(14));
                        Vector away = e.getLocation().toVector().subtract(o.toVector()).setY(0);
                        if (away.lengthSquared() > 0.01) away.normalize();
                        e.setVelocity(away.multiply(1.2).setY(0.8));
                    }
                    w.spawnParticle(Particle.EXPLOSION_EMITTER, o, 2, 0.5, 0.2, 0.5, 0);
                    w.spawnParticle(Particle.SNOWFLAKE, o.clone().add(0, 1, 0), 250, r / 2, 1.5, r / 2, 0.3);
                    Fx.ring(o.clone().add(0, 0.3, 0), r, Particle.END_ROD, 80);
                    Fx.sound(o, "minecraft:block.glass.break", 1.5f, 0.5f);
                    Fx.sound(o, "minecraft:entity.generic.explode", 1.2f, 0.7f);
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }
}
