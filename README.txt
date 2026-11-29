SNOWY WEAPONS 1.3.0  -  Whiteout Designator
============================================
NEW LEGENDARY: WHITEOUT DESIGNATOR  (event-only, only one exists)
  Give it:   /snowy give <player> whiteout_designator      Release if lost: /snowy legendary release whiteout_designator
  Passive, Uplink: hits lock a target for 6s (glowing) and you deal +10% damage to locked targets.
  Controls (same as your swords/axes):
    Right-click ............ Snowfall Strike   - telegraphed (3s) sky strike, blizzard zone r5 for 6s
    Sneak+Right-click ...... Cold Front        - a snow cloud drifts forward for 8s, freezing what it passes
    Offhand Right-click .... Whiteout Barrage  - 5 telegraphed strikes in a line (Tier III)
    Offhand Sneak+Right-click Orbital Blizzard - 5s warning with chat coordinates, r15 whiteout for 12s (Tier V, 5 min cooldown)
  Every strike: warning rune circle + sky beam -> impact -> whiteout zone.
  Zone: snow layers on the ground, ice over water, snowfall, frost build-up; at full frost the target is frozen 1.5s,
  then immune to freezing for 5s (no stunlock). Light damage over time. NO knockback.
  Snow/ice are temporary blocks that restore the original block and melt from the outside in. Chests, spawners and lava untouched.
  Config: designator.disabled-worlds (list worlds where it does nothing), cooldowns under weapons.whiteout_designator.
  NOT included: claim / WorldGuard region checks.

UPDATING - THIS ONE CHANGES THE RESOURCE PACK TOO
  1. GitHub repo -> Add file -> Upload files -> drag the whole  src  folder from plugin-source/ -> Commit.
  2. Also upload  SnowyWeaponsPack.zip  to the repo ROOT (replace the old one) -> Commit.
  3. Actions -> green check -> download SnowyWeapons-jar -> EXTRACT -> replace the jar -> full restart.
  4. config.yml -> resource-pack -> set  sha1: "3172c6990432c002e577076332ca620dd418d45a"
  5. New config options (designator, tokens, progression...) only appear in a fresh config. Delete config.yml once to
     regenerate, then re-enter your resource-pack url/sha1.

------------------------------------------------------------------------------------------
SNOWY WEAPONS 1.2.0  -  upgrade tokens
======================================
NEW: FROST UPGRADE TOKEN
  * Craft it in a crafting table. Default recipe (change it in config.yml -> tokens.recipe):
        B D B        B = Blue Ice      D = Diamond      N = Netherite Ingot
        D N D        (4 Blue Ice + 4 Diamond + 1 Netherite Ingot)
        B D B
  * Right-click the token while carrying a Snowy weapon: the weapon goes up ONE tier and the token is used up.
  * Respects the day cap by default (tokens.respect-day-cap). On Day 2 a token can raise a weapon to Tier II at most.
  * tokens.max-tier (default 5) is the highest tier a token can reach. Set it to 4 to keep Tier V for the boss task.
  * /snowy recipe shows the recipe in chat. Admins: /snowy token <player> [amount].
  * The recipe unlocks in the recipe book on join. Works with your existing config (built-in fallback).
  * Tokens skip the kill/craft tasks for that tier but never skip the day cap (unless you turn it off).

UPDATING (only the jar changes - resource pack unchanged, keep your url/sha1)
  1. GitHub repo -> Add file -> Upload files -> drag the whole  src  folder from plugin-source/ -> Commit.
  2. Actions tab -> green check -> download SnowyWeapons-jar -> EXTRACT -> replace the jar -> full restart.

------------------------------------------------------------------------------------------
SNOWY WEAPONS 1.1.1  -  particle upgrade
========================================
WHAT CHANGED
  * New cinematic effects layer (Vfx). Every one of the 24 abilities has its own signature visual:
      rotating rune circles with a hexagram, ice spikes erupting from the ground, slash arcs,
      gradient-colour funnels, sky lightning bolts, aurora ribbons, light pillars, shockwaves,
      helix beams, shimmering ice spheres, converging whirlpool rings.
  * Melee hits get a ground ring; Tier IV adds a sweep, Tier V adds a rune circle under the target.
  * Glacial Slam now cracks the ground along its whole line when it lands.
  * Config: effects.advanced-visuals (true/false) and effects.particle-multiplier (0-4).
    Both work without regenerating config.yml (defaults apply if the keys are missing).

ABOUT "GHOST PARTICLE" CHAT LINES
  Those come from a CLIENT mod (the "Anubis Client - Anti Vanish" module), not the plugin. It flags any
  particle that appears with no visible entity nearby. Plugin particles always do that, so it can't be
  silenced server-side. Turn that module off.

UPDATING (only the jar changes - the resource pack is identical, keep your url/sha1)
  1. GitHub repo -> Add file -> Upload files -> drag the whole  src  folder from plugin-source/ -> Commit.
  2. Actions tab -> wait for green -> download SnowyWeapons-jar -> EXTRACT -> replace the jar -> full restart.

------------------------------------------------------------------------------------------
SNOWY WEAPONS 1.1.0  -  Paper 1.21.11, Java 21
==============================================

WHAT'S NEW IN 1.1.0
  * 3D weapon models in hand / on the ground / in item frames (flat icon kept in inventory).
  * Way more particles: held auras, cast bursts, hit effects. Density: effects.particle-multiplier in config.
  * All weapons are now DIAMOND tools; the Icicle Spear is a DIAMOND SPEAR.
  * Icicle Spear no longer uses clicks (vanilla lunge/jab stays intact). Its abilities:
        F key = Ability 1 | Sneak+F = Ability 2 | Q key = Ability 3 (Tier III) | Sneak+Q = Ability 4 (Tier V)
    The spear can't be dropped with Q (that key is an ability); you can still drop it from an inventory screen.
  * Frost Sword nerfed a lot: no slowness (frost/freezing effect only), ~30% less damage, 50% longer cooldowns,
    weaker abilities, tiny knock-ups.
  * Yeti Cleaver: no Strength, no knockback anywhere (bleed passive kept). Roar now = damage + 5s Resistance I.
  * FIXED: "Frost Sword launches people 1000 blocks up". Cause: the root effect used Jump Boost 128, which only
    worked as a "can't jump" trick on very old versions. It is gone everywhere (Frost Nova, Fault Line, Cage,
    Glacier Wave, Harpoon). Rooting now = frost visuals + velocity lock (+ Slowness for non-Frost weapons).
  * Day-based progression: Day 1 caps at Tier I, Day 2 at Tier II ... Day 5 = Tier V. Finish a tier's tasks early
    and it upgrades automatically when the cap rises. Set Day 1 with  /snowy startday <today|yyyy-MM-dd>.
  * Blizzard Blade and Polar Trident: only ONE of each exists, event-only. Not in the random pool or the choose menu.
    Hand out with /snowy give <player> blizzard_blade. A second copy is refused until you run
    /snowy legendary release <weapon> (use it if the first one is lost).

UPDATING (GitHub build)
  1. In your repo: Add file -> Upload files. Drag the whole  src  folder from plugin-source/ (it overwrites old files).
  2. Also upload  SnowyWeaponsPack.zip  to the repo ROOT (replaces the old one). Commit.
  3. Actions tab -> wait for the green check -> download the SnowyWeapons-jar artifact -> EXTRACT it.
  4. Replace plugins/SnowyWeapons.jar on the server and fully restart.
  5. In plugins/SnowyWeapons/config.yml set, under resource-pack:
        sha1: "d837bf88de044c7987c70fb95e19f7cc0731f3f6"
     (this makes players' clients re-download the new pack instead of reusing the cached old one.)
     Keep your existing url/host settings. New options (progression, effects, nerfs) only appear in a freshly
     generated config: delete config.yml once, let it regenerate, then re-apply your url/sha1.

START THE PROGRESSION CLOCK
  Run  /snowy startday today  on the day the SMP starts. /snowy day shows the current day and tier cap.
  If you don't, Day 1 = the first day this plugin version ran.

CONTROLS
  Sword/axe weapons:  Right-click = A1 | Sneak+Right-click = A2 | Offhand Right-click = A3 (Tier III)
                      | Offhand Sneak+Right-click = A4 (Tier V)   (press F to move the weapon to your offhand)
  Icicle Spear:       F = A1 | Sneak+F = A2 | Q = A3 (Tier III) | Sneak+Q = A4 (Tier V)

COMMANDS
  /snowy progress | choose | day                      (everyone)
  /snowy give <player> <weapon> [tier] [force]        (snowy.admin)
  /snowy settier <player> <1-5>                       (snowy.admin)
  /snowy startday <today|yyyy-MM-dd>                  (snowy.admin)
  /snowy legendary [release <weapon>]                 (snowy.admin)
  /snowy reload                                       (snowy.admin)
  Weapon ids: frost_sword blizzard_blade glacier_axe yeti_cleaver icicle_spear polar_trident

NOTES
  - Build instructions are unchanged: GitHub Actions workflow (included) or  mvn clean package  (Java 21).
  - Not yet run on a live server by the author - report anything odd with console lines.
  - "Diamond spear" needs Minecraft 1.21.11 (spears). On older versions it falls back to a diamond sword.
