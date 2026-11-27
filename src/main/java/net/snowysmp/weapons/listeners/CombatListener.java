package net.snowysmp.weapons.listeners;

import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.Rarity;
import net.snowysmp.weapons.SnowyWeapons;
import net.snowysmp.weapons.WeaponType;
import net.snowysmp.weapons.abilities.Fx;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Passive on-hit effects and defensive passives. */
public final class CombatListener implements Listener {
    private final SnowyWeapons pl;
    private final Random rnd = new Random();
    private final Set<UUID> bleeding = new HashSet<>();

    public CombatListener(SnowyWeapons pl) { this.pl = pl; }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (Fx.inAbility) return;
        if (!(e.getDamager() instanceof Player p)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (!(e.getEntity() instanceof LivingEntity t)) return;
        ItemStack it = p.getInventory().getItemInMainHand();
        WeaponType w = ItemFactory.typeOf(it);
        if (w == null) return;
        int tier = ItemFactory.tier(it);

        double mult = (1 + pl.getConfig().getDouble("scaling.damage-per-tier", 0.15) * (tier - 1)) * pl.rarityMult(w, "damage-multiplier");
        double dmg = e.getDamage() * mult;

        switch (w) {
            case FROST_SWORD -> {
                Fx.slow(t, 40 + tier * 10, tier >= 3 ? 1 : 0);
                Fx.freeze(t, 30 + 10 * tier);
                if (tier >= 4 && t.isFrozen()) dmg += 4;
                t.getWorld().spawnParticle(Particle.SNOWFLAKE, t.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0.03);
            }
            case BLIZZARD_BLADE -> {
                if (p.isSprinting()) dmg += 3 + tier * 0.5;
                t.getWorld().spawnParticle(Particle.CLOUD, t.getLocation().add(0, 1, 0), 8, 0.3, 0.4, 0.3, 0.05);
                Fx.freeze(t, 40);
            }
            case GLACIER_AXE -> {
                if (t instanceof Player victim && victim.isBlocking()) {
                    victim.setCooldown(Material.SHIELD, 100 + tier * 20);
                    victim.clearActiveItem();
                }
                AttributeInstance armor = t.getAttribute(Attribute.ARMOR);
                if (armor != null && armor.getValue() >= 10) dmg += 2 + tier;
                t.getWorld().spawnParticle(Particle.BLOCK, t.getLocation().add(0, 1, 0), 12, 0.3, 0.4, 0.3, 0, Material.ICE.createBlockData());
            }
            case YETI_CLEAVER -> {
                Vector dir = p.getLocation().getDirection().setY(0);
                if (dir.lengthSquared() > 0.01) dir.normalize();
                Vector kb = dir.multiply(0.9 + tier * 0.1).setY(0.35);
                pl.getServer().getScheduler().runTask(pl, () -> t.setVelocity(t.getVelocity().add(kb)));
                bleed(t, 4 + tier / 2);
            }
            case ICICLE_SPEAR -> {
                if (p.isSprinting()) {
                    dmg += 3 + tier;
                    t.getWorld().spawnParticle(Particle.CRIT, t.getLocation().add(0, 1, 0), 15, 0.3, 0.4, 0.3, 0.3);
                }
            }
            case POLAR_TRIDENT -> {
                boolean wet = p.isInWater() || p.getWorld().hasStorm() || p.getLocation().getBlock().getTemperature() < 0.15;
                if (wet) dmg *= 1.25;
                Fx.slow(t, 30, 0);
                t.getWorld().spawnParticle(Particle.SPLASH, t.getLocation().add(0, 1, 0), 15, 0.3, 0.4, 0.3, 0.1);
            }
        }
        e.setDamage(dmg);
    }

    private void bleed(LivingEntity t, int times) {
        if (!bleeding.add(t.getUniqueId())) return;
        new org.bukkit.scheduler.BukkitRunnable() {
            int n = 0;
            @Override public void run() {
                if (t.isDead() || n++ >= times) { bleeding.remove(t.getUniqueId()); cancel(); return; }
                t.setNoDamageTicks(0);
                t.damage(1.0);
                t.getWorld().spawnParticle(Particle.BLOCK, t.getLocation().add(0, 1, 0), 10, 0.2, 0.4, 0.2, 0, Material.REDSTONE_BLOCK.createBlockData());
            }
        }.runTaskTimer(pl, 20L, 20L);
    }

    /** Fall damage handling, dodges, ability no-fall windows. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamaged(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL) {
            if (Fx.NOFALL.contains(p.getUniqueId())) { e.setCancelled(true); return; }
            if (holds(p, WeaponType.BLIZZARD_BLADE)) { e.setCancelled(true); return; }
            if (holds(p, WeaponType.ICICLE_SPEAR)) e.setDamage(e.getDamage() * 0.5);
            return;
        }
        if (holds(p, WeaponType.BLIZZARD_BLADE)
            && (e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK || e.getCause() == EntityDamageEvent.DamageCause.PROJECTILE)
            && rnd.nextDouble() < 0.12) {
            e.setCancelled(true);
            var l = p.getLocation().add(0, 1, 0);
            p.getWorld().spawnParticle(Particle.CLOUD, l, 25, 0.4, 0.6, 0.4, 0.05);
            p.getWorld().spawnParticle(Particle.SNOWFLAKE, l, 25, 0.4, 0.6, 0.4, 0.05);
            Fx.sound(l, "minecraft:entity.breeze.deflect", 1f, 1.3f);
            p.sendActionBar(ItemFactory.line("<white>Dodged!"));
        }
    }

    private boolean holds(Player p, WeaponType w) {
        return ItemFactory.typeOf(p.getInventory().getItemInMainHand()) == w || ItemFactory.typeOf(p.getInventory().getItemInOffHand()) == w;
    }
}
