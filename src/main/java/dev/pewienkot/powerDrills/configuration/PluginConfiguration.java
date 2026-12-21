package dev.pewienkot.powerDrills.configuration;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.util.ItemSpec;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Contains all Plugin's Configuration
 * Save all data from <code>config.yml</code> here
 */
public class PluginConfiguration {

    // ======================================================== CONSTANTS

    /** Available languages. */
    private static final List<String> BUNDLED_LANGUAGES = List.of("en", "pl");
    private static final String DEFAULT_LANGUAGE = "en";
    private static final Pattern COMMAND_NAME = Pattern.compile("[a-z0-9_-]{1,32}");
    private static final Pattern LANGUAGE_CODE = Pattern.compile("[a-z]{2,3}([_-][a-z0-9]{2,4})?");

    private static final ItemSpec DEFAULT_BACKGROUND = ItemSpec.of(Material.BLACK_STAINED_GLASS_PANE);

    // ======================================================== FIELDS

    private final PowerDrills plugin;

    private TagResolver prefix;
    private String language;
    private boolean debug;

    // --- TABLE
    private boolean sneakBypass;
    private boolean freeInCreative;
    private ItemSpec background;

    // --- COMMAND
    private boolean commandEnabled;
    private String commandName;
    private List<String> commandAliases;

    // --- TOUGHNESS
    private boolean toughnessEnabled;
    private boolean toughnessLore;
    private List<String> toughnessListAliases;

    // --- VAULT
    private boolean vaultEnabled;
    private boolean vaultWarnAdmins;

    // --- ITEM LORE
    private boolean loreEnabled;
    private List<String> loreLines;
    private String upgradeLineFormat;

    // --- DRILL LORE
    private List<String> drillLoreLines;
    private String drillEnchantLine;
    private String drillUpgradeLine;
    private String drillEmptySlotLine;

    private FileConfiguration lang;

    // ======================================================== REGISTRY

    public PluginConfiguration(PowerDrills plugin) {
        this.plugin = plugin;
        load();
    }

    /**
     * Loads config and lang
     * Used for {@link PowerDrills#reload()}
     * */
    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        saveBundledLanguages();
        language = readLanguage(config);
        lang = loadLanguage(language);

        debug = config.getBoolean("debug", false);
        prefix = Placeholder.parsed("prefix", lang.getString("prefix", "<gold>PowerDrills <yellow>»"));

        // --- TABLE
        background = ItemSpec.parse(config.getString("table.background", ""));
        if (background == null) {
            plugin.getLogger().warning("Invalid table.background, using BLACK_STAINED_GLASS_PANE.");
            background = DEFAULT_BACKGROUND;
        }

        sneakBypass = config.getBoolean("table.sneak-bypass", true);
        freeInCreative = config.getBoolean("table.free-in-creative", true);

        // --- COMMAND
        commandEnabled = config.getBoolean("command.enabled", true);
        commandName = readCommandName(config.getString("command.name", "upgradetable"), "upgradetable");
        commandAliases = readCommandNames(config.getStringList("command.aliases"));

        // --- TOUGHNESS
        toughnessEnabled = config.getBoolean("toughness.enabled", true);
        toughnessLore = config.getBoolean("toughness.lore", true);
        toughnessListAliases = readCommandNames(config.getStringList("toughness.list-aliases"));

        // --- VAULT
        vaultEnabled = config.getBoolean("vault.enabled", true);
        vaultWarnAdmins = config.getBoolean("vault.warn-admins", true);

        // --- ITEM LORE
        loreEnabled = config.getBoolean("item-lore.enabled", true);
        loreLines = config.getStringList("item-lore.lines");
        upgradeLineFormat = config.getString("item-lore.upgrade-line", " <dark_gray>- <white><name><gray>: <yellow><level>");

        // --- DRILL LORE
        drillLoreLines = config.getStringList("drill-lore.lines");
        drillEnchantLine = config.getString("drill-lore.enchant-line", " <dark_gray>- <white><name><gray>: <yellow><level>");
        drillUpgradeLine = config.getString("drill-lore.upgrade-line", " <dark_gray>- <white><name>");
        drillEmptySlotLine = config.getString("drill-lore.empty-slot-line", " <dark_gray>- <dark_gray>[Empty slot]");

        plugin.getLogger().info("Successfully loaded plugin's configuration!");
    }

    // ======================================================== RELOAD

    /**
     * Same as load <p>
     * Used in {@link PowerDrills#reload()}
     */
    public void reload() {
        load();
    }

    // ======================================================== SETTINGS

    /** @return The name, or the default one if it can't be a command name **/
    private String readCommandName(String raw, String def) {
        String name = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (COMMAND_NAME.matcher(name).matches()) return name;

        plugin.getLogger().warning("Invalid command name '" + raw + "', using '" + def + "'.");
        return def;
    }

    /** @return Valid command names of the list, the invalid ones are reported and skipped **/
    private List<String> readCommandNames(List<String> raw) {
        List<String> names = new ArrayList<>();
        for (String entry : raw) {
            String name = entry.trim().toLowerCase(Locale.ROOT);

            if (COMMAND_NAME.matcher(name).matches()) {
                if (!names.contains(name)) names.add(name);
            } else {
                plugin.getLogger().warning("Invalid command name '" + entry + "', skipped.");
            }
        }
        return names;
    }

    /** @return Section with all configured upgrades, or <code>null</code> **/
    public ConfigurationSection upgradesSection() {
        return plugin.getConfig().getConfigurationSection("upgrades");
    }

    // ======================================================== LANGUAGE

    /** @return The language folder **/
    private File languageFolder() {
        return new File(plugin.getDataFolder(), "language");
    }

    /**
     * @param code Code of the file
     * @return The language file
     **/
    private File languageFile(String code) {
        return new File(languageFolder(), code + ".yml");
    }

    /**
     * Saves all available languages on server
     **/
    private void saveBundledLanguages() {
        for (String code : BUNDLED_LANGUAGES) {
            String path = "language/" + code + ".yml";

            if (plugin.getResource(path) == null) continue;
            if (languageFile(code).exists()) continue;

            plugin.saveResource(path, false);
        }
    }

    /**
     * @return Code of the chosen language
     **/
    private String readLanguage(FileConfiguration config) {
        String code = config.getString("language", DEFAULT_LANGUAGE).trim().toLowerCase(Locale.ROOT);

        if (!LANGUAGE_CODE.matcher(code).matches()) {
            plugin.getLogger().warning("Invalid language '" + code + "', using '" + DEFAULT_LANGUAGE + "'.");
            return DEFAULT_LANGUAGE;
        }

        if (!languageFile(code).exists()) {
            plugin.getLogger().warning("Language file '" + code + ".yml' not found (available: "
                    + availableLanguages() + "), using '" + DEFAULT_LANGUAGE + "'.");
            return DEFAULT_LANGUAGE;
        }

        return code;
    }

    /**
     * Loads the language file, with
     * @param code a language code
     * @return Loaded language file
     **/
    private FileConfiguration loadLanguage(String code) {
        File file = languageFile(code);

        if (!file.exists()) {
            plugin.getLogger().warning("Language file '" + code + ".yml' is missing, using built-in messages.");
            return new YamlConfiguration();
        }

        return YamlConfiguration.loadConfiguration(file);
    }

    /**
     * A {@link List<String>} of available languages
     */
    public List<String> availableLanguages() {
        List<String> result = new ArrayList<>();

        File[] files = languageFolder().listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return result;

        for (File file : files) {
            String name = file.getName();
            result.add(name.substring(0, name.length() - 4));
        }

        result.sort(String::compareTo);
        return result;
    }

    // ======================================================== ACCESS

    /** Plugin's prefix {@link TagResolver} **/
    public TagResolver prefix() {
        return prefix;
    }

    /** Current language code */
    public String language() {
        return language;
    }

    /** @return Language configuration file */
    public FileConfiguration lang() {
        return lang;
    }

    /** @return is plugin in Debug mode? **/
    public boolean isDebug() {
        return debug;
    }

    /** @return Can sneaking players with an item in hand skip opening the table? **/
    public boolean sneakBypass() {
        return sneakBypass;
    }

    /** @return Do Creative players skip the cost? **/
    public boolean freeInCreative() {
        return freeInCreative;
    }

    /** @return Material of the menu's filler **/
    public ItemSpec background() {
        return background;
    }

    /** @return Is the command, which opens the table from anywhere, enabled? **/
    public boolean commandEnabled() {
        return commandEnabled;
    }

    /** @return Is the Vault integration turned on? **/
    public boolean vaultEnabled() {
        return vaultEnabled;
    }

    /** @return Should admins get a warning about Vault problems when they join? **/
    public boolean vaultWarnAdmins() {
        return vaultWarnAdmins;
    }

    /** @return Is the custom lore of upgraded items turned on? **/
    public boolean loreEnabled() {
        return loreEnabled;
    }

    /** @return Lines of the custom lore [MiniMessage with placeholders] **/
    public List<String> loreLines() {
        return loreLines;
    }

    /** @return Format of the <code>&lt;upgrade_UPGRADE&gt;</code> placeholder **/
    public String upgradeLineFormat() {
        return upgradeLineFormat;
    }

    /** @return Lines of the drill's lore [MiniMessage with placeholders] **/
    public List<String> drillLoreLines() {
        return drillLoreLines;
    }

    /** @return Format of one enchantment line in a drill's lore **/
    public String drillEnchantLine() {
        return drillEnchantLine;
    }

    /** @return Format of one installed upgrade line in a drill's lore **/
    public String drillUpgradeLine() {
        return drillUpgradeLine;
    }

    /** @return Format of one empty slot line in a drill's lore **/
    public String drillEmptySlotLine() {
        return drillEmptySlotLine;
    }

    /** @return Name of the main command, ex. <code>upgradetable</code> **/
    public String commandName() {
        return commandName;
    }

    /** @return Other names of the main command, ex. <code>ulepszenia</code> **/
    public List<String> commandAliases() {
        return commandAliases;
    }

    /** @return Is the block toughness mechanic turned on? **/
    public boolean toughnessEnabled() {
        return toughnessEnabled;
    }

    /** @return Do tools get the "Breakable Toughness" line in their lore? **/
    public boolean toughnessLore() {
        return toughnessLore;
    }

    /** @return Names of extra commands, which open the list of toughnesses, ex. <code>wytrzymalosci</code> **/
    public List<String> toughnessListAliases() {
        return toughnessListAliases;
    }

}
