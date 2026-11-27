package net.snowysmp.weapons.listeners;

import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.SnowyWeapons;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/** Weapons never drop on death; they come back on respawn. */
public final class SoulboundListener implements Listener {
    private final SnowyWeapons pl;
    private final Map<UUID, List<ItemStack>> saved = new HashMap<>();
    public SoulboundListener(SnowyWeapons pl) { this.pl = pl; }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (!pl.getConfig().getBoolean("spawn.soulbound", true) || e.getKeepInventory()) return;
        List<ItemStack> keep = new ArrayList<>();
        Iterator<ItemStack> it = e.getDrops().iterator();
        while (it.hasNext()) {
            ItemStack i = it.next();
            if (ItemFactory.typeOf(i) != null) { keep.add(i); it.remove(); }
        }
        if (!keep.isEmpty()) saved.put(e.getPlayer().getUniqueId(), keep);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        List<ItemStack> keep = saved.remove(e.getPlayer().getUniqueId());
        if (keep == null) return;
        pl.getServer().getScheduler().runTaskLater(pl, () -> {
            for (ItemStack i : keep) {
                var left = e.getPlayer().getInventory().addItem(i);
                left.values().forEach(x -> e.getPlayer().getWorld().dropItemNaturally(e.getPlayer().getLocation(), x));
            }
        }, 2L);
    }
}
