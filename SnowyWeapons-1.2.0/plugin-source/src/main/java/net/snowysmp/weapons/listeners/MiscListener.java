package net.snowysmp.weapons.listeners;

import net.kyori.adventure.text.Component;
import net.snowysmp.weapons.ItemFactory;
import net.snowysmp.weapons.Rarity;
import net.snowysmp.weapons.SnowyWeapons;
import net.snowysmp.weapons.TempBlocks;
import net.snowysmp.weapons.WeaponType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class MiscListener implements Listener {
    private final SnowyWeapons pl;
    public MiscListener(SnowyWeapons pl) { this.pl = pl; }

    private static final class Holder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }

    public static void openChooser(Player p) {
        Inventory inv = Bukkit.createInventory(new Holder(), 9, Component.text("Choose your weapon"));
        int slot = 1;
        for (WeaponType w : WeaponType.values()) if (w.rarity == Rarity.COMMON) inv.setItem(slot++, ItemFactory.create(w, 1));
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || !(e.getClickedInventory().getHolder() instanceof Holder)) return;
        ItemStack clicked = e.getCurrentItem();
        WeaponType w = ItemFactory.typeOf(clicked);
        if (w == null) return;
        p.closeInventory();
        if (SnowyWeapons.hasAnyWeapon(p)) return;
        pl.give(p, w, 1);
        JoinListener.markReceived(pl, p);
        p.sendMessage(ItemFactory.line("<aqua>You chose the <white>" + w.display + "<aqua>!"));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (TempBlocks.isTemp(e.getBlock())) e.setCancelled(true);
    }
}
