package net.snowysmp.weapons.abilities;

import net.snowysmp.weapons.WeaponType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class Ctx {
    public final Player p;
    public final WeaponType w;
    public final int tier;
    public final ItemStack item;
    private final double dmgMult, rangeMult;

    public Ctx(Player p, WeaponType w, int tier, ItemStack item, double dmgMult, double rangeMult) {
        this.p = p; this.w = w; this.tier = tier; this.item = item; this.dmgMult = dmgMult; this.rangeMult = rangeMult;
    }
    public double dmg(double base) { return base * dmgMult; }
    public double range(double base) { return base * rangeMult; }
    public int ticks(double seconds) { return (int) (seconds * 20); }
}
