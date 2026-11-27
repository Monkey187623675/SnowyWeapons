package net.snowysmp.weapons;

public enum Rarity {
    COMMON("Common", "<gray>"), LEGENDARY("Legendary", "<gold><bold>");
    public final String display, tag;
    Rarity(String display, String tag) { this.display = display; this.tag = tag; }
    public String key() { return name().toLowerCase(); }
}
