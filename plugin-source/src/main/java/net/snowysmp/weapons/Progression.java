package net.snowysmp.weapons;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/** Day-based tier caps (Day 1 = Tier I ... Day 5 = Tier V) and the one-of-each legendary registry. */
public final class Progression {
    private final SnowyWeapons pl;
    private final File file;
    private YamlConfiguration state;
    private LocalDate start;

    public Progression(SnowyWeapons pl) {
        this.pl = pl;
        this.file = new File(pl.getDataFolder(), "state.yml");
        load();
    }

    public void load() {
        state = YamlConfiguration.loadConfiguration(file);
        String s = pl.getConfig().getString("progression.start-date", "");
        if (s == null || s.isBlank()) s = state.getString("start-date", "");
        LocalDate d = null;
        try { if (s != null && !s.isBlank()) d = LocalDate.parse(s.trim()); } catch (Exception ignored) {}
        if (d == null) {
            d = today();
            state.set("start-date", d.toString());
            save();
        }
        start = d;
    }

    private ZoneId zone() {
        String z = pl.getConfig().getString("progression.timezone", "");
        try { return (z == null || z.isBlank()) ? ZoneId.systemDefault() : ZoneId.of(z.trim()); }
        catch (Exception e) { return ZoneId.systemDefault(); }
    }

    public LocalDate today() { return LocalDate.now(zone()); }
    public LocalDate startDate() { return start; }

    public void setStart(LocalDate d) {
        start = d;
        state.set("start-date", d.toString());
        save();
    }

    public boolean enabled() { return pl.getConfig().getBoolean("progression.enabled", true); }

    public int day() {
        return (int) Math.max(1, ChronoUnit.DAYS.between(start, today()) + 1);
    }

    private List<Integer> table() {
        List<Integer> l = pl.getConfig().getIntegerList("progression.max-tier-by-day");
        return l.isEmpty() ? List.of(1, 2, 3, 4, 5) : l;
    }

    /** Highest tier players may reach today. */
    public int maxTier() {
        if (!enabled()) return 5;
        List<Integer> t = table();
        return Math.max(1, Math.min(5, t.get(Math.min(day(), t.size()) - 1)));
    }

    /** The first day on which the given tier becomes reachable. */
    public int dayForTier(int tier) {
        List<Integer> t = table();
        for (int i = 0; i < t.size(); i++) if (t.get(i) >= tier) return i + 1;
        return t.size();
    }

    // ---- legendary registry: only ONE of each exists, handed out at events ----
    public String legendaryHolder(WeaponType w) {
        return state.getString("legendary." + w.id + ".holder", null);
    }

    public void setLegendaryHolder(WeaponType w, String name, UUID id) {
        state.set("legendary." + w.id + ".holder", name);
        state.set("legendary." + w.id + ".uuid", id.toString());
        save();
    }

    public void releaseLegendary(WeaponType w) {
        state.set("legendary." + w.id, null);
        save();
    }

    private void save() {
        try { state.save(file); } catch (IOException e) { pl.getLogger().warning("Could not save state.yml: " + e.getMessage()); }
    }
}
