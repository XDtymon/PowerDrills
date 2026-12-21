package dev.pewienkot.powerDrills.drill;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.registry.ParsingException;
import dev.pewienkot.powerDrills.upgrade.ToolType;
import dev.pewienkot.powerDrills.util.ItemSpec;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Holds every {@link DrillType}, {@link DrillUpgradeDef} and {@link FuelDef} loaded from <code>config.yml</code>.
 * Broken entries are reported to the console and skipped.
 * <p>
 * {@link #load()} - [Re]loads everything
 */
public class DrillRegistry {

    // ====================================== FIELDS

    private final PowerDrills plugin;

    private final Map<String, DrillType> drills = new LinkedHashMap<>();
    private final Map<String, DrillUpgradeDef> upgrades = new LinkedHashMap<>();
    private final Map<String, FuelDef> fuels = new LinkedHashMap<>();

    // ====================================== INITIALIZATION

    public DrillRegistry(PowerDrills plugin) {
        this.plugin = plugin;
        load();
    }

    // ====================================== LOADING

    /** Clears the registry and loads everything from the config **/
    public void load() {
        drills.clear();
        upgrades.clear();
        fuels.clear();

        // Fuels and upgrades first - drills point to them with their white / black lists
        for (String id : keys("fuels")) {
            try {
                fuels.put(id, parseFuel(id, section("fuels", id)));
            } catch (ParsingException e) {
                plugin.getComponentLogger().warn(e.component());
            }
        }

        for (String id : keys("drill-upgrades")) {
            try {
                upgrades.put(id, parseUpgrade(id, section("drill-upgrades", id)));
            } catch (ParsingException e) {
                plugin.getComponentLogger().warn(e.component());
            }
        }

        for (String id : keys("drills")) {
            try {
                drills.put(id, parseDrill(id, section("drills", id)));
            } catch (ParsingException e) {
                plugin.getComponentLogger().warn(e.component());
            }
        }
    }

    private Set<String> keys(String path) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection(path);
        return section == null ? Set.of() : section.getKeys(false);
    }

    private ConfigurationSection section(String path, String id) {
        return plugin.getConfig().getConfigurationSection(path + "." + id);
    }

    // ====================================== FUEL

    private FuelDef parseFuel(String id, ConfigurationSection entry) throws ParsingException {
        if (entry == null) throw fuelError(id, "it is not a section");

        ItemSpec item = ItemSpec.fromSection(entry, "material", "");
        if (item == null) throw fuelError(id, "invalid material '" + entry.getString("material") + "'");

        return new FuelDef(
                id,
                item,
                entry.getString("name", "<white>" + id),
                entry.getStringList("lore"),
                Math.max(1, entry.getInt("units", 100)),
                entry.getBoolean("glow", true)
        );
    }

    // ====================================== DRILL UPGRADE

    private DrillUpgradeDef parseUpgrade(String id, ConfigurationSection entry) throws ParsingException {
        if (entry == null) throw upgradeError(id, "it is not a section");

        var type = DrillUpgradeType.parse(entry.getString("type", ""));
        if (type.isEmpty()) {
            throw upgradeError(id, "type has to be one of: area, speed, tank, stattrak");
        }

        ItemSpec item = ItemSpec.fromSection(entry, "material", "");
        if (item == null) throw upgradeError(id, "invalid material '" + entry.getString("material") + "'");

        AreaShape area = null;
        FuelMode mode = FuelMode.ONCE;
        if (type.get() == DrillUpgradeType.AREA) {
            try {
                area = AreaShape.parse(entry.getString("size", ""));
            } catch (IllegalArgumentException e) {
                throw upgradeError(id, e.getMessage());
            }

            try {
                mode = FuelMode.valueOf(entry.getString("fuel-mode", "ONCE").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw upgradeError(id, "fuel-mode has to be ONCE or PER_BLOCK");
            }
        }

        return new DrillUpgradeDef(
                id,
                type.get(),
                item,
                entry.getString("name", "<white>" + id),
                entry.getStringList("lore"),
                // StatTrak is permanent unless the config says otherwise
                entry.getBoolean("removable", type.get() != DrillUpgradeType.STATTRAK),
                area,
                mode,
                entry.getDouble("break-speed", 0),
                entry.getInt("bonus", 0)
        );
    }

    // ====================================== DRILL

    private DrillType parseDrill(String id, ConfigurationSection entry) throws ParsingException {
        if (entry == null) throw drillError(id, "it is not a section");

        ItemSpec item = ItemSpec.fromSection(entry, "material", "");
        if (item == null) throw drillError(id, "invalid material '" + entry.getString("material") + "'");

        // A head has no tool type, but it still can be used as a drill
        if (!item.isHead() && !ToolType.ANY.matchesName(item.material().name())) {
            throw drillError(id, "material has to be a tool, weapon, armor or a head");
        }

        int slots = entry.getInt("slots", 3);
        if (slots < 0 || slots > DrillType.MAX_SLOTS) {
            plugin.getLogger().warning("Drill '" + id + "': slots has to be 0-" + DrillType.MAX_SLOTS
                    + " [the table has room only for that many], using " + Math.max(0, Math.min(slots, DrillType.MAX_SLOTS)));
            slots = Math.max(0, Math.min(slots, DrillType.MAX_SLOTS));
        }

        return new DrillType(
                id,
                item,
                entry.getString("name", "<white>" + id),
                Math.max(1, entry.getInt("tank", 8000)),
                slots,
                Math.max(1, entry.getInt("fuel-per-block", 1)),
                Math.max(1, entry.getInt("toughness", 1)),
                entry.getBoolean("fuel-bar", true),
                entry.getBoolean("only-preferred-tool", true),
                entry.getBoolean("sneak-disables-area", true),
                list(id, entry, "upgrade-whitelist", upgrades.keySet(), "upgrade"),
                list(id, entry, "upgrade-blacklist", upgrades.keySet(), "upgrade"),
                list(id, entry, "fuel-whitelist", fuels.keySet(), "fuel"),
                list(id, entry, "fuel-blacklist", fuels.keySet(), "fuel")
        );
    }

    /** Reads a white / black list, unknown ids are reported and ignored **/
    private Set<String> list(String drillId, ConfigurationSection entry, String path, Set<String> known, String what)
            throws ParsingException {
        Set<String> ids = new HashSet<>();

        for (String id : entry.getStringList(path)) {
            if (!known.contains(id)) {
                throw drillError(drillId, "unknown " + what + " '" + id + "' in " + path);
            }
            ids.add(id);
        }
        return ids;
    }

    // ====================================== ERRORS

    private ParsingException drillError(String id, String reason) {
        return new ParsingException(
                plugin.messages().PARSING_DRILL_INVALID,
                Placeholder.unparsed("id", id),
                Placeholder.unparsed("reason", reason)
        );
    }

    private ParsingException upgradeError(String id, String reason) {
        return new ParsingException(
                plugin.messages().PARSING_DRILL_UPGRADE_INVALID,
                Placeholder.unparsed("id", id),
                Placeholder.unparsed("reason", reason)
        );
    }

    private ParsingException fuelError(String id, String reason) {
        return new ParsingException(
                plugin.messages().PARSING_FUEL_INVALID,
                Placeholder.unparsed("id", id),
                Placeholder.unparsed("reason", reason)
        );
    }

    // ====================================== ACCESS

    /** @return The drill of the given id, or <code>null</code> **/
    public DrillType drill(String id) {
        return drills.get(id);
    }

    public Collection<DrillType> drills() {
        return drills.values();
    }

    /** @return The drill upgrade of the given id, or <code>null</code> **/
    public DrillUpgradeDef upgrade(String id) {
        return upgrades.get(id);
    }

    public Collection<DrillUpgradeDef> upgrades() {
        return upgrades.values();
    }

    /** @return The fuel of the given id, or <code>null</code> **/
    public FuelDef fuel(String id) {
        return fuels.get(id);
    }

    public Collection<FuelDef> fuels() {
        return fuels.values();
    }

}
