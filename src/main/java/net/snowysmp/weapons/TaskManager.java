package net.snowysmp.weapons;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.Material;

import java.util.*;
import java.util.function.Predicate;

public final class TaskManager {
    private final SnowyWeapons pl;
    private final Map<WeaponType, Map<Integer, List<TaskDef>>> tasks = new EnumMap<>(WeaponType.class);

    public TaskManager(SnowyWeapons pl) { this.pl = pl; load(); }

    public void load() {
        tasks.clear();
        for (WeaponType w : WeaponType.values()) {
            Map<Integer, List<TaskDef>> byTier = new HashMap<>();
            ConfigurationSection sec = pl.getConfig().getConfigurationSection("weapons." + w.id + ".tasks");
            if (sec != null) {
                for (String k : sec.getKeys(false)) {
                    int tier;
                    try { tier = Integer.parseInt(k); } catch (NumberFormatException e) { continue; }
                    List<TaskDef> list = new ArrayList<>();
                    for (Map<?, ?> raw : sec.getMapList(k)) {
                        String type = String.valueOf(raw.get("type")).toUpperCase();
                        int amount = raw.get("amount") instanceof Number n ? n.intValue() : 1;
                        List<String> ents = new ArrayList<>();
                        if (raw.get("entities") instanceof List<?> l) for (Object o : l) ents.add(String.valueOf(o).toUpperCase());
                        String item = raw.get("item") == null ? null : String.valueOf(raw.get("item")).toUpperCase();
                        list.add(new TaskDef(type, amount, ents, item));
                    }
                    byTier.put(tier, list);
                }
            }
            tasks.put(w, byTier);
        }
    }

    public List<TaskDef> forTier(WeaponType w, int tier) {
        return tasks.getOrDefault(w, Map.of()).getOrDefault(tier, List.of());
    }

    public int required(TaskDef d, WeaponType w) {
        double mult = pl.getConfig().getDouble("rarity." + w.rarity.key() + ".task-multiplier", 1.0);
        return Math.max(1, (int) Math.ceil(d.amount() * mult));
    }

    public void onKill(Player killer, org.bukkit.entity.LivingEntity victim) {
        handle(killer, d -> d.matchesKill(victim), 1);
    }

    public void onCraft(Player p, Material result, int amount) {
        handle(p, d -> d.matchesCraft(result), amount);
    }

    private void handle(Player p, Predicate<TaskDef> match, int amount) {
        int slot = ItemFactory.findSlot(p);
        if (slot < 0) return;
        ItemStack it = p.getInventory().getItem(slot);
        WeaponType w = ItemFactory.typeOf(it);
        if (w == null) return;
        int tier = ItemFactory.tier(it);
        if (tier >= 5) return;
        List<TaskDef> list = forTier(w, tier + 1);
        if (list.isEmpty()) return;

        ItemMeta m = it.getItemMeta();
        PersistentDataContainer pdc = m.getPersistentDataContainer();
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            TaskDef d = list.get(i);
            if (!match.test(d)) continue;
            var key = ItemFactory.progressKey(tier + 1, i);
            int cur = pdc.getOrDefault(key, PersistentDataType.INTEGER, 0);
            int req = required(d, w);
            if (cur >= req) continue;
            pdc.set(key, PersistentDataType.INTEGER, Math.min(req, cur + amount));
            changed = true;
        }
        if (!changed) return;
        it.setItemMeta(m);

        boolean done = true;
        PersistentDataContainer after = it.getItemMeta().getPersistentDataContainer();
        for (int i = 0; i < list.size(); i++) {
            int cur = after.getOrDefault(ItemFactory.progressKey(tier + 1, i), PersistentDataType.INTEGER, 0);
            if (cur < required(list.get(i), w)) { done = false; break; }
        }
        if (done) {
            if (tier + 1 <= pl.progression.maxTier()) {
                ItemFactory.setTier(it, tier + 1);
                celebrate(p, w, tier + 1);
            } else {
                ItemFactory.refresh(it);
                p.sendMessage(ItemFactory.line("<yellow>Tier " + ItemFactory.ROMAN[tier] + " requirements complete! It unlocks on <white>Day "
                    + pl.progression.dayForTier(tier + 1) + "<yellow> (today is Day " + pl.progression.day() + ")."));
            }
        } else {
            ItemFactory.refresh(it);
            p.sendActionBar(ItemFactory.line("<aqua>" + w.display + " <gray>progress updated <dark_gray>(/snowy progress)"));
        }
        p.getInventory().setItem(slot, it);
    }

    /** Upgrades a weapon whose tasks are done once the daily tier cap allows it. */
    public void checkUpgrade(Player p) {
        int slot = ItemFactory.findSlot(p);
        if (slot < 0) return;
        ItemStack it = p.getInventory().getItem(slot);
        WeaponType w = ItemFactory.typeOf(it);
        if (w == null) return;
        int tier = ItemFactory.tier(it);
        if (tier >= 5 || tier + 1 > pl.progression.maxTier()) return;
        List<TaskDef> list = forTier(w, tier + 1);
        if (list.isEmpty()) return;
        PersistentDataContainer pdc = it.getItemMeta().getPersistentDataContainer();
        for (int i = 0; i < list.size(); i++) {
            int cur = pdc.getOrDefault(ItemFactory.progressKey(tier + 1, i), PersistentDataType.INTEGER, 0);
            if (cur < required(list.get(i), w)) return;
        }
        ItemFactory.setTier(it, tier + 1);
        p.getInventory().setItem(slot, it);
        celebrate(p, w, tier + 1);
    }

    private void celebrate(Player p, WeaponType w, int newTier) {
        p.showTitle(Title.title(
            ItemFactory.line("<aqua><bold>TIER " + ItemFactory.ROMAN[newTier - 1]),
            ItemFactory.line("<white>" + w.display + " <gray>is now <aqua>" + ItemFactory.TIER_NAMES[newTier - 1])));
        p.getWorld().playSound(p.getLocation(), "minecraft:ui.toast.challenge_complete", 1f, 1f);
        p.getWorld().spawnParticle(org.bukkit.Particle.SNOWFLAKE, p.getLocation().add(0, 1, 0), 60, 0.6, 0.8, 0.6, 0.05);
        if (newTier == 3) p.sendMessage(ItemFactory.line("<green>You unlocked <white>" + w.abilities[2] + "<green>! (Offhand + Right-click)"));
        if (newTier == 5) p.sendMessage(ItemFactory.line("<green>You unlocked <white>" + w.abilities[3] + "<green>! (Offhand + Sneak + Right-click)"));
    }
}
