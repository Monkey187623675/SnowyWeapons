package net.snowysmp.weapons.abilities;

import org.bukkit.*;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FrostSwordAbilities implements WeaponAbilities {

    @Override
    public boolean cast(int slot, Ctx c) {
        return switch (slot) {
            case 1 -> wave(c);
            case 2 -> roller(c);
            case 3 -> nova(c);
            default -> blizzardThrow(c);
        };
    }

    // Ability 1: cone of frost
    private boolean wave(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        double range = c.range(6);
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection();
        for (double dist = 1; dist <= range; dist += 0.7) {
            double spread = dist * 0.45;
            Location l = eye.clone().add(d.clone().multiply(dist));
            w.spawnParticle(Particle.SNOWFLAKE, l, 6, spread * 0.5, spread * 0.3, spread * 0.5, 0.02);
            w.spawnParticle(Particle.CLOUD, l, 2, spread * 0.4, 0.2, spread * 0.4, 0.01);
        }
        for (LivingEntity t : Fx.cone(p, range, 28)) {
            Fx.hurt(p, t, c.dmg(5));
            Fx.slow(t, 60 + c.tier * 10, c.tier >= 3 ? 2 : 1);
            Fx.freeze(t, 60);
            t.setVelocity(t.getVelocity().add(d.clone().setY(0.2).multiply(0.5)));
        }
        Fx.sound(p.getLocation(), "minecraft:entity.player.hurt_freeze", 1f, 1.2f);
        Fx.sound(p.getLocation(), "minecraft:entity.player.attack.sweep", 1f, 0.8f);
        return true;
    }

    // Ability 2: growing snowball that rolls forward
    private boolean roller(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Vector dir = Fx.flat(p.getEyeLocation().getDirection());
        Location cur = p.getLocation().add(dir.clone().multiply(1.5));
        BlockDisplay bd = w.spawn(cur, BlockDisplay.class, d -> {
            d.setBlock(Material.SNOW_BLOCK.createBlockData());
            d.setPersistent(false);
            d.setInterpolationDuration(2);
        });
        Set<UUID> hit = new HashSet<>();
        int maxTicks = (int) (c.range(22) / 0.8);
        Fx.sound(p.getLocation(), "minecraft:entity.snowball.throw", 1f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (t > maxTicks || !p.isOnline() || !Fx.advance(cur, dir, 0.8)) { end(); return; }
                double size = 1 + Math.min(t * 0.06, 2.2);
                bd.teleport(cur);
                bd.setInterpolationDelay(0);
                bd.setTransformation(new Transformation(
                    new Vector3f((float) (-size / 2), 0f, (float) (-size / 2)), new AxisAngle4f(),
                    new Vector3f((float) size, (float) size, (float) size), new AxisAngle4f()));
                Location center = cur.clone().add(0, size / 2, 0);
                w.spawnParticle(Particle.SNOWFLAKE, center, 6, size / 2, size / 2, size / 2, 0.02);
                w.spawnParticle(Particle.ITEM_SNOWBALL, center, 4, size / 2, size / 3, size / 2, 0.01);
                if (t % 4 == 0) Fx.sound(cur, "minecraft:block.snow.break", 0.8f, 0.7f);
                for (LivingEntity e : Fx.near(p, center, size * 0.9 + 0.4)) {
                    if (!hit.add(e.getUniqueId())) continue;
                    Fx.hurt(p, e, c.dmg(4 + size));
                    Fx.slow(e, 60, 1);
                    e.setVelocity(new Vector(dir.getX() * 0.4, 0.9, dir.getZ() * 0.4));
                }
            }
            private void end() {
                cancel();
                bd.remove();
                Fx.iceBurst(cur.clone().add(0, 1, 0), 30);
                Fx.sound(cur, "minecraft:block.snow.break", 1f, 0.5f);
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    // Ability 3: nova that damages and roots
    private boolean nova(Ctx c) {
        Player p = c.p;
        double r = c.range(5.5);
        Location o = p.getLocation().add(0, 0.2, 0);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                double rr = r * t / 8.0;
                Fx.ring(o, rr, Particle.SNOWFLAKE, (int) (rr * 10));
                Fx.ring(o.clone().add(0, 0.6, 0), rr, Particle.CLOUD, (int) (rr * 4));
                if (t >= 8) cancel();
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        for (LivingEntity e : Fx.near(p, o, r)) {
            Fx.hurt(p, e, c.dmg(6));
            Fx.root(e, 40 + c.tier * 10);
            Fx.iceBurst(e.getLocation().add(0, 1, 0), 16);
        }
        Fx.sound(o, "minecraft:block.glass.break", 1f, 0.7f);
        Fx.sound(o, "minecraft:entity.player.hurt_freeze", 1f, 0.8f);
        return true;
    }

    // Ability 4: sword is thrown, a blizzard forms, sword returns
    private boolean blizzardThrow(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        double reach = c.range(22);
        RayTraceResult rr = w.rayTraceBlocks(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true);
        Location target = rr != null
            ? rr.getHitPosition().toLocation(w).add(0, 0.6, 0)
            : eye.clone().add(eye.getDirection().multiply(reach));
        ItemStack shown = c.item.clone();
        Location start = eye.clone().add(eye.getDirection());
        ItemDisplay disp = w.spawn(start, ItemDisplay.class, d -> {
            d.setItemStack(shown);
            d.setPersistent(false);
        });
        int stormTicks = c.ticks(6);
        double radius = c.range(5);
        Fx.sound(p.getLocation(), "minecraft:item.trident.throw", 1f, 0.7f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline()) { disp.remove(); cancel(); return; }
                spin(disp, t);
                if (t <= 10) {
                    disp.teleport(lerp(start, target, t / 10.0));
                } else if (t <= 10 + stormTicks) {
                    disp.teleport(target);
                    storm(t - 10);
                } else if (t <= 20 + stormTicks) {
                    disp.teleport(lerp(target, p.getEyeLocation(), (t - 10 - stormTicks) / 10.0));
                } else {
                    disp.remove();
                    cancel();
                    Fx.sound(p.getLocation(), "minecraft:item.trident.return", 1f, 1.2f);
                }
            }
            private void storm(int s) {
                w.spawnParticle(Particle.SNOWFLAKE, target, 40, radius / 2, 1.8, radius / 2, 0.08);
                w.spawnParticle(Particle.CLOUD, target, 6, radius / 2, 0.8, radius / 2, 0.02);
                w.spawnParticle(Particle.WHITE_ASH, target, 30, radius / 2, 2, radius / 2, 0.1);
                if (s % 10 == 0) {
                    for (LivingEntity e : Fx.near(p, target, radius)) {
                        Fx.hurt(p, e, c.dmg(2.5));
                        Fx.slow(e, 40, 1);
                        Fx.freeze(e, 40);
                    }
                    Fx.sound(target, "minecraft:entity.breeze.wind_burst", 0.6f, 1.4f);
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    static Location lerp(Location a, Location b, double f) {
        return a.clone().add(b.toVector().subtract(a.toVector()).multiply(f));
    }

    static void spin(ItemDisplay d, int t) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(1);
        d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(t * 0.8f, 0f, 0f, 1f),
            new Vector3f(2f, 2f, 2f), new AxisAngle4f()));
    }
}
