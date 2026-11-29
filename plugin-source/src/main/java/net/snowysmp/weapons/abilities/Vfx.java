package net.snowysmp.weapons.abilities;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Random;
import java.util.function.IntConsumer;

/** Cinematic visuals: rune circles, spikes, slashes, funnels, lightning, aurora. Purely cosmetic. */
public final class Vfx {
    private Vfx() {}

    private static final Random R = new Random();
    public static final Color ICE = Color.fromRGB(143, 220, 245);
    public static final Color SNOW = Color.fromRGB(235, 245, 255);
    public static final Color BLUE = Color.fromRGB(74, 140, 255);
    public static final Color DEEP = Color.fromRGB(30, 70, 190);
    public static final Color CYAN = Color.fromRGB(110, 238, 255);

    // =====================================================================
    // primitives
    // =====================================================================
    public static void grad(Location l, Color a, Color b, float size, int n, double spread) {
        Fx.sp(l.getWorld(), Particle.DUST_COLOR_TRANSITION, l, n, spread, spread, spread, 0, new Particle.DustTransition(a, b, size));
    }

    public static void dot(Location l, Color a, Color b) { grad(l, a, b, 1.1f, 1, 0.02); }

    public static void line(Location a, Location b, double step, Color c1, Color c2) {
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 0.01) return;
        d.normalize();
        for (double i = 0; i <= len; i += step) dot(a.clone().add(d.clone().multiply(i)), c1, c2);
    }

    public static void ring(Location c, double r, int pts, double phase, Color a, Color b) {
        for (int i = 0; i < pts; i++) {
            double ang = phase + 2 * Math.PI * i / pts;
            dot(c.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r), a, b);
        }
    }

    /** Hexagram made of two triangles. */
    public static void star(Location c, double r, double phase, double step, Color a, Color b) {
        for (int tri = 0; tri < 2; tri++) {
            Location[] v = new Location[3];
            for (int k = 0; k < 3; k++) {
                double ang = phase + tri * Math.PI / 3 + k * 2 * Math.PI / 3;
                v[k] = c.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
            }
            for (int k = 0; k < 3; k++) line(v[k], v[(k + 1) % 3], step, a, b);
        }
    }

    /** Full rune circle lying on the ground: two rings, a hexagram and glowing nodes. */
    public static void circle(Location c, double r, double phase) {
        Location g = c.clone().add(0, 0.08, 0);
        ring(g, r, (int) (r * 8) + 12, phase, ICE, SNOW);
        ring(g, r * 0.78, (int) (r * 6) + 10, -phase * 1.3, BLUE, ICE);
        star(g, r * 0.78, phase * 0.7, 0.55, CYAN, SNOW);
        for (int k = 0; k < 6; k++) {
            double ang = phase + k * Math.PI / 3;
            Fx.sp(c.getWorld(), Particle.END_ROD, g.clone().add(Math.cos(ang) * r, 0.12, Math.sin(ang) * r), 1, 0, 0, 0, 0);
        }
    }

    public static void sphereDust(Location c, double r, int pts, Color a, Color b) {
        double ga = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < pts; i++) {
            double y = 1 - (i / (double) Math.max(1, pts - 1)) * 2;
            double rad = Math.sqrt(Math.max(0, 1 - y * y));
            double th = ga * i;
            dot(c.clone().add(Math.cos(th) * rad * r, y * r, Math.sin(th) * rad * r), a, b);
        }
    }

    /** Vertical swirling funnel (3 spiral arms). */
    public static void funnel(Location base, double rBottom, double rTop, double h, double phase, int rings, Color a, Color b) {
        for (int i = 0; i < rings; i++) {
            double f = i / (double) Math.max(1, rings - 1);
            double r = rBottom + (rTop - rBottom) * f;
            double ang = phase + f * 5.0;
            for (int k = 0; k < 3; k++) {
                double aa = ang + k * 2 * Math.PI / 3;
                dot(base.clone().add(Math.cos(aa) * r, h * f, Math.sin(aa) * r), a, b);
            }
        }
    }

    /** Wavy aurora band circling a point. */
    public static void ribbon(Location c, double r, double y, double phase, int pts, Color a, Color b) {
        for (int i = 0; i < pts; i++) {
            double ang = 2 * Math.PI * i / pts;
            double yy = y + Math.sin(ang * 3 + phase) * 0.9;
            dot(c.clone().add(Math.cos(ang) * r, yy, Math.sin(ang) * r), a, b);
        }
    }

    /** Zig-zag bolt from top to bottom with a spark impact. */
    public static void bolt(Location top, Location bottom) {
        int seg = 10;
        Location prev = top.clone();
        for (int i = 1; i <= seg; i++) {
            double f = i / (double) seg;
            Location pt = top.clone().add(bottom.toVector().subtract(top.toVector()).multiply(f));
            if (i < seg) pt.add((R.nextDouble() - 0.5), 0, (R.nextDouble() - 0.5));
            line(prev, pt, 0.35, SNOW, CYAN);
            prev = pt;
        }
        World w = bottom.getWorld();
        Fx.sp(w, Particle.ELECTRIC_SPARK, bottom, 20, 0.5, 0.3, 0.5, 0.2);
        Fx.sp(w, Particle.END_ROD, bottom, 12, 0.4, 0.4, 0.4, 0.15);
    }

    /** Expanding double ring with a snow lip along the ground. */
    public static void shockwave(Location c, double maxR, int ticks) {
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                double r = maxR * t / ticks;
                Location g = c.clone().add(0, 0.1, 0);
                ring(g, r, (int) (r * 7) + 10, 0, ICE, SNOW);
                Fx.ring(g.clone().add(0, 0.5, 0), r * 0.95, Particle.SNOWFLAKE, (int) (r * 5) + 8);
                if (t % 2 == 0) Fx.ring(g.clone().add(0, 0.2, 0), r, Particle.CLOUD, (int) (r * 3) + 6);
                if (t >= ticks) cancel();
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
    }

    /** Ice spikes that shoot up from the ground around a point. */
    public static void spikes(Location c, double radius, int count, double height, double jitter) {
        World w = c.getWorld();
        for (int i = 0; i < count; i++) {
            double ang = 2 * Math.PI * i / count + R.nextDouble() * jitter;
            double d = radius * (0.6 + R.nextDouble() * 0.4);
            Location base = c.clone().add(Math.cos(ang) * d, 0, Math.sin(ang) * d);
            Location g = Fx.ground(base.clone().add(0, 2, 0), 6);
            final Location fg = g != null ? g : base;
            final double h = height * (0.6 + R.nextDouble() * 0.7);
            new BukkitRunnable() {
                int t = 0;
                @Override public void run() {
                    t++;
                    double hh = h * Math.min(1.0, t / 4.0);
                    for (double y = 0; y <= hh; y += 0.3) {
                        double width = Math.max(0.02, (1 - y / h) * 0.25);
                        Location l = fg.clone().add(0, y, 0);
                        Fx.sp(w, Particle.END_ROD, l, 1, width, 0, width, 0);
                        grad(l, ICE, BLUE, 1.2f, 1, width);
                    }
                    if (t >= 8) cancel();
                }
            }.runTaskTimer(Fx.pl(), i % 6, 2L);
        }
    }

    /** Crescent slash in front of the player. yawOffset rotates it sideways; tilt slants it. */
    public static void slash(Player p, double radius, double tiltDeg, double yawOffsetDeg, Color a, Color b) {
        Location eye = p.getEyeLocation().subtract(0, 0.35, 0);
        Vector f = Fx.flat(eye.getDirection()).rotateAroundY(Math.toRadians(yawOffsetDeg));
        Vector right = Fx.side(f);
        double tilt = Math.tan(Math.toRadians(tiltDeg));
        int pts = 26;
        new BukkitRunnable() {
            int i = 0;
            @Override public void run() {
                int end = Math.min(pts, i + 9);
                for (int k = i; k < end; k++) {
                    double th = Math.toRadians(-80 + 160.0 * k / (pts - 1));
                    Vector dir = f.clone().multiply(Math.cos(th)).add(right.clone().multiply(Math.sin(th)));
                    Location l = eye.clone().add(dir.multiply(radius)).add(0, Math.sin(th) * tilt * radius * 0.5, 0);
                    dot(l, a, b);
                    if (k % 3 == 0) Fx.sp(l.getWorld(), Particle.END_ROD, l, 1, 0.02, 0.02, 0.02, 0.01);
                }
                i = end;
                if (i >= pts) cancel();
            }
        }.runTaskTimer(Fx.pl(), 0L, 1L);
    }

    /** Runs body(t) every `period` ticks until t exceeds total. */
    private static void every(int period, int total, IntConsumer body) {
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                body.accept(t);
                t += period;
                if (t > total) cancel();
            }
        }.runTaskTimer(Fx.pl(), 0L, period);
    }

    // =====================================================================
    // entry point: one signature visual per weapon / ability
    // =====================================================================
    public static void cast(Ctx c, int slot) {
        if (!Fx.pl().getConfig().getBoolean("effects.advanced-visuals", true)) return;
        if (Fx.mult <= 0) return;
        switch (c.w) {
            case FROST_SWORD -> frost(c, slot);
            case BLIZZARD_BLADE -> blizzard(c, slot);
            case GLACIER_AXE -> glacier(c, slot);
            case YETI_CLEAVER -> yeti(c, slot);
            case ICICLE_SPEAR -> spear(c, slot);
            case POLAR_TRIDENT -> trident(c, slot);
            case WHITEOUT_DESIGNATOR -> { }   // drawn by WhiteoutDesignatorAbilities itself
        }
    }

    private static void frost(Ctx c, int slot) {
        Player p = c.p;
        World w = p.getWorld();
        switch (slot) {
            case 1 -> {
                for (int k = 0; k < 3; k++) {
                    final int kk = k;
                    Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> slash(p, c.range(2.0 + 1.6 * kk), 0, 0, ICE, SNOW), k * 2L);
                }
            }
            case 2 -> {
                Vector dir = Fx.flat(p.getEyeLocation().getDirection());
                Location cur = p.getLocation().add(dir.clone().multiply(1.5));
                int max = (int) (c.range(22) / 0.8);
                every(1, max, t -> {
                    if (!Fx.advance(cur, dir, 0.8)) return;
                    double size = 1 + Math.min(t * 0.06, 2.2);
                    ring(cur.clone().add(0, size / 2, 0), size * 0.8, 10, t * 0.5, ICE, SNOW);
                    Fx.sp(w, Particle.CLOUD, cur, 2, 0.3, 0.1, 0.3, 0.01);
                });
            }
            case 3 -> {
                double r = c.range(5.5);
                Location feet = p.getLocation();
                every(3, 24, t -> circle(feet, r, t * 0.12));
                shockwave(feet, r, 8);
                spikes(feet, r * 0.85, 16, 3.0, 0.3);
            }
            default -> {
                Location eye = p.getEyeLocation();
                double reach = c.range(22);
                RayTraceResult rr = w.rayTraceBlocks(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true);
                Location hit = rr != null ? rr.getHitPosition().toLocation(w) : eye.clone().add(eye.getDirection().multiply(reach));
                Location g = Fx.ground(hit.clone().add(0, 1, 0), 6);
                Location target = g != null ? g : hit;
                line(eye.clone().add(eye.getDirection()).subtract(0, 0.3, 0), target.clone().add(0, 0.6, 0), 0.5, SNOW, CYAN);
                double radius = c.range(5);
                every(4, c.ticks(4) + 10, t -> {
                    circle(target, radius, t * 0.1);
                    funnel(target, 0.6, radius * 0.9, 6, t * 0.3, 16, ICE, SNOW);
                });
            }
        }
    }

    private static void blizzard(Ctx c, int slot) {
        Player p = c.p;
        World w = p.getWorld();
        switch (slot) {
            case 1 -> {
                for (int k = -1; k <= 1; k++) {
                    slash(p, c.range(3.5), 15 * k, 18 * k, ICE, SNOW);
                    final int kk = k;
                    Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> slash(p, c.range(5.5), -15 * kk, 18 * kk, SNOW, ICE), 2L);
                }
            }
            case 2 -> {
                Location now = p.getLocation().add(0, 1, 0);
                Vector back = Fx.flat(p.getEyeLocation().getDirection()).multiply(-1);
                Location from = now.clone().add(back.clone().multiply(c.range(8)));
                line(from, now, 0.4, SNOW, ICE);
                for (int i = 1; i <= 4; i++) sphereDust(now.clone().add(back.clone().multiply(i * 1.8)), 0.6, 14, SNOW, ICE);
                sphereDust(now, 1.6, 40, ICE, SNOW);
                shockwave(p.getLocation(), 3.0, 6);
            }
            case 3 -> {
                Vector dir = Fx.flat(p.getEyeLocation().getDirection());
                Location cur = p.getLocation().add(dir.clone().multiply(3));
                every(1, 80, t -> {
                    if (!Fx.advance(cur, dir, 0.45)) return;
                    funnel(cur, 0.4, 2.4, 5.5, t * 0.5, 18, ICE, SNOW);
                    Fx.sp(w, Particle.BLOCK, cur, 3, 0.4, 0.1, 0.4, 0, Material.SNOW_BLOCK.createBlockData());
                    if (t % 4 == 0) Fx.sp(w, Particle.CLOUD, cur.clone().add(0, 2.5, 0), 3, 0.8, 1.5, 0.8, 0.02);
                });
            }
            default -> {
                double r = c.range(10);
                shockwave(p.getLocation(), r, 10);
                every(2, 160, t -> {
                    Location o = p.getLocation();
                    for (int j = 0; j < 3; j++) {
                        Color first = j == 0 ? CYAN : (j == 1 ? BLUE : SNOW);
                        ribbon(o, r * (0.45 + 0.2 * j), 2.5 + 2.0 * j, t * 0.12 + j * 2.0, 34, first, SNOW);
                    }
                    if (t % 20 == 0) {
                        for (int b = 0; b < 2; b++) {
                            double ang = R.nextDouble() * Math.PI * 2;
                            double dist = Math.sqrt(R.nextDouble()) * r;
                            Location g = o.clone().add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist);
                            bolt(g.clone().add(0, 14, 0), g);
                        }
                    }
                    if (t == 160) {
                        shockwave(o, r, 8);
                        sphereDust(o.clone().add(0, 1, 0), 4.0, 90, SNOW, ICE);
                        spikes(o, r * 0.8, 20, 4.0, 0.4);
                    }
                });
            }
        }
    }

    private static void glacier(Ctx c, int slot) {
        Player p = c.p;
        World w = p.getWorld();
        switch (slot) {
            case 1 -> {
                Location eye = p.getEyeLocation();
                slash(p, 2.8, 55, 0, ICE, SNOW);
                Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> slash(p, 3.4, -45, 0, SNOW, ICE), 2L);
                Location impact = eye.clone().add(eye.getDirection().multiply(2.6));
                Fx.sp(w, Particle.BLOCK, impact, 30, 0.6, 0.5, 0.6, 0, Material.ICE.createBlockData());
                spikes(impact, 1.4, 6, 2.0, 0.6);
            }
            case 2 -> shockwave(p.getLocation(), 2.5, 5);   // the landing effect is triggered from GlacierAxeAbilities.land()
            case 3 -> {
                Vector d = Fx.flat(p.getEyeLocation().getDirection());
                Vector side = Fx.side(d);
                Location center = p.getLocation().add(d.clone().multiply(3));
                int half = 3 + (c.tier >= 4 ? 1 : 0);
                every(2, 40, t -> {
                    for (int i = 0; i < 14; i++) {
                        double s = (R.nextDouble() * 2 - 1) * (half + 0.5);
                        double h = R.nextDouble() * 4;
                        Location l = center.clone().add(side.clone().multiply(s)).add(0, h, 0);
                        if (i % 3 == 0) Fx.sp(w, Particle.END_ROD, l, 1, 0.05, 0.05, 0.05, 0.01);
                        else dot(l, ICE, SNOW);
                    }
                    Fx.sp(w, Particle.CLOUD, center.clone().add(side.clone().multiply((R.nextDouble() * 2 - 1) * half)), 2, 0.3, 0.1, 0.3, 0.01);
                });
            }
            default -> {
                Location o = p.getLocation();
                double maxR = c.range(8);
                every(3, 21, t -> circle(o, 2.8, t * 0.15));
                shockwave(o, maxR, 8);
                every(1, 7, t -> {
                    double r = 2 + t;
                    for (int k = 0; k < 12; k++) {
                        double ang = k * Math.PI / 6;
                        Location a = o.clone().add(Math.cos(ang) * (r - 1), 0.1, Math.sin(ang) * (r - 1));
                        Location b = o.clone().add(Math.cos(ang) * r, 0.1, Math.sin(ang) * r);
                        line(a, b, 0.4, ICE, BLUE);
                        Fx.sp(w, Particle.BLOCK, b, 3, 0.2, 0.1, 0.2, 0, Material.PACKED_ICE.createBlockData());
                    }
                    spikes(o, r, 5, 2.5, 1.0);
                });
            }
        }
    }

    /** Called by GlacierAxeAbilities when Glacial Slam lands: cracks and spikes along the line. */
    public static void slamLanding(Ctx c, Location origin, Vector d, double len) {
        if (!Fx.pl().getConfig().getBoolean("effects.advanced-visuals", true) || Fx.mult <= 0) return;
        shockwave(origin, 5.0, 8);
        every(3, 18, t -> circle(origin, 3.0, t * 0.2));
        for (int i = 1; i <= len; i++) {
            final int ii = i;
            Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> {
                Location l = origin.clone().add(d.clone().multiply(ii));
                spikes(l, 1.3, 3, 2.6, 0.8);
                line(l.clone().subtract(d), l, 0.4, ICE, BLUE);
            }, ii);
        }
    }

    private static void yeti(Ctx c, int slot) {
        Player p = c.p;
        World w = p.getWorld();
        switch (slot) {
            case 1 -> {
                Location eye = p.getEyeLocation();
                slash(p, 3.2, 25, 0, SNOW, ICE);
                Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> slash(p, 3.8, -25, 0, ICE, SNOW), 2L);
                Fx.sp(w, Particle.WHITE_ASH, eye.clone().add(eye.getDirection().multiply(2.5)), 25, 1, 0.5, 1, 0.05);
            }
            case 2 -> {
                double r = c.range(7);
                Location feet = p.getLocation();
                shockwave(feet, r, 7);
                Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> shockwave(feet, r * 0.8, 6), 3L);
                Bukkit.getScheduler().runTaskLater(Fx.pl(), () -> shockwave(feet, r * 0.6, 5), 6L);
                Location eye = p.getEyeLocation();
                Fx.sp(w, Particle.SONIC_BOOM, eye.clone().add(eye.getDirection().multiply(1.5)), 1, 0, 0, 0, 0);
                for (int i = 1; i <= 8; i++)
                    Fx.sp(w, Particle.CLOUD, eye.clone().add(eye.getDirection().multiply(i)), 4, i * 0.15, i * 0.1, i * 0.15, 0.02);
            }
            case 3 -> every(1, 14, t -> {
                Location l = p.getLocation();
                Fx.sp(w, Particle.BLOCK, l, 6, 0.4, 0.1, 0.4, 0, Material.SNOW_BLOCK.createBlockData());
                Fx.sp(w, Particle.CLOUD, l, 3, 0.3, 0.1, 0.3, 0.02);
                grad(l.clone().add(0, 0.5, 0), SNOW, BLUE, 1.4f, 6, 0.4);
                ring(l, 0.9, 10, t * 0.6, ICE, SNOW);
            });
            default -> {
                double r = c.range(10);
                shockwave(p.getLocation(), r, 10);
                every(2, 120, t -> {
                    Location o = p.getLocation().add(0, 11, 0);
                    for (int j = 0; j < 3; j++)
                        ring(o.clone().add(0, j * 0.7, 0), r * (0.45 + 0.25 * j), 36, t * 0.12 * (j % 2 == 0 ? 1 : -1), SNOW, BLUE);
                    double ang = R.nextDouble() * Math.PI * 2;
                    double d = Math.sqrt(R.nextDouble()) * r;
                    Fx.sp(w, Particle.CLOUD, o.clone().add(Math.cos(ang) * d, 0, Math.sin(ang) * d), 2, 0.5, 0.3, 0.5, 0.01);
                });
            }
        }
    }

    private static void spear(Ctx c, int slot) {
        Player p = c.p;
        World w = p.getWorld();
        switch (slot) {
            case 1 -> {
                Location eye = p.getEyeLocation().subtract(0, 0.3, 0);
                Vector d = eye.getDirection().normalize();
                Vector side = Fx.side(Fx.flat(d));
                Vector up = side.clone().crossProduct(d).normalize();
                double len = c.range(5.5);
                for (double i = 0; i <= len; i += 0.25) {
                    double rad = 0.5 * (1 - i / len * 0.75);
                    for (int s = 0; s < 2; s++) {
                        double aa = i * 5 + s * Math.PI;
                        Location l = eye.clone().add(d.clone().multiply(i))
                            .add(side.clone().multiply(Math.cos(aa) * rad)).add(up.clone().multiply(Math.sin(aa) * rad));
                        dot(l, s == 0 ? ICE : SNOW, BLUE);
                    }
                }
                Fx.sp(w, Particle.END_ROD, eye.clone().add(d.clone().multiply(len)), 14, 0.2, 0.2, 0.2, 0.15);
            }
            case 2 -> {
                Location cur = p.getEyeLocation().subtract(0, 0.2, 0);
                Vector d = cur.getDirection().normalize();
                Vector side = Fx.side(Fx.flat(d));
                Vector up = side.clone().crossProduct(d).normalize();
                int max = (int) (c.range(28) / 1.8);
                every(1, max, t -> {
                    for (int s = 0; s < 3; s++) {
                        cur.add(d.clone().multiply(0.6));
                        if (!cur.getBlock().isPassable()) return;
                        double aa = (t * 3 + s) * 0.9;
                        for (int k = 0; k < 2; k++) {
                            double a2 = aa + k * Math.PI;
                            Location l = cur.clone().add(side.clone().multiply(Math.cos(a2) * 0.35)).add(up.clone().multiply(Math.sin(a2) * 0.35));
                            dot(l, k == 0 ? ICE : SNOW, BLUE);
                        }
                    }
                });
            }
            case 3 -> {
                Location origin = p.getLocation();
                spikes(origin, 3.5, 14, 3.0, 0.3);
                shockwave(origin, 3.5, 6);
                every(3, 12, t -> circle(origin, 2.5, t * 0.2));
            }
            default -> {
                Location eye = p.getEyeLocation();
                double reach = c.range(30);
                RayTraceResult rr = w.rayTraceBlocks(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true);
                Location hit = rr != null ? rr.getHitPosition().toLocation(w) : eye.clone().add(eye.getDirection().multiply(reach));
                Location g = Fx.ground(hit.clone().add(0, 1, 0), 20);
                Location center = g != null ? g : hit;
                double radius = c.range(5);
                every(4, 60, t -> {
                    circle(center, radius, t * 0.1);
                    for (int k = 0; k < 3; k++) {
                        double ang = R.nextDouble() * Math.PI * 2;
                        double dist = Math.sqrt(R.nextDouble()) * radius;
                        Location b = center.clone().add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist);
                        line(b.clone().add(0, 12, 0), b, 0.6, SNOW, CYAN);
                    }
                });
            }
        }
    }

    private static void trident(Ctx c, int slot) {
        Player p = c.p;
        World w = p.getWorld();
        switch (slot) {
            case 1 -> {
                Vector d = Fx.flat(p.getEyeLocation().getDirection());
                Vector side = Fx.side(d);
                Location cur = p.getLocation();
                int max = (int) c.range(18);
                every(1, max, t -> {
                    if (!Fx.advance(cur, d, 1.0)) return;
                    for (double s = -3; s <= 3; s += 0.5) {
                        double h = 1.3 + Math.sin(s * 1.2 + t * 0.6) * 0.5;
                        Location l = cur.clone().add(side.clone().multiply(s)).add(0, h, 0);
                        dot(l, CYAN, SNOW);
                        if (((int) (s * 2)) % 2 == 0) Fx.sp(w, Particle.SPLASH, l, 2, 0.1, 0.1, 0.1, 0.05);
                    }
                    Fx.sp(w, Particle.CLOUD, cur.clone().add(0, 1.5, 0), 3, 2.5, 0.3, 0.4, 0.01);
                });
            }
            case 2 -> {
                LivingEntity t0 = Fx.target(p, c.range(24));
                if (t0 == null) return;
                every(1, 18, t -> {
                    if (t0.isDead()) return;
                    Location a = p.getEyeLocation().subtract(0, 0.3, 0);
                    Location b = t0.getLocation().add(0, t0.getHeight() / 2, 0);
                    line(a, b, 0.45, CYAN, SNOW);
                    Vector dd = b.toVector().subtract(a.toVector());
                    double len = dd.length();
                    if (len > 0.5) {
                        dd.normalize();
                        Vector side = Fx.side(Fx.flat(dd));
                        for (double i = 0; i < len; i += 0.5) {
                            double aa = i * 2.2 + t * 0.8;
                            Location l = a.clone().add(dd.clone().multiply(i)).add(side.clone().multiply(Math.cos(aa) * 0.3)).add(0, Math.sin(aa) * 0.3, 0);
                            dot(l, ICE, BLUE);
                        }
                    }
                    if (t == 18) {
                        sphereDust(b, 1.2, 40, SNOW, ICE);
                        spikes(t0.getLocation(), 2.0, 8, 2.5, 0.5);
                    }
                });
            }
            case 3 -> {
                LivingEntity t0 = Fx.target(p, c.range(24));
                if (t0 == null) return;
                every(3, 90, t -> {
                    if (t0.isDead()) return;
                    Location m = t0.getLocation().add(0, t0.getHeight() / 2, 0);
                    sphereDust(m, 2.3, 36, ICE, SNOW);
                    for (int k = 0; k < 3; k++)
                        Fx.sp(w, Particle.END_ROD, m.clone().add((R.nextDouble() - 0.5) * 3, (R.nextDouble() - 0.5) * 3, (R.nextDouble() - 0.5) * 3), 1, 0, 0, 0, 0);
                    if (t == 87) {
                        sphereDust(m, 3.5, 70, SNOW, CYAN);
                        spikes(t0.getLocation(), 2.5, 10, 3.0, 0.5);
                    }
                });
            }
            default -> {
                Location o = p.getLocation();
                double r = c.range(12);
                every(1, 100, t -> {
                    funnel(o, 0.5, r, 5, t * 0.35, 18, CYAN, DEEP);
                    funnel(o, 0.5, r * 0.7, 4, t * 0.35 + 2.1, 14, SNOW, CYAN);
                    if (t % 5 == 0) ring(o.clone().add(0, 0.2, 0), r * (1 - (t % 25) / 25.0), 40, t * 0.2, CYAN, DEEP);
                    if (t == 100) {
                        shockwave(o, r * 0.7, 8);
                        sphereDust(o.clone().add(0, 1, 0), 3.5, 90, CYAN, SNOW);
                        spikes(o, r * 0.6, 22, 4.0, 0.5);
                    }
                });
            }
        }
    }
}
