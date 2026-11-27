package net.snowysmp.weapons;

import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.List;

public record TaskDef(String type, int amount, List<String> entities, String item) {

    public boolean matchesKill(LivingEntity v) {
        String n = v.getType().name();
        return switch (type) {
            case "KILL_MOB" -> v instanceof Mob;
            case "KILL_PLAYER" -> v instanceof Player;
            case "KILL_ENTITY", "BOSS" -> entities.contains(n);
            default -> false;
        };
    }

    public boolean matchesCraft(Material m) {
        return type.equals("CRAFT") && m.name().equals(item);
    }

    private static String pretty(String s) {
        String[] parts = s.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }

    public String describe(int required) {
        return switch (type) {
            case "KILL_MOB" -> "Kill " + required + " mobs";
            case "KILL_PLAYER" -> "Kill " + required + " players";
            case "KILL_ENTITY" -> "Kill " + required + " of: " + String.join(", ", entities.stream().map(TaskDef::pretty).toList());
            case "BOSS" -> "Defeat a boss: " + String.join(" / ", entities.stream().map(TaskDef::pretty).toList());
            case "CRAFT" -> "Craft " + required + " " + pretty(item == null ? "item" : item);
            default -> type;
        };
    }
}
