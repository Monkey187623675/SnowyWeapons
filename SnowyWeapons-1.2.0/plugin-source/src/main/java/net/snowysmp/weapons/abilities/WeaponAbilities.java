package net.snowysmp.weapons.abilities;

public interface WeaponAbilities {
    /** @return true if the ability was actually used (starts the cooldown). */
    boolean cast(int slot, Ctx c);
}
