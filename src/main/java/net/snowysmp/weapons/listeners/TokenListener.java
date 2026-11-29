package net.snowysmp.weapons.listeners;

import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.SnowyWeapons;
import net.snowysmp.weapons.WeaponType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Right-click a Frost Upgrade Token to raise your Snowy weapon by one tier. */
public final class TokenListener implements Listener {
    private final SnowyWeapons pl;
    public TokenListener(SnowyWeapons pl) { this.pl = pl; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        EquipmentSlot hand = e.getHand();
        if (hand == null) return;
        Player p = e.getPlayer();
        ItemStack token = hand == EquipmentSlot.HAND ? p.getInventory().getItemInMainHand() : p.getInventory().getItemInOffHand();
        if (!ItemFactory.isToken(token)) return;
        e.setCancelled(true);

        if (!pl.getConfig().getBoolean("tokens.enabled", true)) {
            p.sendActionBar(ItemFactory.line("<red>Upgrade tokens are disabled."));
            return;
        }
        int slot = ItemFactory.findSlot(p);
        if (slot < 0) {
            p.sendActionBar(ItemFactory.line("<red>You need a Snowy weapon in your inventory to use this."));
            return;
        }
        ItemStack weapon = p.getInventory().getItem(slot);
        WeaponType w = ItemFactory.typeOf(weapon);
        if (w == null) return;
        int tier = ItemFactory.tier(weapon);
        int max = Math.min(5, pl.getConfig().getInt("tokens.max-tier", 5));
        if (tier >= max) {
            p.sendActionBar(ItemFactory.line(tier >= 5
                ? "<light_purple>Your " + w.display + " is already fully awakened."
                : "<red>Tokens can only raise a weapon up to Tier " + ItemFactory.ROMAN[max - 1] + ". Complete its tasks for the rest."));
            return;
        }
        if (pl.getConfig().getBoolean("tokens.respect-day-cap", true) && tier + 1 > pl.progression.maxTier()) {
            p.sendActionBar(ItemFactory.line("<yellow>Tier " + ItemFactory.ROMAN[tier] + " unlocks on Day " + pl.progression.dayForTier(tier + 1)
                + " <gray>(today is Day " + pl.progression.day() + ")"));
            return;
        }

        ItemFactory.setTier(weapon, tier + 1);
        p.getInventory().setItem(slot, weapon);
        token.setAmount(token.getAmount() - 1);
        ItemStack left = token.getAmount() <= 0 ? null : token;
        if (hand == EquipmentSlot.HAND) p.getInventory().setItemInMainHand(left);
        else p.getInventory().setItemInOffHand(left);
        pl.tasks.celebrate(p, w, tier + 1);
    }
}
