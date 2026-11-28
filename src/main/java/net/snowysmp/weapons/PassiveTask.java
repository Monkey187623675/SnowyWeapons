package net.snowysmp.weapons;

import net.snowysmp.weapons.abilities.Auras;
import net.snowysmp.weapons.abilities.Fx;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

/** Runs every 2 ticks: always-on passive effects for held weapons. */
public final class PassiveTask extends BukkitRunnable {
    private final SnowyWeapons pl;
    private int tick = 0;
    public PassiveTask(SnowyWeapons pl) { this.pl = pl; }

    @Override
    public void run() {
        tick++;
        for (Player p : pl.getServer().getOnlinePlayers()) {
            if (p.isDead()) continue;
            ItemStack main = p.getInventory().getItemInMainHand();
            ItemStack off = p.getInventory().getItemInOffHand();
            WeaponType wm = ItemFactory.typeOf(main), wo = ItemFactory.typeOf(off);
            if (tick % 2 == 0) {
                if (wm != null) Auras.hold(p, wm, ItemFactory.tier(main), tick / 2);
                else if (wo != null) Auras.hold(p, wo, ItemFactory.tier(off), tick / 2);
            }
            if (tick % 100 == 0) pl.tasks.checkUpgrade(p);
            if (wm == WeaponType.BLIZZARD_BLADE) blade(p, ItemFactory.tier(main));
            else if (wo == WeaponType.BLIZZARD_BLADE) blade(p, ItemFactory.tier(off));
            if (wm == WeaponType.POLAR_TRIDENT) trident(p, ItemFactory.tier(main));
            else if (wo == WeaponType.POLAR_TRIDENT) trident(p, ItemFactory.tier(off));
        }
    }

    private void blade(Player p, int tier) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 30, tier >= 3 ? 1 : 0, true, false));
        var l = p.getLocation();
        if (p.isSprinting()) {
            Fx.sp(p.getWorld(), Particle.SNOWFLAKE, l, 6, 0.25, 0.1, 0.25, 0.01);
            Fx.sp(p.getWorld(), Particle.CLOUD, l, 2, 0.2, 0.05, 0.2, 0.01);
        }
        if (tick % 3 == 0) {  // legendary aura
            double a = tick * 0.35;
            Fx.sp(p.getWorld(), Particle.SNOWFLAKE, l.clone().add(Math.cos(a) * 0.8, 1 + Math.sin(a * 0.5) * 0.6, Math.sin(a) * 0.8), 1, 0, 0, 0, 0);
        }
    }

    private void trident(Player p, int tier) {
        var l = p.getLocation();
        p.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 60, 0, true, false));
        if (p.isInWater()) p.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 40, 1, true, false));
        // freeze water under and around the player into temporary ice
        if (tick % 2 == 0) {
            Block under = l.clone().subtract(0, 1, 0).getBlock();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                Block b = under.getRelative(dx, 0, dz);
                if (b.getType() == Material.WATER && b.getRelative(0, 1, 0).getType().isAir()) TempBlocks.set(b, Material.ICE, 80);
            }
        }
        if (tick % 3 == 0) {  // legendary aura
            double a = tick * 0.3;
            Fx.sp(p.getWorld(), Particle.CLOUD, l.clone().add(Math.cos(a) * 0.9, 0.2, Math.sin(a) * 0.9), 1, 0.05, 0.05, 0.05, 0);
            Fx.sp(p.getWorld(), Particle.SNOWFLAKE, l.clone().add(0, 1, 0), 1, 0.5, 0.6, 0.5, 0.01);
        }
        if (tick % 10 == 0) {  // chill aura
            double r = 4 + tier * 0.4;
            for (LivingEntity e : Fx.near(p, l, r)) Fx.slow(e, 40, 0);
        }
    }
}
