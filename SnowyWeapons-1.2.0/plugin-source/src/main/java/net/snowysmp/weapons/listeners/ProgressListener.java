package net.snowysmp.weapons.listeners;

import net.snowysmp.weapons.SnowyWeapons;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Feeds kills and crafts into the rank-up tasks. */
public final class ProgressListener implements Listener {
    private final SnowyWeapons pl;
    public ProgressListener(SnowyWeapons pl) { this.pl = pl; }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer == null || killer.equals(e.getEntity())) return;
        pl.tasks.onKill(killer, e.getEntity());
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        ItemStack result = e.getRecipe().getResult();
        if (result == null || result.getType() == Material.AIR) return;
        int perCraft = result.getAmount();
        int crafts = 1;
        if (e.getClick() == ClickType.SHIFT_LEFT || e.getClick() == ClickType.SHIFT_RIGHT) {
            crafts = java.util.Arrays.stream(e.getInventory().getMatrix())
                .filter(Objects::nonNull).filter(i -> i.getType() != Material.AIR)
                .mapToInt(ItemStack::getAmount).min().orElse(1);
        }
        pl.tasks.onCraft(p, result.getType(), perCraft * Math.max(1, crafts));
    }
}
