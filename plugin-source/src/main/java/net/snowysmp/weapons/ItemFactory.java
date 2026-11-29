package net.snowysmp.weapons;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class ItemFactory {
    private ItemFactory() {}

    public static final MiniMessage MM = MiniMessage.miniMessage();
    public static final String[] TIER_NAMES = {"Dormant", "Awakened", "Empowered", "Ascended", "Mythic"};
    public static final String[] ROMAN = {"I", "II", "III", "IV", "V"};
    private static final String[] INPUTS = {"Right-click", "Sneak + Right-click", "Offhand Right-click", "Offhand Sneak + Right-click"};
    private static final String[] SPEAR_INPUTS = {"F key (swap hands)", "Sneak + F", "Q key (drop)", "Sneak + Q"};
    private static final int[] UNLOCK = {1, 1, 3, 5};

    private static SnowyWeapons pl;
    private static NamespacedKey WEAPON, TIER, TOKEN;

    public static void init(SnowyWeapons p) {
        pl = p;
        WEAPON = new NamespacedKey(p, "weapon");
        TIER = new NamespacedKey(p, "tier");
        TOKEN = new NamespacedKey(p, "token");
    }

    /** Craftable upgrade token. Base is a rabbit foot (no crafting uses) shown with a prismarine-crystal model. */
    public static ItemStack createToken(int amount) {
        ItemStack it = new ItemStack(Material.RABBIT_FOOT, Math.max(1, amount));
        ItemMeta m = it.getItemMeta();
        m.getPersistentDataContainer().set(TOKEN, PersistentDataType.BYTE, (byte) 1);
        m.displayName(line("<aqua><bold>Frost Upgrade Token"));
        m.lore(List.of(
            line("<gray>Right-click while carrying a Snowy weapon"),
            line("<gray>to raise it by <white>one tier<gray>."),
            line(""),
            line("<dark_aqua>Consumed on use")));
        m.setItemModel(NamespacedKey.fromString("minecraft:prismarine_crystals"));
        m.setEnchantmentGlintOverride(true);
        it.setItemMeta(m);
        return it;
    }

    public static boolean isToken(ItemStack it) {
        return it != null && it.getType() == Material.RABBIT_FOOT && it.hasItemMeta()
            && it.getItemMeta().getPersistentDataContainer().has(TOKEN, PersistentDataType.BYTE);
    }

    public static NamespacedKey progressKey(int tier, int idx) {
        return new NamespacedKey(pl, "t" + tier + "_" + idx);
    }

    public static Component line(String mini) {
        return MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
    }

    public static ItemStack create(WeaponType w, int tier) {
        ItemStack it = new ItemStack(w.base);
        ItemMeta m = it.getItemMeta();
        PersistentDataContainer pdc = m.getPersistentDataContainer();
        pdc.set(WEAPON, PersistentDataType.STRING, w.id);
        pdc.set(TIER, PersistentDataType.INTEGER, tier);
        m.setUnbreakable(true);
        m.setItemModel(NamespacedKey.fromString("snowy:" + w.id));
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
        if (w.rarity == Rarity.LEGENDARY) m.setEnchantmentGlintOverride(true);
        it.setItemMeta(m);
        refresh(it);
        return it;
    }

    public static WeaponType typeOf(ItemStack it) {
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(WEAPON, PersistentDataType.STRING);
        return WeaponType.byId(id);
    }

    public static int tier(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return 1;
        Integer t = it.getItemMeta().getPersistentDataContainer().get(TIER, PersistentDataType.INTEGER);
        return t == null ? 1 : Math.max(1, Math.min(5, t));
    }

    public static void setTier(ItemStack it, int tier) {
        ItemMeta m = it.getItemMeta();
        m.getPersistentDataContainer().set(TIER, PersistentDataType.INTEGER, Math.max(1, Math.min(5, tier)));
        it.setItemMeta(m);
        refresh(it);
    }

    /** Slot index of the player's best weapon: main hand, offhand, then the rest of the inventory. -1 if none. */
    public static int findSlot(Player p) {
        PlayerInventory inv = p.getInventory();
        if (typeOf(inv.getItemInMainHand()) != null) return inv.getHeldItemSlot();
        if (typeOf(inv.getItemInOffHand()) != null) return 40;
        for (int i = 0; i < 36; i++) if (typeOf(inv.getItem(i)) != null) return i;
        return -1;
    }

    public static void refresh(ItemStack it) {
        WeaponType w = typeOf(it);
        if (w == null) return;
        int tier = tier(it);
        ItemMeta m = it.getItemMeta();
        PersistentDataContainer pdc = m.getPersistentDataContainer();

        String nameTag = w.rarity == Rarity.LEGENDARY ? "<gold><bold>" : "<color:" + w.color + "><bold>";
        m.displayName(line(nameTag + w.display));

        List<Component> lore = new ArrayList<>();
        lore.add(line(w.rarity.tag + w.rarity.display + "<reset> <dark_gray>|</dark_gray> <aqua>Tier " + ROMAN[tier - 1] + " " + TIER_NAMES[tier - 1]));
        if (w.rarity == Rarity.LEGENDARY) lore.add(line("<gold>★ Event exclusive - only one exists"));
        String[] inputs = w.clickAbilities() ? INPUTS : SPEAR_INPUTS;
        lore.add(line(""));
        lore.add(line("<aqua>Passive: <white>" + w.passive));
        lore.add(line("<gray>" + w.passiveDesc));
        lore.add(line(""));
        for (int i = 0; i < 4; i++) {
            boolean open = tier >= UNLOCK[i];
            String col = open ? "<green>" : "<dark_gray>";
            String lock = open ? "" : " <red>(Unlocks at Tier " + ROMAN[UNLOCK[i] - 1] + ")";
            lore.add(line(col + "▶ " + inputs[i] + ": <white>" + (open ? "" : "<dark_gray>") + w.abilities[i] + lock));
        }
        if (tier < 5) {
            lore.add(line(""));
            lore.add(line("<yellow>Next rank: <white>Tier " + ROMAN[tier] + " " + TIER_NAMES[tier]));
            List<TaskDef> tasks = pl.tasks.forTier(w, tier + 1);
            for (int i = 0; i < tasks.size(); i++) {
                TaskDef d = tasks.get(i);
                int req = pl.tasks.required(d, w);
                int cur = pdc.getOrDefault(progressKey(tier + 1, i), PersistentDataType.INTEGER, 0);
                boolean done = cur >= req;
                lore.add(line((done ? "<green>✔ " : "<gray>• ") + d.describe(req) + " <dark_gray>(" + Math.min(cur, req) + "/" + req + ")"));
            }
        } else {
            lore.add(line(""));
            lore.add(line("<light_purple>✦ Fully awakened ✦"));
        }
        m.lore(lore);
        it.setItemMeta(m);
    }
}
