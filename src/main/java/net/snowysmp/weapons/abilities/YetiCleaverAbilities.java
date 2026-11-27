package net.snowysmp.weapons.abilities;

import org.bukkit.*;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class YetiCleaverAbilities implements WeaponAbilities {
    private final Random rnd = new Random();

    @Override
    public boolean cast(int slot, Ctx c) {
        return switch (slot) {
            case 1 -> swing(c);
            case 2 -> roar(c);
            case 3 -> charge(c);
            default -> avalanche(c);
        };
    }

    // Ability 1: wide sweep with knockback
    private boolean swing(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection();
        Vector side = Fx.side(Fx.flat(d));
        for (double s = -2.6; s <= 2.6; s += 0.5) {
            Location l = eye.clone().add(d.clone().multiply(2.6 - Math.abs(s) * 0.25)).add(side.clone().multiply(s)).subtract(0, 0.4, 0);
            w.spawnParticle(Particle.SWEEP_ATTACK, l, 1, 0, 0, 0, 0);
            w.spawnParticle(Particle.BLOCK, l, 4, 0.2, 0.2, 0.2, 0, Material.SNOW_BLOCK.createBlockData());
        }
        for (LivingEntity t : Fx.cone(p, c.range(4.5), 55)) {
            Fx.hurt(p, t, c.dmg(8));
            Vector kb = t.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
            if (kb.lengthSquared() > 0.01) kb.normalize();
            t.setVelocity(kb.multiply(1.1).setY(0.4));
        }
        Fx.sound(p.getLocation(), "minecraft:entity.player.attack.sweep", 1f, 0.6f);
        Fx.sound(p.getLocation(), "minecraft:entity.polar_bear.warning", 1f, 0.8f);
        return true;
    }

    // Ability 2: roar that knocks back and buffs you
    private boolean roar(Ctx c) {
        Player p = c.p;
        double r = c.range(7);
        int dur = 160 + c.tier * 40;
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, dur, 1, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, dur, 0, false, true));
        Location o = p.getLocation().add(0, 0.5, 0);
        for (int i = 0; i < 3; i++) Fx.ring(o.clone().add(0, i * 0.5, 0), 1 + i, Particle.CLOUD, 30);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                Fx.ring(o, r * t / 6.0, Particle.CLOUD, (int) (t * 8));
                Fx.ring(o.clone().add(0, 1, 0), r * t / 6.0, Particle.SNOWFLAKE, (int) (t * 8));
                if (t >= 6) cancel();
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        for (LivingEntity e : Fx.near(p, p.getLocation(), r)) {
            Fx.hurt(p, e, c.dmg(3));
            Vector away = e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
            if (away.lengthSquared() > 0.01) away.normalize();
            e.setVelocity(away.multiply(1.6).setY(0.5));
        }
        Fx.sound(p.getLocation(), "minecraft:entity.ravager.roar", 1.5f, 0.7f);
        return true;
    }

    // Ability 3: barrel forward, ramming everything
    private boolean charge(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Vector d = Fx.flat(p.getEyeLocation().getDirection());
        Set<UUID> hit = new HashSet<>();
        Fx.noFall(p, 60);
        Fx.sound(p.getLocation(), "minecraft:entity.ravager.step", 1f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline() || t > 14) { cancel(); return; }
                Location ahead = p.getLocation().add(d.clone().multiply(1.2));
                boolean blocked = !ahead.getBlock().isPassable();
                if (blocked && !ahead.clone().add(0, 1, 0).getBlock().isPassable()) { cancel(); return; }
                double y = blocked ? 0.45 : (p.isOnGround() ? 0.05 : p.getVelocity().getY());
                p.setVelocity(new Vector(d.getX() * 1.25, y, d.getZ() * 1.25));
                Location f = p.getLocation();
                w.spawnParticle(Particle.BLOCK, f, 6, 0.4, 0.1, 0.4, 0, Material.SNOW_BLOCK.createBlockData());
                w.spawnParticle(Particle.CLOUD, f, 3, 0.3, 0.1, 0.3, 0.02);
                for (LivingEntity e : Fx.near(p, f.clone().add(0, 1, 0), 2)) {
                    if (!hit.add(e.getUniqueId())) continue;
                    Fx.hurt(p, e, c.dmg(8));
                    e.setVelocity(d.clone().multiply(1.3).setY(0.7));
                    w.spawnParticle(Particle.CRIT, e.getLocation().add(0, 1, 0), 20, 0.4, 0.5, 0.4, 0.3);
                    Fx.sound(e.getLocation(), "minecraft:entity.player.attack.knockback", 1f, 0.7f);
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    // Ability 4: icicles rain down on everything around you
    private boolean avalanche(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        double r = c.range(10);
        Fx.sound(p.getLocation(), "minecraft:entity.ender_dragon.growl", 1f, 0.5f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t += 2;
                if (!p.isOnline() || t > 120) { cancel(); return; }
                for (int k = 0; k < 3; k++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    double rr = Math.sqrt(rnd.nextDouble()) * r;
                    Location probe = new Location(w, p.getX() + Math.cos(a) * rr, p.getY() + 6, p.getZ() + Math.sin(a) * rr);
                    Location g = Fx.ground(probe, 14);
                    if (g != null) Fx.icicle(p, g, c.dmg(6), 2.0);
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 2L);
        return true;
    }
}
