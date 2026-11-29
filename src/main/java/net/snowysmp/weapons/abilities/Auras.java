package net.snowysmp.weapons.abilities;

import net.snowysmp.weapons.Rarity;
import net.snowysmp.weapons.WeaponType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Ambient auras, cast bursts and hit effects. Density is scaled by effects.particle-multiplier. */
public final class Auras {
    private Auras() {}

    private static int rgb(WeaponType w) { return Integer.parseInt(w.color.substring(1), 16); }

    private static Location hand(Player p) {
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection();
        Vector side = Fx.side(Fx.flat(d));
        return eye.clone().add(d.clone().multiply(0.7)).add(side.multiply(0.4)).subtract(0, 0.5, 0);
    }

    /** Called every few ticks while a weapon is held. t counts calls. */
    public static void hold(Player p, WeaponType w, int tier, int t) {
        World wd = p.getWorld();
        Location h = hand(p);
        Location body = p.getLocation();
        int rgb = rgb(w);
        int n = 1 + tier / 2;
        double a = t * 0.7;

        switch (w) {
            case FROST_SWORD -> {
                for (int i = 0; i < n; i++) {
                    double aa = a + i * 2.1;
                    Fx.sp(wd, Particle.SNOWFLAKE, h.clone().add(Math.cos(aa) * 0.35, Math.sin(aa * 0.5) * 0.4, Math.sin(aa) * 0.35), 1, 0, 0, 0, 0);
                }
                Fx.dust(h, rgb, 1.0f, n, 0.25);
                if (t % 3 == 0) Fx.sp(wd, Particle.END_ROD, h, 1, 0.25, 0.4, 0.25, 0.01);
                if (tier >= 4 && t % 4 == 0) Fx.sp(wd, Particle.SNOWFLAKE, body.clone().add(0, 1, 0), 3, 0.6, 0.8, 0.6, 0.01);
            }
            case BLIZZARD_BLADE -> {
                for (int arm = 0; arm < 3; arm++) {
                    double ang = a * 0.6 + arm * 2.09;
                    double y = 0.2 + ((t * 0.08 + arm * 0.6) % 2.0);
                    Fx.sp(wd, Particle.SNOWFLAKE, body.clone().add(Math.cos(ang) * 0.9, y, Math.sin(ang) * 0.9), 1, 0, 0, 0, 0);
                }
                Fx.sp(wd, Particle.CLOUD, h, n, 0.15, 0.15, 0.15, 0.01);
                Fx.dust(h, rgb, 1.2f, n, 0.3);
                if (t % 4 == 0) Fx.sp(wd, Particle.END_ROD, h, 2, 0.3, 0.3, 0.3, 0.02);
                if (t % 6 == 0) Fx.ring(body.clone().add(0, 0.1, 0), 1.2, Particle.SNOWFLAKE, 10);
            }
            case GLACIER_AXE -> {
                Fx.sp(wd, Particle.BLOCK, h, n, 0.2, 0.2, 0.2, 0, Material.ICE.createBlockData());
                Fx.sp(wd, Particle.SNOWFLAKE, h, n, 0.25, 0.3, 0.25, 0.01);
                Fx.dust(h, rgb, 1.0f, n, 0.2);
                if (t % 5 == 0) Fx.sp(wd, Particle.END_ROD, h, 1, 0.2, 0.2, 0.2, 0.01);
            }
            case YETI_CLEAVER -> {
                Fx.sp(wd, Particle.WHITE_ASH, body.clone().add(0, 1, 0), 2 * n, 0.6, 0.8, 0.6, 0.01);
                Fx.sp(wd, Particle.BLOCK, h, n, 0.2, 0.2, 0.2, 0, Material.SNOW_BLOCK.createBlockData());
                if (t % 6 == 0) Fx.sp(wd, Particle.CLOUD, p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(0.4)), 3, 0.1, 0.05, 0.1, 0.02);
                Fx.dust(h, rgb, 1.0f, n, 0.2);
            }
            case ICICLE_SPEAR -> {
                Vector d = p.getEyeLocation().getDirection();
                for (int i = 0; i < 3; i++) Fx.sp(wd, Particle.END_ROD, h.clone().add(d.clone().multiply(0.4 * i)), 1, 0.02, 0.02, 0.02, 0);
                Fx.dust(h, rgb, 1.0f, n, 0.2);
                if (t % 4 == 0) Fx.sp(wd, Particle.SNOWFLAKE, h, 3, 0.3, 0.3, 0.3, 0.01);
            }
            case WHITEOUT_DESIGNATOR -> {
                double sa = t * 0.5;   // little satellite orbiting above the player
                Location sat = body.clone().add(Math.cos(sa) * 0.9, 2.5 + Math.sin(sa * 0.7) * 0.2, Math.sin(sa) * 0.9);
                Fx.sp(wd, Particle.END_ROD, sat, 1, 0, 0, 0, 0);
                Fx.dust(sat, rgb, 1.0f, 1, 0.02);
                Fx.sp(wd, Particle.SNOWFLAKE, h, n, 0.2, 0.25, 0.2, 0.01);
                if (t % 8 == 0) Fx.sp(wd, Particle.CLOUD, h, 2, 0.1, 0.1, 0.1, 0.01);
            }
            case POLAR_TRIDENT -> {
                for (int i = 0; i < n; i++) {
                    double aa = a + i * 2.5;
                    Fx.dust(h.clone().add(Math.cos(aa) * 0.4, Math.sin(aa) * 0.3, Math.sin(aa) * 0.4), rgb, 1.1f, 1, 0.02);
                }
                Fx.sp(wd, Particle.SPLASH, h, n, 0.2, 0.2, 0.2, 0.1);
                if (t % 5 == 0) Fx.sp(wd, Particle.CLOUD, body.clone().add(0, 0.2, 0), 3, 0.5, 0.05, 0.5, 0.01);
                if (t % 8 == 0) Fx.ring(body.clone().add(0, 0.1, 0), 1.1, Particle.SPLASH, 12);
            }
        }
        if (w.rarity == Rarity.LEGENDARY && t % 4 == 0)
            Fx.ring(body.clone().add(0, 0.1, 0), 1.0 + 0.2 * Math.sin(t * 0.3), Particle.END_ROD, 12);
    }

    /** Burst when an ability is cast. slot 1-4: bigger each time. */
    public static void cast(Player p, WeaponType w, int slot) {
        World wd = p.getWorld();
        Location h = hand(p);
        Location feet = p.getLocation().add(0, 0.15, 0);
        int rgb = rgb(w);
        Fx.sp(wd, Particle.END_ROD, h, 8 * slot, 0.3, 0.3, 0.3, 0.06);
        Fx.sp(wd, Particle.SNOWFLAKE, h, 12 * slot, 0.4, 0.4, 0.4, 0.05);
        Fx.dust(h, rgb, 1.5f, 10 * slot, 0.5);
        for (int i = 1; i <= 2; i++) Fx.ring(feet, 0.8 + 0.6 * slot * i / 2.0, Particle.SNOWFLAKE, 10 + 6 * slot);
        Fx.ring(feet, 1.0 + 0.5 * slot, Particle.END_ROD, 14 + 6 * slot);
        if (slot >= 3) {
            for (double y = 0; y < 3.2; y += 0.25) {
                Fx.sp(wd, Particle.END_ROD, feet.clone().add(0, y, 0), 2, 0.25, 0.05, 0.25, 0.01);
                Fx.dust(feet.clone().add(0, y, 0), rgb, 1.3f, 3, 0.3);
            }
        }
        if (slot == 4) {
            Fx.sp(wd, Particle.FIREWORK, p.getLocation().add(0, 1, 0), 40, 0.6, 0.9, 0.6, 0.12);
            Fx.ring(feet, 4.0, Particle.CLOUD, 40);
            Fx.ring(feet.clone().add(0, 0.4, 0), 3.0, Particle.SNOWFLAKE, 36);
        }
    }

    /** Extra flair on a melee hit. */
    public static void hit(Player p, LivingEntity t, WeaponType w, int tier) {
        World wd = t.getWorld();
        Location c = t.getLocation().add(0, t.getHeight() / 2, 0);
        int rgb = rgb(w);
        int n = 8 + tier * 2;
        Fx.dust(c, rgb, 1.3f, n, 0.4);
        Fx.sp(wd, Particle.CRIT, c, n, 0.4, 0.4, 0.4, 0.2);
        switch (w) {
            case FROST_SWORD -> Fx.sp(wd, Particle.SNOWFLAKE, c, 15, 0.4, 0.5, 0.4, 0.05);
            case BLIZZARD_BLADE -> { Fx.sp(wd, Particle.CLOUD, c, 8, 0.3, 0.4, 0.3, 0.05); Fx.sp(wd, Particle.END_ROD, c, 8, 0.4, 0.5, 0.4, 0.08); }
            case GLACIER_AXE -> Fx.sp(wd, Particle.BLOCK, c, 18, 0.4, 0.5, 0.4, 0, Material.ICE.createBlockData());
            case YETI_CLEAVER -> { Fx.sp(wd, Particle.WHITE_ASH, c, 12, 0.4, 0.5, 0.4, 0.02); Fx.sp(wd, Particle.BLOCK, c, 10, 0.3, 0.4, 0.3, 0, Material.SNOW_BLOCK.createBlockData()); }
            case ICICLE_SPEAR -> Fx.sp(wd, Particle.END_ROD, c, 10, 0.3, 0.4, 0.3, 0.1);
            case POLAR_TRIDENT -> Fx.sp(wd, Particle.SPLASH, c, 18, 0.4, 0.5, 0.4, 0.1);
            case WHITEOUT_DESIGNATOR -> { Fx.sp(wd, Particle.SNOWFLAKE, c, 14, 0.4, 0.5, 0.4, 0.05); Fx.sp(wd, Particle.END_ROD, c, 6, 0.3, 0.4, 0.3, 0.08); }
        }
        Vfx.ring(t.getLocation().add(0, 0.1, 0), 0.9, 14, 0, Vfx.ICE, Vfx.SNOW);
        if (tier >= 4) Fx.sp(wd, Particle.SWEEP_ATTACK, c, 1, 0, 0, 0, 0);
        if (tier >= 5) Vfx.circle(t.getLocation(), 1.4, 0);
    }
}
