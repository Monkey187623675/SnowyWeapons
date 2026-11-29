package net.snowysmp.weapons.listeners;

import net.snowysmp.weapons.SnowyWeapons;
import net.snowysmp.weapons.WeaponType;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;

public final class JoinListener implements Listener {
    private final SnowyWeapons pl;
    private final NamespacedKey received;

    public JoinListener(SnowyWeapons pl) {
        this.pl = pl;
        this.received = new NamespacedKey(pl, "received");
    }

    public static void markReceived(SnowyWeapons pl, Player p) {
        p.getPersistentDataContainer().set(new NamespacedKey(pl, "received"), PersistentDataType.BYTE, (byte) 1);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        pl.getServer().getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline()) return;
            if (pl.packHost() != null) pl.packHost().send(p);
            pl.tasks.checkUpgrade(p);
            p.discoverRecipe(new NamespacedKey(pl, SnowyWeapons.TOKEN_RECIPE_KEY));
            if (!pl.getConfig().getBoolean("spawn.give-on-first-join", true)) return;
            if (p.getPersistentDataContainer().has(received, PersistentDataType.BYTE)) return;
            if (SnowyWeapons.hasAnyWeapon(p)) { markReceived(pl, p); return; }
            if ("choose".equalsIgnoreCase(pl.getConfig().getString("spawn.mode", "random"))) {
                MiscListener.openChooser(p);
            } else {
                WeaponType w = pl.randomWeapon();
                pl.give(p, w, 1);
                markReceived(pl, p);
                p.sendMessage(net.snowysmp.weapons.ItemFactory.line("<aqua>You were granted the <white>" + w.display
                    + " <aqua>(" + w.rarity.display + ")! Use <white>/snowy progress <aqua>to see how to rank it up."));
                if (w.rarity == net.snowysmp.weapons.Rarity.LEGENDARY)
                    p.getServer().broadcast(net.snowysmp.weapons.ItemFactory.line("<gold>★ " + p.getName() + " received a LEGENDARY " + w.display + "!"));
            }
        }, 40L);
    }
}
