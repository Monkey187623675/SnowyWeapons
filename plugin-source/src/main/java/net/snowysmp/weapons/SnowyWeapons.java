package net.snowysmp.weapons;

import net.snowysmp.weapons.abilities.*;
import net.snowysmp.weapons.listeners.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

public final class SnowyWeapons extends JavaPlugin {
    private static SnowyWeapons inst;
    public static SnowyWeapons get() { return inst; }

    public TaskManager tasks;
    public Progression progression;
    public final Cooldowns cooldowns = new Cooldowns();
    public final Map<WeaponType, WeaponAbilities> abilities = new EnumMap<>(WeaponType.class);
    private PackHost packHost;

    @Override
    public void onEnable() {
        inst = this;
        saveDefaultConfig();
        ItemFactory.init(this);
        progression = new Progression(this);
        Fx.loadConfig();
        tasks = new TaskManager(this);

        abilities.put(WeaponType.FROST_SWORD, new FrostSwordAbilities());
        abilities.put(WeaponType.BLIZZARD_BLADE, new BlizzardBladeAbilities());
        abilities.put(WeaponType.GLACIER_AXE, new GlacierAxeAbilities());
        abilities.put(WeaponType.YETI_CLEAVER, new YetiCleaverAbilities());
        abilities.put(WeaponType.ICICLE_SPEAR, new IcicleSpearAbilities());
        abilities.put(WeaponType.POLAR_TRIDENT, new PolarTridentAbilities());

        var pm = getServer().getPluginManager();
        pm.registerEvents(new JoinListener(this), this);
        pm.registerEvents(new AbilityListener(this), this);
        pm.registerEvents(new CombatListener(this), this);
        pm.registerEvents(new ProgressListener(this), this);
        pm.registerEvents(new SoulboundListener(this), this);
        pm.registerEvents(new MiscListener(this), this);

        SnowyCommand cmd = new SnowyCommand(this);
        getCommand("snowy").setExecutor(cmd);
        getCommand("snowy").setTabCompleter(cmd);

        TempBlocks.start(this);
        new PassiveTask(this).runTaskTimer(this, 20L, 2L);

        packHost = new PackHost(this);
        packHost.start();
        getLogger().info("SnowyWeapons enabled.");
    }

    @Override
    public void onDisable() {
        TempBlocks.restoreAll();
        if (packHost != null) packHost.stop();
    }

    public PackHost packHost() { return packHost; }

    public void reload() {
        reloadConfig();
        tasks.load();
        progression.load();
        Fx.loadConfig();
    }

    // ---------- helpers ----------
    public double rarityMult(WeaponType w, String key) {
        return getConfig().getDouble("rarity." + w.rarity.key() + "." + key, 1.0);
    }

    public double abilityCooldownSeconds(WeaponType w, int slot) {
        String path = "weapons." + w.id + ".cooldowns.ability-" + slot;
        return getConfig().isSet(path) ? getConfig().getDouble(path) : getConfig().getDouble("cooldowns.ability-" + slot, 10);
    }

    public Ctx ctx(Player p, WeaponType w, ItemStack item) {
        int tier = ItemFactory.tier(item);
        double dmgPer = getConfig().getDouble("scaling.damage-per-tier", 0.15);
        double rngPer = getConfig().getDouble("scaling.range-per-tier", 0.12);
        double dmg = (1 + dmgPer * (tier - 1)) * rarityMult(w, "damage-multiplier")
            * getConfig().getDouble("weapons." + w.id + ".damage-multiplier", 1.0);
        double rng = 1 + rngPer * (tier - 1) + (w.rarity == Rarity.LEGENDARY ? 0.2 : 0);
        return new Ctx(p, w, tier, item, dmg, rng);
    }

    public void give(Player p, WeaponType w, int tier) {
        ItemStack it = ItemFactory.create(w, tier);
        var left = p.getInventory().addItem(it);
        left.values().forEach(i -> p.getWorld().dropItemNaturally(p.getLocation(), i));
    }

    public WeaponType randomWeapon() {
        // legendaries are event-only and never part of the random pool
        double total = 0;
        for (WeaponType w : WeaponType.values()) if (w.rarity == Rarity.COMMON) total += getConfig().getDouble("weapons." + w.id + ".weight", 10);
        double r = new Random().nextDouble() * total;
        for (WeaponType w : WeaponType.values()) {
            if (w.rarity != Rarity.COMMON) continue;
            r -= getConfig().getDouble("weapons." + w.id + ".weight", 10);
            if (r <= 0) return w;
        }
        return WeaponType.FROST_SWORD;
    }

    public static boolean hasAnyWeapon(Player p) {
        for (ItemStack i : p.getInventory().getContents()) if (ItemFactory.typeOf(i) != null) return true;
        return false;
    }

    public void sync(Runnable r) { Bukkit.getScheduler().runTask(this, r); }
}
