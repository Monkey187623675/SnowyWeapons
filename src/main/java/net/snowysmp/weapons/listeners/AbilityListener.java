package net.snowysmp.weapons.listeners;

import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.SnowyWeapons;
import net.snowysmp.weapons.WeaponType;
import net.snowysmp.weapons.abilities.Ctx;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class AbilityListener implements Listener {
    private static final int[] UNLOCK = {1, 1, 3, 5};
    private final SnowyWeapons pl;
    public AbilityListener(SnowyWeapons pl) { this.pl = pl; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        EquipmentSlot hand = e.getHand();
        if (hand == null) return;
        Player p = e.getPlayer();
        ItemStack it = hand == EquipmentSlot.HAND ? p.getInventory().getItemInMainHand() : p.getInventory().getItemInOffHand();
        WeaponType w = ItemFactory.typeOf(it);
        if (w == null) return;

        // let chests, doors, buttons etc. work normally when not sneaking
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && !p.isSneaking()) {
            Block b = e.getClickedBlock();
            if (b != null && b.getType().isInteractable()) return;
        }
        e.setUseItemInHand(Event.Result.DENY);
        e.setUseInteractedBlock(Event.Result.DENY);

        int slot = (hand == EquipmentSlot.HAND ? 1 : 3) + (p.isSneaking() ? 1 : 0);
        int tier = ItemFactory.tier(it);
        int need = UNLOCK[slot - 1];
        if (tier < need) {
            p.sendActionBar(ItemFactory.line("<red>" + w.abilities[slot - 1] + " unlocks at Tier " + ItemFactory.ROMAN[need - 1]));
            return;
        }

        String key = w.id + ":" + slot;
        long left = pl.cooldowns.remainingMs(p.getUniqueId(), key);
        if (left > 0) {
            p.sendActionBar(ItemFactory.line("<red>" + w.abilities[slot - 1] + " <gray>on cooldown: <white>" + String.format("%.1f", left / 1000.0) + "s"));
            return;
        }

        Ctx ctx = pl.ctx(p, w, it);
        boolean used;
        try {
            used = pl.abilities.get(w).cast(slot, ctx);
        } catch (Exception ex) {
            pl.getLogger().warning("Ability error (" + key + "): " + ex);
            return;
        }
        if (!used) return;

        double base = pl.abilityCooldownSeconds(w, slot);
        double reduce = 1 - pl.getConfig().getDouble("scaling.cooldown-reduction-per-tier", 0.04) * (tier - 1);
        double secs = base * Math.max(0.4, reduce) * pl.rarityMult(w, "cooldown-multiplier");
        pl.cooldowns.set(p.getUniqueId(), key, (long) (secs * 1000));
        p.sendActionBar(ItemFactory.line("<aqua>" + w.abilities[slot - 1] + "!"));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { pl.cooldowns.clear(e.getPlayer().getUniqueId()); }
}
