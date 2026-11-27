package net.snowysmp.weapons.abilities;

import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.TempBlocks;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public final class PolarTridentAbilities implements WeaponAbilities {
    private final Random rnd = new Random();

    @Override
    public boolean cast(int slot, Ctx c) {
        return switch (slot) {
            case 1 -> glacierWave(c);
            case 2 -> harpoon(c);
            case 3 -> cage(c);
            default -> maelstrom(c);
        };
    }

    // Ability 1: rolling wall of icy water that freezes in place
    private boolean glacierWave(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Vector d = Fx.flat(p.getEyeLocation().getDirection());
        Vector side = Fx.side(d);
        Location cur = p.getLocation();
        int max = (int) c.range(18);
        Set<UUID> hit = new HashSet<>();
        List<LivingEntity> caught = new ArrayList<>();
        Fx.noFall(p, 100);
        Fx.sound(cur, "minecraft:entity.dolphin.splash", 1.5f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline() || t > max || !Fx.advance(cur, d, 1.0)) { finish(); return; }
                for (double s = -3; s <= 3; s += 0.5) {
                    for (double h = 0; h <= 2.5; h += 0.5) {
                        Location l = cur.clone().add(side.clone().multiply(s)).add(0, h, 0);
                        w.spawnParticle(Particle.DUST, l, 1, 0.1, 0.1, 0.1, 0, new Particle.DustOptions(Color.fromRGB(70, 170, 255), 1.4f));
                        if (h > 2) w.spawnParticle(Particle.SNOWFLAKE, l, 1, 0.1, 0.1, 0.1, 0.02);
                    }
                }
                w.spawnParticle(Particle.SPLASH, cur.clone().add(0, 1, 0), 30, 3, 1, 0.5, 0.2);
                if (t <= 10) p.setVelocity(new Vector(d.getX() * 0.9, Math.max(0, p.getVelocity().getY()), d.getZ() * 0.9));
                if (t % 3 == 0) Fx.sound(cur, "minecraft:entity.dolphin.splash", 0.8f, 0.8f);
                for (LivingEntity e : Fx.near(p, cur.clone().add(0, 1, 0), 3.6)) {
                    if (!hit.add(e.getUniqueId())) continue;
                    caught.add(e);
                    Fx.hurt(p, e, c.dmg(7));
                    e.setVelocity(d.clone().multiply(1.0).setY(0.4));
                    Fx.slow(e, 40, 1);
                }
            }
            private void finish() {
                cancel();
                Fx.sound(cur, "minecraft:block.glass.place", 1.2f, 0.6f);
                for (int s = -3; s <= 3; s++) {
                    for (int h = 0; h < 3; h++) {
                        Block b = cur.clone().add(side.clone().multiply(s)).add(0, h, 0).getBlock();
                        if (TempBlocks.canReplace(b) && !GlacierAxeAbilities.occupied(b)) TempBlocks.set(b, Material.ICE, 100);
                    }
                }
                for (LivingEntity e : caught) {
                    if (!e.isDead() && e.getLocation().distanceSquared(cur) < 64) Fx.root(e, 60);
                }
                Fx.iceBurst(cur.clone().add(0, 1.5, 0), 60);
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    // Ability 2: chained harpoon pulls the target in, then smash
    private boolean harpoon(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        LivingEntity t = Fx.target(p, c.range(24));
        if (t == null) { p.sendActionBar(ItemFactory.line("<red>No target in sight!")); return false; }
        Fx.sound(p.getLocation(), "minecraft:item.trident.throw", 1f, 0.6f);
        new BukkitRunnable() {
            int tick = 0;
            @Override public void run() {
                tick++;
                if (t.isDead() || !p.isOnline()) { cancel(); return; }
                Location a = p.getEyeLocation().subtract(0, 0.3, 0);
                Location b = t.getLocation().add(0, t.getHeight() / 2, 0);
                Fx.beam(a, b, Particle.END_ROD, 0.4);
                Vector pull = a.toVector().subtract(b.toVector());
                double dist = pull.length();
                if (tick <= 10 && dist > 2.5) t.setVelocity(pull.normalize().multiply(Math.min(1.6, dist * 0.25)));
                if (tick > 10) Fx.root(t, 5);
                w.spawnParticle(Particle.BLOCK, b, 8, 0.4, 0.6, 0.4, 0, Material.ICE.createBlockData());
                if (tick >= 18) {
                    cancel();
                    Fx.hurt(p, t, c.dmg(16));
                    Fx.iceBurst(b, 70);
                    Vector away = b.toVector().subtract(p.getLocation().toVector()).setY(0);
                    if (away.lengthSquared() > 0.01) away.normalize();
                    t.setVelocity(away.multiply(0.8).setY(0.5));
                    Fx.sound(b, "minecraft:block.glass.break", 1.4f, 0.6f);
                    Fx.sound(b, "minecraft:entity.generic.explode", 0.8f, 1.4f);
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }

    // Ability 3: sphere of ice around the target
    private boolean cage(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        LivingEntity t = Fx.target(p, c.range(24));
        if (t == null) { p.sendActionBar(ItemFactory.line("<red>No target in sight!")); return false; }
        Location center = t.getLocation().add(0, t.getHeight() / 2, 0);
        int dur = 90;
        for (int dx = -3; dx <= 3; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++) {
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist < 1.8 || dist > 2.7) continue;
            Block b = center.clone().add(dx, dy, dz).getBlock();
            if (TempBlocks.canReplace(b)) TempBlocks.set(b, Material.ICE, dur + 4);
        }
        Fx.root(t, dur);
        Fx.sound(center, "minecraft:block.glass.place", 1.2f, 0.5f);
        new BukkitRunnable() {
            int tick = 0;
            @Override public void run() {
                tick += 5;
                if (t.isDead()) { cancel(); return; }
                Location l = t.getLocation();
                w.spawnParticle(Particle.BLOCK, l, 10, 0.4, 0.2, 0.4, 0, Material.PACKED_ICE.createBlockData());
                w.spawnParticle(Particle.SNOWFLAKE, l.clone().add(0, 1, 0), 8, 0.5, 0.8, 0.5, 0.02);
                if (tick % 20 == 0) {
                    Fx.hurt(p, t, c.dmg(2.5));
                    Fx.sound(l, "minecraft:block.amethyst_block.hit", 1f, 0.8f);
                }
                if (tick >= dur - 2) {
                    cancel();
                    Fx.hurt(p, t, c.dmg(10));
                    Fx.iceBurst(l.clone().add(0, 1, 0), 90);
                    Fx.sound(l, "minecraft:block.glass.break", 1.5f, 0.5f);
                }
            }
        }.runTaskTimer(Fx.pl(), 5L, 5L);
        return true;
    }

    // Ability 4: ice whirlpool with an orbiting serpent, ends in a crater
    private boolean maelstrom(Ctx c) {
        Player p = c.p;
        World w = p.getWorld();
        Location o = p.getLocation().clone();
        double r = c.range(12);
        int dur = 100;
        Fx.sound(o, "minecraft:entity.elder_guardian.curse", 1.5f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline()) { cancel(); return; }
                // whirlpool rings
                for (int ring = 1; ring <= 4; ring++) {
                    double rr = r * ring / 4.0;
                    for (int i = 0; i < 10; i++) {
                        double a = t * (0.35 - ring * 0.04) + i * (Math.PI * 2 / 10);
                        Location l = o.clone().add(Math.cos(a) * rr, 0.3 + (4 - ring) * 0.15, Math.sin(a) * rr);
                        w.spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, new Particle.DustOptions(Color.fromRGB(80, 200, 255), 1.3f));
                        if (i % 3 == 0) w.spawnParticle(Particle.SNOWFLAKE, l, 1, 0, 0, 0, 0);
                    }
                }
                // serpent: chain of ice segments orbiting
                double headA = t * 0.18;
                Location head = null;
                for (int s = 0; s < 14; s++) {
                    double a = headA - s * 0.13;
                    Location l = o.clone().add(Math.cos(a) * r * 0.65, 1.5 + Math.sin(t * 0.2 + s * 0.4) * 0.8, Math.sin(a) * r * 0.65);
                    w.spawnParticle(Particle.BLOCK, l, 3, 0.15, 0.15, 0.15, 0, Material.PACKED_ICE.createBlockData());
                    w.spawnParticle(Particle.END_ROD, l, 1, 0, 0, 0, 0);
                    if (s == 0) head = l;
                }
                List<LivingEntity> in = Fx.near(p, o, r);
                for (LivingEntity e : in) {
                    Vector pull = o.toVector().subtract(e.getLocation().toVector()).setY(0);
                    if (pull.lengthSquared() > 1) pull.normalize().multiply(0.22);
                    e.setVelocity(e.getVelocity().multiply(0.6).add(new Vector(pull.getX(), 0.05, pull.getZ())));
                    if (t % 10 == 0) { Fx.hurt(p, e, c.dmg(3)); Fx.slow(e, 40, 2); }
                }
                if (t % 15 == 0 && head != null && !in.isEmpty()) {
                    LivingEntity e = in.get(rnd.nextInt(in.size()));
                    Location el = e.getLocation().add(0, 1, 0);
                    Fx.beam(head, el, Particle.END_ROD, 0.3);
                    Fx.hurt(p, e, c.dmg(6));
                    Fx.iceBurst(el, 24);
                    Fx.sound(el, "minecraft:entity.guardian.attack", 1f, 1.2f);
                }
                if (t % 20 == 0) Fx.sound(o, "minecraft:ambient.underwater.loop.additions.rare", 1f, 0.7f);
                if (t >= dur) { cancel(); finish(); }
            }
            private void finish() {
                for (LivingEntity e : Fx.near(p, o, r * 0.7)) {
                    Fx.hurt(p, e, c.dmg(15));
                    Vector away = e.getLocation().toVector().subtract(o.toVector()).setY(0);
                    if (away.lengthSquared() > 0.01) away.normalize();
                    e.setVelocity(away.multiply(1.1).setY(0.8));
                }
                w.spawnParticle(Particle.EXPLOSION_EMITTER, o, 3, 1, 0.3, 1, 0);
                w.spawnParticle(Particle.BLOCK, o.clone().add(0, 0.5, 0), 300, r / 2.5, 0.6, r / 2.5, 0, Material.ICE.createBlockData());
                Fx.ring(o.clone().add(0, 0.3, 0), r * 0.7, Particle.END_ROD, 90);
                Fx.sound(o, "minecraft:block.glass.break", 1.6f, 0.4f);
                Fx.sound(o, "minecraft:entity.generic.explode", 1.2f, 0.6f);
                int br = (int) r;
                for (int dx = -br; dx <= br; dx++) for (int dz = -br; dz <= br; dz++) {
                    if (dx * dx + dz * dz > br * br) continue;
                    for (int dy = -2; dy <= 2; dy++) {
                        Block b = o.clone().add(dx, dy, dz).getBlock();
                        if (b.getType() == Material.WATER && b.getRelative(0, 1, 0).getType().isAir()) TempBlocks.set(b, Material.ICE, 200);
                    }
                }
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
        return true;
    }
}
