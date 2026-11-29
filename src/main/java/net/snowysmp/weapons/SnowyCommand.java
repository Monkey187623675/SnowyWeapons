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
                boolean force = false;
                for (int i = 3; i < a.length; i++) {
                    if (a[i].equalsIgnoreCase("force")) force = true;
                    else try { tier = Integer.parseInt(a[i]); } catch (NumberFormatException ignored) {}
                }
                if (w.rarity == Rarity.LEGENDARY) {
                    String holder = pl.progression.legendaryHolder(w);
                    if (holder != null && !force) {
                        msg(s, "<red>Only one " + w.display + " exists and it was given to <white>" + holder
                            + "<red>. Use <white>/snowy legendary release " + w.id + "<red> if it was lost, or add <white>force<red>.");
                        return true;
                    }
                    pl.progression.setLegendaryHolder(w, t.getName(), t.getUniqueId());
                }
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
            case "token" -> {
                if (!admin) { msg(s, "<red>No permission."); return true; }
                if (a.length < 2) { msg(s, "<red>/snowy token <player> [amount]"); return true; }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) { msg(s, "<red>Unknown player."); return true; }
                int amt = 1;
                if (a.length > 2) try { amt = Math.max(1, Math.min(64, Integer.parseInt(a[2]))); } catch (NumberFormatException ignored) {}
                t.getInventory().addItem(ItemFactory.createToken(amt)).values().forEach(i -> t.getWorld().dropItemNaturally(t.getLocation(), i));
                msg(s, "<green>Gave " + amt + " Frost Upgrade Token(s) to " + t.getName());
            }
            case "recipe" -> {
                if (!pl.getConfig().getBoolean("tokens.enabled", true)) { msg(s, "<red>Upgrade tokens are disabled."); return true; }
                msg(s, "<aqua><bold>Frost Upgrade Token recipe <gray>(crafting table):");
                for (String row : pl.tokenShape()) msg(s, "<white>  " + row);
                for (var en : pl.tokenIngredients().entrySet()) msg(s, "<gray>  " + en.getKey() + " = <white>" + en.getValue());
                msg(s, "<gray>Right-click the token while carrying a Snowy weapon to raise it one tier.");
            }
            case "day" -> {
                msg(s, "<aqua>Day <white>" + pl.progression.day() + "<aqua> - weapons can reach up to <white>Tier "
                    + ItemFactory.ROMAN[pl.progression.maxTier() - 1] + "<aqua> (started " + pl.progression.startDate() + ").");
            }
            case "startday" -> {
                if (!admin) { msg(s, "<red>No permission."); return true; }
                if (a.length < 2) { msg(s, "<red>/snowy startday <today|yyyy-MM-dd>"); return true; }
                try {
                    java.time.LocalDate d = a[1].equalsIgnoreCase("today") ? pl.progression.today() : java.time.LocalDate.parse(a[1]);
                    pl.progression.setStart(d);
                    msg(s, "<green>Day 1 is now " + d + ". Today is Day " + pl.progression.day() + " (max Tier "
                        + ItemFactory.ROMAN[pl.progression.maxTier() - 1] + ").");
                } catch (Exception ex) { msg(s, "<red>Use a date like 2026-12-01, or 'today'."); }
            }
            case "legendary" -> {
                if (!admin) { msg(s, "<red>No permission."); return true; }
                if (a.length >= 3 && a[1].equalsIgnoreCase("release")) {
                    WeaponType w = WeaponType.byId(a[2]);
                    if (w == null || w.rarity != Rarity.LEGENDARY) { msg(s, "<red>Use blizzard_blade, polar_trident or whiteout_designator."); return true; }
                    pl.progression.releaseLegendary(w);
                    msg(s, "<green>" + w.display + " released - it can be given out again.");
                } else {
                    for (WeaponType w : WeaponType.values()) {
                        if (w.rarity != Rarity.LEGENDARY) continue;
                        String h = pl.progression.legendaryHolder(w);
                        msg(s, "<gold>" + w.display + "<gray>: " + (h == null ? "<green>not yet given out" : "held by <white>" + h));
                    }
                }
            }
            case "reload" -> {
                if (!admin) { msg(s, "<red>No permission."); return true; }
                pl.reload();
                msg(s, "<green>SnowyWeapons reloaded.");
            }
            default -> msg(s, "<gray>/snowy <progress|choose|day|recipe" + (admin ? "|give|settier|startday|legendary|reload" : "") + ">");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            out.addAll(List.of("progress", "choose", "day", "recipe"));
            if (s.hasPermission("snowy.admin")) out.addAll(List.of("give", "token", "settier", "startday", "legendary", "reload"));
        } else if (s.hasPermission("snowy.admin") && a.length == 2 && (a[0].equalsIgnoreCase("give") || a[0].equalsIgnoreCase("settier") || a[0].equalsIgnoreCase("token"))) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (s.hasPermission("snowy.admin") && a.length == 3 && a[0].equalsIgnoreCase("give")) {
            for (WeaponType w : WeaponType.values()) out.add(w.id);
        } else if (s.hasPermission("snowy.admin") && a.length == 2 && a[0].equalsIgnoreCase("legendary")) {
            out.add("release");
        } else if (s.hasPermission("snowy.admin") && a.length == 3 && a[0].equalsIgnoreCase("legendary")) {
            out.addAll(List.of("blizzard_blade", "polar_trident", "whiteout_designator"));
        } else if (s.hasPermission("snowy.admin") && a.length == 2 && a[0].equalsIgnoreCase("startday")) {
            out.add("today");
        } else if (s.hasPermission("snowy.admin") && a.length == 3 && a[0].equalsIgnoreCase("settier")) {
            out.addAll(List.of("1", "2", "3", "4", "5"));
        }
        String last = a.length == 0 ? "" : a[a.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
