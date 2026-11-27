package net.snowysmp.weapons.abilities;

import net.snowysmp.weapons.TempBlocks;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class GlacierAxeAbilities implements WeaponAbilities {

    @Override
    public boolean cast(int slot, Ctx c) {
        return switch (slot) {
            case 1 -> chop(c);
            case 2 -> slam(c);
            case 3 -> wall(c);
            default -> faultLine(c);
        };
    }

    // Ability 1: heavy overhead strike with shield break
    private boolean chop(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection();
        Location impact = eye.clone().add(d.clone().multiply(2.2));
        w.spawnParticle(Particle.BLOCK, impact, 40, 0.7, 0.5, 0.7, 0, Material.ICE.createBlockData());
        w.spawnParticle(Particle.CRIT, impact, 30, 0.6, 0.5, 0.6, 0.4);
        w.spawnParticle(Particle.SWEEP_ATTACK, impact, 2, 0.4, 0.3, 0.4, 0);
        for (LivingEntity t : Fx.cone(p, c.range(3.8), 50)) {
            Fx.hurt(p, t, c.dmg(9));
            if (t instanceof Player pl && pl.isBlocking()) {
                pl.setCooldown(Material.SHIELD, 120 + c.tier * 20);
                pl.clearActiveItem();
                Fx.sound(pl.getLocation(), "minecraft:item.shield.break", 1f, 1f);
            }
            Fx.slow(t, 40, 1);
        }
        Fx.sound(p.getLocation(), "minecraft:block.glass.break", 1f, 0.8f);
        Fx.sound(p.getLocation(), "minecraft:entity.player.attack.strong", 1f, 0.7f);
        return true;
    }

    // Ability 2: leap, then slam and send a line of ice shards
    private boolean slam(Ctx c) {
        Player p = c.p;
        Vector d = Fx.flat(p.getEyeLocation().getDirection());
        p.setVelocity(d.clone().multiply(0.9).setY(0.95));
        Fx.noFall(p, 100);
        Fx.sound(p.getLocation(), "minecraft:entity.iron_golem.attack", 1f, 0.7f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline() || t > 50) { cancel(); return; }
                if (t > 4 && p.isOnGround()) { cancel(); land(c, d); return; }
                p.getWorld().spawnParticle(Particle.SNOWFLAKE, p.getLocation(), 6, 0.3, 0.1, 0.3, 0.02);
            }
        }.runTaskTimer(Fx.pl(), 2L, 1L);
        return true;
    }

    private void land(Ctx c, Vector d) {
        Player p = c.p;
        World w = p.getWorld();
        Location origin = p.getLocation();
        Fx.iceBurst(origin.clone().add(0, 0.5, 0), 50);
        Fx.sound(origin, "minecraft:entity.generic.explode", 1f, 1.2f);
        for (LivingEntity e : Fx.near(p, origin, 3)) {
            Fx.hurt(p, e, c.dmg(6));
            e.setVelocity(new Vector(0, 0.8, 0));
        }
        double len = c.range(10);
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int i = 0;
            @Override public void run() {
                i++;
                if (i > len) { cancel(); return; }
                Location l = origin.clone().add(d.clone().multiply(i));
                Location g = Fx.ground(l.clone().add(0, 2, 0), 5);
                if (g == null) { cancel(); return; }
                w.spawnParticle(Particle.BLOCK, g, 18, 0.5, 0.6, 0.5, 0, Material.PACKED_ICE.createBlockData());
                w.spawnParticle(Particle.END_ROD, g, 4, 0.3, 0.8, 0.3, 0.02);
                if (i % 2 == 0) Fx.sound(g, "minecraft:block.glass.break", 0.5f, 1.6f);
                double width = c.tier >= 4 ? 2.2 : 1.7;
                for (LivingEntity e : Fx.near(p, g, width)) {
                    if (!hit.add(e.getUniqueId())) continue;
                    Fx.hurt(p, e, c.dmg(7));
                    e.setVelocity(new Vector(0, 1.0, 0));
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
    }

    // Ability 3: temporary wall of ice
    private boolean wall(Ctx c) {
        Player p = c.p;
        Vector d = Fx.flat(p.getEyeLocation().getDirection());
        Vector side = Fx.side(d);
        Location center = p.getLocation().add(d.clone().multiply(3));
        int half = 3 + (c.tier >= 4 ? 1 : 0);
        int height = 4;
        int duration = 200 + c.tier * 20;
        int placed = 0;
        for (int s = -half; s <= half; s++) {
            for (int h = 0; h < height; h++) {
                Location l = center.clone().add(side.clone().multiply(s)).add(0, h, 0);
                Block b = l.getBlock();
                if (TempBlocks.canReplace(b) && !occupied(b)) {
                    if (TempBlocks.set(b, h == height - 1 ? Material.ICE : Material.PACKED_ICE, duration)) placed++;
                }
            }
        }
        if (placed == 0) { p.sendActionBar(net.snowysmp.weapons.ItemFactory.line("<red>No room for an ice wall!")); return false; }
        Fx.iceBurst(center.clone().add(0, 2, 0), 60);
        Fx.sound(center, "minecraft:block.glass.place", 1f, 0.6f);
        Fx.sound(center, "minecraft:block.amethyst_block.break", 1f, 0.5f);
        return true;
    }

    static boolean occupied(Block b) {
        Location c = b.getLocation().add(0.5, 0.5, 0.5);
        return !b.getWorld().getNearbyEntities(c, 0.5, 0.5, 0.5, e -> e instanceof LivingEntity).isEmpty();
    }

    // Ability 4: expanding ring of ice spikes, heavy damage and stun
    private boolean faultLine(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location o = p.getLocation();
        double maxR = c.range(8);
        Set<UUID> hit = new HashSet<>();
        Fx.sound(o, "minecraft:entity.warden.sonic_boom", 1f, 1.2f);
        new BukkitRunnable() {
            double r = 1;
            @Override public void run() {
                r += 1;
                if (r > maxR) { cancel(); return; }
                int pts = (int) (r * 7);
                for (int i = 0; i < pts; i++) {
                    double a = 2 * Math.PI * i / pts;
                    Location l = o.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    Location g = Fx.ground(l.clone().add(0, 2, 0), 5);
                    if (g == null) continue;
                    w.spawnParticle(Particle.BLOCK, g, 5, 0.2, 0.7, 0.2, 0, Material.PACKED_ICE.createBlockData());
                    w.spawnParticle(Particle.SNOWFLAKE, g, 2, 0.2, 0.9, 0.2, 0.03);
                }
                Fx.sound(o.clone().add(r, 0, 0), "minecraft:block.glass.break", 0.5f, 1.2f);
                for (LivingEntity e : Fx.near(p, o, r + 0.6)) {
                    double dx = e.getLocation().getX() - o.getX(), dz = e.getLocation().getZ() - o.getZ();
                    double hd = Math.sqrt(dx * dx + dz * dz);
                    if (hd < r - 1.4 || Math.abs(e.getLocation().getY() - o.getY()) > 3) continue;
                    if (!hit.add(e.getUniqueId())) continue;
                    Fx.hurt(p, e, c.dmg(14));
                    Fx.root(e, 40 + c.tier * 8);
                    e.setVelocity(new Vector(0, 0.9, 0));
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }
}
