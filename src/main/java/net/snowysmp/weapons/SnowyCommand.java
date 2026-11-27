package net.snowysmp.weapons;

import net.snowysmp.weapons.listeners.MiscListener;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class SnowyCommand implements CommandExecutor, TabCompleter {
    private final SnowyWeapons pl;
    public SnowyCommand(SnowyWeapons pl) { this.pl = pl; }

    private void msg(CommandSender s, String m) { s.sendMessage(ItemFactory.line(m)); }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        String sub = a.length == 0 ? "progress" : a[0].toLowerCase();
        boolean admin = s.hasPermission("snowy.admin");
        switch (sub) {
            case "progress" -> {
                if (!(s instanceof Player p)) { msg(s, "<red>Players only."); return true; }
                int slot = ItemFactory.findSlot(p);
                if (slot < 0) { msg(p, "<red>You don't have a Snowy weapon."); return true; }
                ItemStack it = p.getInventory().getItem(slot);
                WeaponType w = ItemFactory.typeOf(it);
                int tier = ItemFactory.tier(it);
                msg(p, "<aqua><bold>" + w.display + "</bold> <gray>- Tier " + ItemFactory.ROMAN[tier - 1] + " " + ItemFactory.TIER_NAMES[tier - 1]);
                if (tier >= 5) { msg(p, "<light_purple>Fully awakened."); return true; }
                var pdc = it.getItemMeta().getPersistentDataContainer();
                List<TaskDef> list = pl.tasks.forTier(w, tier + 1);
                for (int i = 0; i < list.size(); i++) {
                    int req = pl.tasks.required(list.get(i), w);
                    int cur = pdc.getOrDefault(ItemFactory.progressKey(tier + 1, i), org.bukkit.persistence.PersistentDataType.INTEGER, 0);
                    msg(p, (cur >= req ? "<green>✔ " : "<gray>• ") + list.get(i).describe(req) + " <dark_gray>(" + Math.min(cur, req) + "/" + req + ")");
                }
            }
            case "choose" -> {
                if (!(s instanceof Player p)) { msg(s, "<red>Players only."); return true; }
                if (SnowyWeapons.hasAnyWeapon(p)) { msg(p, "<red>You already have a Snowy weapon."); return true; }
                MiscListener.openChooser(p);
            }
            case "give" -> {
                if (!admin) { msg(s, "<red>No permission."); return true; }
                if (a.length < 3) { msg(s, "<red>/snowy give <player> <weapon> [tier]"); return true; }
                Player t = Bukkit.getPlayerExact(a[1]);
                WeaponType w = WeaponType.byId(a[2]);
                if (t == null || w == null) { msg(s, "<red>Unknown player or weapon."); return true; }
                int tier = 1;
                if (a.length > 3) try { tier = Integer.parseInt(a[3]); } catch (NumberFormatException ignored) {}
                pl.give(t, w, Math.max(1, Math.min(5, tier)));
                msg(s, "<green>Gave " + w.display + " (Tier " + tier + ") to " + t.getName());
            }
            case "settier" -> {
                if (!admin) { msg(s, "<red>No permission."); return true; }
                if (a.length < 3) { msg(s, "<red>/snowy settier <player> <1-5>"); return true; }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) { msg(s, "<red>Unknown player."); return true; }
                int slot = ItemFactory.findSlot(t);
                if (slot < 0) { msg(s, "<red>That player has no Snowy weapon."); return true; }
                try {
                    ItemStack it = t.getInventory().getItem(slot);
                    ItemFactory.setTier(it, Integer.parseInt(a[2]));
                    t.getInventory().setItem(slot, it);
                    msg(s, "<green>Tier set.");
                } catch (NumberFormatException e) { msg(s, "<red>Tier must be 1-5."); }
            }
            case "reload" -> {
                if (!admin) { msg(s, "<red>No permission."); return true; }
                pl.reload();
                msg(s, "<green>SnowyWeapons reloaded.");
            }
            default -> msg(s, "<gray>/snowy <progress|choose" + (admin ? "|give|settier|reload" : "") + ">");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            out.addAll(List.of("progress", "choose"));
            if (s.hasPermission("snowy.admin")) out.addAll(List.of("give", "settier", "reload"));
        } else if (s.hasPermission("snowy.admin") && a.length == 2 && (a[0].equalsIgnoreCase("give") || a[0].equalsIgnoreCase("settier"))) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (s.hasPermission("snowy.admin") && a.length == 3 && a[0].equalsIgnoreCase("give")) {
            for (WeaponType w : WeaponType.values()) out.add(w.id);
        } else if (s.hasPermission("snowy.admin") && a.length == 3 && a[0].equalsIgnoreCase("settier")) {
            out.addAll(List.of("1", "2", "3", "4", "5"));
        }
        String last = a.length == 0 ? "" : a[a.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
