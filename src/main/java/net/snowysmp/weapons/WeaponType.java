package net.snowysmp.weapons;

import org.bukkit.Material;

public enum WeaponType {
    FROST_SWORD("frost_sword", "Frost Sword", Rarity.COMMON, Material.DIAMOND_SWORD, "#8fdcf5",
        "Frostbite", "Hits apply frost (freezing). Tier IV: bonus damage to frozen foes.",
        new String[]{"Frost Wave", "Snow Roller", "Frost Nova", "Blizzard Throw"}),
    BLIZZARD_BLADE("blizzard_blade", "Blizzard Blade", Rarity.LEGENDARY, Material.DIAMOND_SWORD, "#e8f6ff",
        "Stormwalker", "Speed, no fall damage, snow trail, dodge chance, sprint-hit bonus.",
        new String[]{"Triple Gale", "Phantom Cut", "Blizzard Tornado", "Winter's Wrath"}),
    GLACIER_AXE("glacier_axe", "Glacier Axe", Rarity.COMMON, Material.DIAMOND_AXE, "#7fb4ff",
        "Shieldbreaker", "Disables shields longer and deals bonus damage to armored targets.",
        new String[]{"Ice Chop", "Glacial Slam", "Ice Wall", "Fault Line"}),
    YETI_CLEAVER("yeti_cleaver", "Yeti Cleaver", Rarity.COMMON, Material.DIAMOND_AXE, "#d6e4ff",
        "Maul", "Hits make enemies bleed.",
        new String[]{"Savage Swing", "Yeti Roar", "Bonecrusher Charge", "Avalanche"}),
    ICICLE_SPEAR("icicle_spear", "Icicle Spear", Rarity.COMMON, spearMaterial(), "#9ad7ff",
        "Lunge", "Bonus damage on sprint-hits and reduced fall damage.",
        new String[]{"Piercing Thrust", "Icicle Throw", "Frost Vault", "Frozen Volley"}),
    POLAR_TRIDENT("polar_trident", "Polar Trident", Rarity.LEGENDARY, Material.DIAMOND_SWORD, "#5ee6ff",
        "Permafrost", "Freezes water you walk on, water breathing, chill aura, bonus damage in water/rain/snow.",
        new String[]{"Glacier Wave", "Ice Harpoon", "Frozen Cage", "Leviathan Maelstrom"}),
    WHITEOUT_DESIGNATOR("whiteout_designator", "Whiteout Designator", Rarity.LEGENDARY, Material.DIAMOND_SWORD, "#bfe9ff",
        "Uplink", "Hits lock onto enemies for 6s: they glow and take 10% more damage from you.",
        new String[]{"Snowfall Strike", "Cold Front", "Whiteout Barrage", "Orbital Blizzard"});

    public final String id, display, color, passive, passiveDesc;
    public final Rarity rarity;
    public final Material base;
    public final String[] abilities;

    WeaponType(String id, String display, Rarity rarity, Material base, String color,
               String passive, String passiveDesc, String[] abilities) {
        this.id = id; this.display = display; this.rarity = rarity; this.base = base;
        this.color = color; this.passive = passive; this.passiveDesc = passiveDesc; this.abilities = abilities;
    }

    private static Material spearMaterial() {
        Material m = Material.matchMaterial("DIAMOND_SPEAR");
        return m != null ? m : Material.DIAMOND_SWORD;
    }

    /** The spear keeps vanilla right-click (lunge/jab), so its abilities use the F and Q keys instead. */
    public boolean clickAbilities() { return this != ICICLE_SPEAR; }

    public static WeaponType byId(String id) {
        if (id == null) return null;
        for (WeaponType w : values()) if (w.id.equalsIgnoreCase(id)) return w;
        return null;
    }
}
