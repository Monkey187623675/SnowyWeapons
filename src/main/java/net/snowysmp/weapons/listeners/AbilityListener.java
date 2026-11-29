package net.snowysmp.weapons.listeners;

import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.SnowyWeapons;
import net.snowysmp.weapons.WeaponType;
import net.snowysmp.weapons.abilities.Auras;
import net.snowysmp.weapons.abilities.Ctx;
import net.snowysmp.weapons.abilities.Vfx;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AbilityListener implements Listener {
    private static final int[] UNLOCK = {1, 1, 3, 5};
    private final SnowyWeapons pl;
    private final Map<UUID, Integer> lastInvClick = new HashMap<>();
    public AbilityListener(SnowyWeapons pl) { this.pl = pl; }

    // ---------- click weapons: right-click / sneak + right-click / offhand variants ----------
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        EquipmentSlot hand = e.getHand();
        if (hand == null) return;
        Player p = e.getPlayer();
        if (hand == EquipmentSlot.OFF_HAND && ItemFactory.isToken(p.getInventory().getItemInMainHand())) return;
        ItemStack it = hand == EquipmentSlot.HAND ? p.getInventory().getItemInMainHand() : p.getInventory().getItemInOffHand();
        WeaponType w = ItemFactory.typeOf(it);
        if (w == null || !w.clickAbilities()) return;   // the spear keeps vanilla right-click (lunge / jab)

        // let chests, doors, buttons etc. work normally when not sneaking
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && !p.isSneaking()) {
            Block b = e.getClickedBlock();
            if (b != null && b.getType().isInteractable()) return;
        }
        e.setUseItemInHand(Event.Result.DENY);
        e.setUseInteractedBlock(Event.Result.DENY);

        int slot = (hand == EquipmentSlot.HAND ? 1 : 3) + (p.isSneaking() ? 1 : 0);
        tryCast(p, w, it, slot);
    }

    // ---------- spear: F key = ability 1, Sneak+F = 2 ----------
    @EventHandler(priority = EventPriority.HIGH)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        ItemStack moving = e.getOffHandItem();   // the item that is moving into the offhand (= what was in the main hand)
        WeaponType w = ItemFactory.typeOf(moving);
        if (w == null || w.clickAbilities()) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        tryCast(p, w, moving, p.isSneaking() ? 2 : 1);
    }

    // ---------- spear: Q key = ability 3, Sneak+Q = 4 (weapons can't be thrown away) ----------
    @EventHandler
    public void onInvClick(InventoryClickEvent e) {
        lastInvClick.put(e.getWhoClicked().getUniqueId(), Bukkit.getCurrentTick());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent e) {
        ItemStack dropped = e.getItemDrop().getItemStack();
        WeaponType w = ItemFactory.typeOf(dropped);
        if (w == null || w.clickAbilities()) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        Integer last = lastInvClick.get(p.getUniqueId());
        if (last != null && Bukkit.getCurrentTick() - last <= 3) return;   // dropped from an inventory screen, not the Q key
        tryCast(p, w, dropped, p.isSneaking() ? 4 : 3);
    }

    // ---------- shared cast logic ----------
    private void tryCast(Player p, WeaponType w, ItemStack it, int slot) {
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

        Auras.cast(p, w, slot);
        try { Vfx.cast(ctx, slot); } catch (Exception ex) { pl.getLogger().warning("Visual error (" + key + "): " + ex); }
        double base = pl.abilityCooldownSeconds(w, slot);
        double reduce = 1 - pl.getConfig().getDouble("scaling.cooldown-reduction-per-tier", 0.04) * (tier - 1);
        double secs = base * Math.max(0.4, reduce) * pl.rarityMult(w, "cooldown-multiplier")
            * pl.getConfig().getDouble("weapons." + w.id + ".cooldown-multiplier", 1.0);
        pl.cooldowns.set(p.getUniqueId(), key, (long) (secs * 1000));
        p.sendActionBar(ItemFactory.line("<aqua>" + w.abilities[slot - 1] + "!"));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pl.cooldowns.clear(e.getPlayer().getUniqueId());
        lastInvClick.remove(e.getPlayer().getUniqueId());
    }
}
