package net.snowysmp.weapons;

import net.snowysmp.weapons.abilities.*;
import net.snowysmp.weapons.listeners.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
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
        abilities.put(WeaponType.WHITEOUT_DESIGNATOR, new WhiteoutDesignatorAbilities());

        var pm = getServer().getPluginManager();
        pm.registerEvents(new JoinListener(this), this);
        pm.registerEvents(new AbilityListener(this), this);
        pm.registerEvents(new CombatListener(this), this);
        pm.registerEvents(new ProgressListener(this), this);
        pm.registerEvents(new SoulboundListener(this), this);
        pm.registerEvents(new MiscListener(this), this);
        pm.registerEvents(new TokenListener(this), this);
        registerTokenRecipe();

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
        registerTokenRecipe();
    }

    public static final String TOKEN_RECIPE_KEY = "upgrade_token";

    /** Token recipe shape from config, falling back to the built-in default if the section is missing. */
    public List<String> tokenShape() {
        List<String> shape = getConfig().getStringList("tokens.recipe.shape");
        return shape.isEmpty() || tokenIngredientsRaw().isEmpty() ? List.of("BDB", "DND", "BDB") : shape;
    }

    private Map<String, String> tokenIngredientsRaw() {
        Map<String, String> map = new LinkedHashMap<>();
        ConfigurationSection ing = getConfig().getConfigurationSection("tokens.recipe.ingredients");
        if (ing != null) for (String k : ing.getKeys(false)) map.put(k, String.valueOf(ing.getString(k, "")));
        return map;
    }

    public Map<String, String> tokenIngredients() {
        Map<String, String> map = tokenIngredientsRaw();
        if (map.isEmpty() || getConfig().getStringList("tokens.recipe.shape").isEmpty()) {
            map = new LinkedHashMap<>();
            map.put("B", "BLUE_ICE");
            map.put("D", "DIAMOND");
            map.put("N", "NETHERITE_INGOT");
        }
        return map;
    }

    public void registerTokenRecipe() {
        NamespacedKey key = new NamespacedKey(this, TOKEN_RECIPE_KEY);
        Bukkit.removeRecipe(key);
        if (!getConfig().getBoolean("tokens.enabled", true)) return;
        List<String> shape = tokenShape();
        Map<String, String> ing = tokenIngredients();
        try {
            ShapedRecipe r = new ShapedRecipe(key, ItemFactory.createToken(1));
            r.shape(shape.toArray(new String[0]));
            for (Map.Entry<String, String> en : ing.entrySet()) {
                Material m = Material.matchMaterial(en.getValue());
                if (m == null || en.getKey().isEmpty()) { getLogger().warning("Unknown token ingredient for '" + en.getKey() + "' - recipe not registered."); return; }
                r.setIngredient(en.getKey().charAt(0), m);
            }
            Bukkit.addRecipe(r);
        } catch (Exception ex) {
            getLogger().warning("Could not register the token recipe: " + ex.getMessage());
        }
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
