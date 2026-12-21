package dev.pewienkot.powerDrills.messages;

import dev.pewienkot.powerDrills.PowerDrills;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

/**
 * Class for holding all plugin's
 * command / info / menu messages
 */
public class Messages {

    private final FileConfiguration langFile;

    /**
     * Used to resolve 'prefix' placeholder
     * In all messages
     **/
    private final TagResolver prefix;

    // ========================================= MAIN MESSAGES
    public final Message PLUGIN_RELOAD;
    public final Message PLUGIN_ABORT;

    /**
     * Placeholders:
     * <p>count</p>
     */
    public final Message PLUGIN_UPGRADES_LOADED;

    public final Message PLAYER_ONLY;

    /**
     * Placeholders:
     * <p>player</p>
     */
    public final Message PLAYER_OFFLINE;

    // ========================================= TABLE [MENU]
    public final Message TABLE_TITLE;
    public final Message TABLE_INSERT_NAME;
    public final List<Message> TABLE_INSERT_LORE;
    public final Message TABLE_NO_UPGRADES_NAME;
    public final List<Message> TABLE_NO_UPGRADES_LORE;
    public final Message TABLE_EMPTY_NAME;
    public final Message TABLE_PREV_PAGE;
    public final Message TABLE_NEXT_PAGE;
    public final Message TABLE_INVALID_ITEM;

    // ========================================= UPGRADE BUTTON [LORE]
    /**
     * Placeholders:
     * <p>level</p>
     */
    public final Message UPGRADE_CURRENT;

    /**
     * Placeholders:
     * <p>level</p>
     */
    public final Message UPGRADE_NEXT;

    /**
     * Placeholders:
     * <p>amount</p>
     * <p>item</p>
     */
    public final Message UPGRADE_COST_ITEM;
    public final Message UPGRADE_COST_ITEM_MISSING;

    /**
     * Placeholders:
     * <p>amount</p>
     */
    public final Message UPGRADE_COST_XP;
    public final Message UPGRADE_COST_XP_MISSING;

    public final Message UPGRADE_CLICK;
    public final Message UPGRADE_MAX;
    public final Message UPGRADE_CONFLICT;
    public final Message UPGRADE_NO_PERMISSION;

    // ========================================= UPGRADE RESULTS [CHAT]
    /**
     * Placeholders:
     * <p>name</p>
     * <p>level</p>
     */
    public final Message RESULT_SUCCESS;
    public final Message RESULT_NOT_ENOUGH_ITEMS;
    public final Message RESULT_NOT_ENOUGH_XP;
    public final Message RESULT_MAX_LEVEL;
    public final Message RESULT_CONFLICT;
    public final Message RESULT_NO_PERMISSION;
    public final Message RESULT_NO_TOOL;

    // ========================================= TABLE BLOCKS [/upgradetable apply]
    public final Message TABLE_APPLIED;
    public final Message TABLE_ALREADY;
    public final Message TABLE_REMOVED;
    public final Message TABLE_NOT_FOUND;
    public final Message TABLE_NO_TARGET;

    // ========================================= COMMAND
    public final Message COMMAND_DISABLED;
    public final Message COMMAND_NO_PERMISSION;

    /**
     * Placeholders:
     * <p>upgrades</p>
     * <p>tables</p>
     */
    public final Message STATUS;

    // ========================================= VAULT
    /**
     * Placeholders:
     * <p>economy</p>
     */
    public final Message VAULT_CONNECTED;
    public final Message VAULT_MISSING;
    public final Message VAULT_NO_ECONOMY;
    public final Message VAULT_DISABLED;

    // ========================================= MONEY & VALUE [UPGRADE BUTTON / RESULTS]
    /**
     * Placeholders:
     * <p>amount</p>
     */
    public final Message UPGRADE_VALUE;
    public final Message UPGRADE_COST_MONEY;
    public final Message UPGRADE_COST_MONEY_MISSING;
    public final Message UPGRADE_ECONOMY_UNAVAILABLE;
    public final Message RESULT_NOT_ENOUGH_MONEY;
    public final Message RESULT_ECONOMY_UNAVAILABLE;

    /**
     * Placeholders:
     * <p>levels</p>
     * <p>id</p>
     */
    public final Message PARSING_UPGRADE_INVALID_LEVELS;

    // ========================================= DRILLS
    public final Message DRILL_NO_FUEL;

    /**
     * Placeholders:
     * <p>amount</p>
     * <p>fuel</p>
     * <p>tank</p>
     */
    public final Message DRILL_FUEL_ADDED;
    public final Message DRILL_FUEL_REJECTED;
    public final Message DRILL_TANK_FULL;
    public final Message DRILL_REFUEL_NAME;
    public final List<Message> DRILL_REFUEL_LORE;

    /**
     * Placeholders:
     * <p>size</p>
     * <p>mode</p>
     */
    public final Message DRILL_EFFECT_AREA;

    /**
     * Placeholders:
     * <p>percent</p>
     */
    public final Message DRILL_EFFECT_SPEED;

    /**
     * Placeholders:
     * <p>bonus</p>
     */
    public final Message DRILL_EFFECT_TANK;
    public final Message DRILL_EFFECT_STATTRAK;
    public final Message DRILL_MODE_ONCE;
    public final Message DRILL_MODE_PER_BLOCK;

    // ---------- /upgradetable give
    /**
     * Placeholders:
     * <p>drill</p>
     * <p>player</p>
     */
    public final Message GIVE_DRILL;

    /**
     * Placeholders:
     * <p>amount</p>
     * <p>fuel</p>
     * <p>player</p>
     */
    public final Message GIVE_FUEL;
    public final Message GIVE_UNKNOWN;

    /**
     * Placeholders:
     * <p>id</p>
     * <p>reason</p>
     */
    public final Message PARSING_DRILL_INVALID;
    public final Message PARSING_FUEL_INVALID;

    // ========================================= DATA ITEM [D]
    public final Message DATA_NAME;

    /**
     * Placeholders:
     * <p>value</p>
     */
    public final Message DATA_VALUE;

    /**
     * Placeholders:
     * <p>count</p>
     */
    public final Message DATA_UPGRADES;

    /**
     * Placeholders:
     * <p>fuel</p>
     * <p>tank</p>
     */
    public final Message DATA_FUEL;

    /**
     * Placeholders:
     * <p>used</p>
     * <p>slots</p>
     */
    public final Message DATA_SLOTS;

    /**
     * Placeholders:
     * <p>blocks</p>
     */
    public final Message DATA_BLOCKS;

    /**
     * Placeholders:
     * <p>owner</p>
     */
    public final Message DATA_OWNER;

    // ========================================= DRILL SLOTS [F, O]
    public final Message SLOT_LOCKED_NAME;
    public final List<Message> SLOT_LOCKED_LORE;
    public final Message DRILL_UPGRADE_SLOT_NAME;
    public final List<Message> DRILL_UPGRADE_SLOT_LORE;
    public final Message DRILL_UPGRADE_REJECTED;
    public final Message DRILL_UPGRADE_DUPLICATE;

    /**
     * Placeholders:
     * <p>slots</p>
     */
    public final Message DRILL_UPGRADE_SLOT_LOCKED;
    public final Message DRILL_UPGRADE_NOT_REMOVABLE;

    public final Message DRILL_UPGRADE_PERMANENT_LORE;

    /**
     * Placeholders:
     * <p>amount</p>
     * <p>upgrade</p>
     * <p>player</p>
     */
    public final Message GIVE_DRILL_UPGRADE;

    /**
     * Placeholders:
     * <p>id</p>
     * <p>reason</p>
     */
    public final Message PARSING_DRILL_UPGRADE_INVALID;

    // ========================================= TOUGHNESS
    /**
     * Placeholders:
     * <p>value</p>
     */
    public final Message TOUGHNESS_LORE;

    /**
     * Placeholders:
     * <p>needed</p>
     * <p>has</p>
     */
    public final Message TOUGHNESS_TOO_TOUGH;

    /**
     * Placeholders:
     * <p>block</p>
     * <p>toughness</p>
     */
    public final Message TOUGHNESS_ADDED;

    /**
     * Placeholders:
     * <p>block</p>
     */
    public final Message TOUGHNESS_REMOVED;
    public final Message TOUGHNESS_NOT_SET;
    public final Message TOUGHNESS_IN_CONFIG;
    public final Message TOUGHNESS_INVALID_BLOCK;
    public final Message TOUGHNESS_LIST_EMPTY;
    public final Message TOUGHNESS_LIST_TITLE;

    /**
     * Placeholders:
     * <p>toughness</p>
     */
    public final Message TOUGHNESS_LIST_LEVEL;

    /**
     * Placeholders:
     * <p>speed</p>
     */
    public final Message TOUGHNESS_LIST_SPEED;
    public final Message TOUGHNESS_LIST_SOURCE_CONFIG;
    public final Message TOUGHNESS_LIST_SOURCE_COMMAND;
    public final Message TOUGHNESS_LIST_REMOVE;

    /**
     * Placeholders:
     * <p>toughness</p>
     */
    public final Message DATA_TOUGHNESS;
    public final Message PLACE_DENIED;

    /**
     * Placeholders:
     * <p>where</p>
     * <p>reason</p>
     */
    public final Message PARSING_TOUGHNESS_INVALID;

    // ========================================= CONFIRMATION MENU [PERMANENT UPGRADES]
    public final Message CONFIRM_TITLE;
    public final Message CONFIRM_INFO_NAME;

    /**
     * Placeholders:
     * <p>name</p>
     */
    public final List<Message> CONFIRM_INFO_LORE;
    public final Message CONFIRM_YES_NAME;
    public final List<Message> CONFIRM_YES_LORE;
    public final Message CONFIRM_NO_NAME;
    public final List<Message> CONFIRM_NO_LORE;
    public final Message CONFIRM_ITEM_MISSING;

    // ========================================= PARSING
    // ---------- UPGRADE
    /**
     * Placeholders:
     * <p>enchantment</p>
     * <p>id</p>
     */
    public final Message PARSING_UPGRADE_INVALID_ENCHANTMENT;

    /**
     * Placeholders:
     * <p>type</p>
     * <p>id</p>
     * <p>types</p>
     */
    public final Message PARSING_UPGRADE_INVALID_TYPE;

    /**
     * Placeholders:
     * <p>material</p>
     * <p>id</p>
     */
    public final Message PARSING_UPGRADE_INVALID_MATERIAL;

    /**
     * Placeholders:
     * <p>level</p>
     * <p>id</p>
     */
    public final Message PARSING_UPGRADE_INVALID_MAX_LEVEL;

    /**
     * Placeholders:
     * <p>id</p>
     */
    public final Message PARSING_UPGRADE_NO_TYPES;

    // ======================================================== INITIALIZATION

    public Messages(PowerDrills plugin) {

        langFile = plugin.configuration().lang();

        // ---- PREFIX
        prefix = plugin.configuration().prefix();

        // ------------------------------------------------------------------------------------------------------------------ MAIN
        PLUGIN_RELOAD = textFromLang(
                "plugin.reload",
                "<prefix> <gold>Plugin <green>has been successfully reloaded!"
        );

        PLUGIN_ABORT = textFromLang(
                "plugin.abort",
                "<prefix> <red>Plugin had <dark_red><b>crashed</b>"
        );

        PLUGIN_UPGRADES_LOADED = textFromLang(
                "plugin.upgrades-loaded",
                "<prefix> <gray>Loaded <white><count></white> upgrade(s)."
        );

        PLAYER_ONLY = textFromLang(
                "player.only",
                "<prefix> <red>Only players can open the table!"
        );

        PLAYER_OFFLINE = textFromLang(
                "player.offline",
                "<prefix> <red>Player <white><player></white> is offline!"
        );

        // ------------------------------------------------------------------------------------------------------------------ TABLE
        TABLE_TITLE = textFromLang("table.title", "<dark_gray>Upgrade Table");
        TABLE_INSERT_NAME = textFromLang("table.insert-name", "<yellow>Place a tool or weapon here");
        TABLE_INSERT_LORE = listFromLang("table.insert-lore", List.of(
                "<gray>Pickaxes, axes, swords, armor...",
                "<gray>Then pick an upgrade on the right."
        ));
        TABLE_NO_UPGRADES_NAME = textFromLang("table.no-upgrades-name", "<red>No upgrades available");
        TABLE_NO_UPGRADES_LORE = listFromLang("table.no-upgrades-lore", List.of(
                "<gray>This item cannot be upgraded here."
        ));
        TABLE_EMPTY_NAME = textFromLang("table.empty-name", "<gray>Waiting for an item...");
        TABLE_PREV_PAGE = textFromLang("table.prev-page", "<yellow>« Previous page");
        TABLE_NEXT_PAGE = textFromLang("table.next-page", "<yellow>Next page »");
        TABLE_INVALID_ITEM = textFromLang(
                "table.invalid-item",
                "<prefix> <red>This item cannot be upgraded in the table!"
        );

        // ------------------------------------------------------------------------------------------------------------------ UPGRADE BUTTON
        UPGRADE_CURRENT = textFromLang("upgrade.current", "<gray>Current level: <white><level>");
        UPGRADE_NEXT = textFromLang("upgrade.next", "<gray>Next level: <green><level>");
        UPGRADE_COST_ITEM = textFromLang("upgrade.cost-item", "<gray>Cost: <green><amount>x <item>");
        UPGRADE_COST_ITEM_MISSING = textFromLang("upgrade.cost-item-missing", "<gray>Cost: <red><amount>x <item>");
        UPGRADE_COST_XP = textFromLang("upgrade.cost-xp", "<gray>Cost: <green><amount> XP levels");
        UPGRADE_COST_XP_MISSING = textFromLang("upgrade.cost-xp-missing", "<gray>Cost: <red><amount> XP levels");
        UPGRADE_CLICK = textFromLang("upgrade.click", "<yellow>Click to upgrade!");
        UPGRADE_MAX = textFromLang("upgrade.max", "<green>Maximum level reached!");
        UPGRADE_CONFLICT = textFromLang("upgrade.conflict", "<red>Conflicts with an existing enchantment!");
        UPGRADE_NO_PERMISSION = textFromLang("upgrade.no-permission", "<red>You do not have access to this upgrade!");

        // ------------------------------------------------------------------------------------------------------------------ RESULTS
        RESULT_SUCCESS = textFromLang(
                "result.success",
                "<prefix> <green>Upgraded <name> <green>to level <white><level></white>!"
        );
        RESULT_NOT_ENOUGH_ITEMS = textFromLang(
                "result.not-enough-items",
                "<prefix> <red>You do not have enough items for this upgrade!"
        );
        RESULT_NOT_ENOUGH_XP = textFromLang(
                "result.not-enough-xp",
                "<prefix> <red>You do not have enough XP levels for this upgrade!"
        );
        RESULT_MAX_LEVEL = textFromLang(
                "result.max-level",
                "<prefix> <red>This upgrade is already at its maximum level!"
        );
        RESULT_CONFLICT = textFromLang(
                "result.conflict",
                "<prefix> <red>This upgrade conflicts with an enchantment on your item!"
        );
        RESULT_NO_PERMISSION = textFromLang(
                "result.no-permission",
                "<prefix> <red>You do not have access to this upgrade!"
        );
        RESULT_NO_TOOL = textFromLang(
                "result.no-tool",
                "<prefix> <red>Place an item in the table first!"
        );

        // ------------------------------------------------------------------------------------------------------------------ TABLE BLOCKS
        TABLE_APPLIED = textFromLang("table.applied", "<prefix> <green>This block is now an Upgrade Table!");
        TABLE_ALREADY = textFromLang("table.already", "<prefix> <red>This block already is an Upgrade Table!");
        TABLE_REMOVED = textFromLang("table.removed", "<prefix> <gold>This block is no longer an Upgrade Table.");
        TABLE_NOT_FOUND = textFromLang("table.not-found", "<prefix> <red>This block is not an Upgrade Table!");
        TABLE_NO_TARGET = textFromLang("table.no-target", "<prefix> <red>Look at a block first!");

        // ------------------------------------------------------------------------------------------------------------------ COMMAND
        COMMAND_DISABLED = textFromLang("command.disabled", "<prefix> <red>This command is disabled, use an Upgrade Table block!");
        COMMAND_NO_PERMISSION = textFromLang("command.no-permission", "<prefix> <red>You do not have permission to do that!");
        STATUS = textFromLang(
                "command.status",
                "<prefix> <gray>Upgrades: <white><upgrades> <dark_gray>|</dark_gray> <gray>Tables: <white><tables>"
        );

        // ------------------------------------------------------------------------------------------------------------------ VAULT
        VAULT_CONNECTED = textFromLang("vault.connected", "<prefix> <green>Vault connected <dark_gray>[<white><economy></white>]");
        VAULT_MISSING = textFromLang(
                "vault.missing",
                "<prefix> <red><b>Warning!</b> <gold>Vault</gold> is missing! Upgrades which cost money cannot be bought."
        );
        VAULT_NO_ECONOMY = textFromLang(
                "vault.no-economy",
                "<prefix> <red><b>Warning!</b> <gold>Vault</gold> is installed, but there is no economy plugin! Upgrades which cost money cannot be bought."
        );
        VAULT_DISABLED = textFromLang(
                "vault.disabled",
                "<prefix> <yellow>Vault integration is disabled in config.yml! Upgrades which cost money cannot be bought."
        );

        // ------------------------------------------------------------------------------------------------------------------ MONEY & VALUE
        UPGRADE_VALUE = textFromLang("upgrade.value", "<gray>Value: <gold>+<amount>");
        UPGRADE_COST_MONEY = textFromLang("upgrade.cost-money", "<gray>Cost: <green><amount>");
        UPGRADE_COST_MONEY_MISSING = textFromLang("upgrade.cost-money-missing", "<gray>Cost: <red><amount>");
        UPGRADE_ECONOMY_UNAVAILABLE = textFromLang("upgrade.economy-unavailable", "<red>Money is unavailable [Vault]!");
        RESULT_NOT_ENOUGH_MONEY = textFromLang("result.not-enough-money", "<prefix> <red>You do not have enough money for this upgrade!");
        RESULT_ECONOMY_UNAVAILABLE = textFromLang(
                "result.economy-unavailable",
                "<prefix> <red>This upgrade costs money, but the economy is unavailable!"
        );

        // ------------------------------------------------------------------------------------------------------------------ DRILLS
        DRILL_NO_FUEL = textFromLang("drill.no-fuel", "<red>Out of fuel! Refuel the drill at an Upgrade Table.");
        DRILL_FUEL_ADDED = textFromLang(
                "drill.fuel-added",
                "<prefix> <green>Refueled <white>+<amount></white> <dark_gray>[<white><fuel></white>/<white><tank></white>]"
        );
        DRILL_FUEL_REJECTED = textFromLang(
                "drill.fuel-rejected",
                "<prefix> <red>Only fuel accepted by the drill can go there, and only when a drill is in the table!"
        );
        DRILL_TANK_FULL = textFromLang("drill.tank-full", "<prefix> <red>The tank is full!");
        DRILL_REFUEL_NAME = textFromLang("drill.refuel-name", "<gold>Refuel slot");
        DRILL_REFUEL_LORE = listFromLang("drill.refuel-lore", List.of(
                "<gray>Put drill fuel here,",
                "<gray>when a drill is in the table."
        ));
        DRILL_EFFECT_AREA = textFromLang("drill.effect-area", "<gray>Mines <white><size></white> <dark_gray>[<mode><dark_gray>]");
        DRILL_EFFECT_SPEED = textFromLang("drill.effect-speed", "<gray>Mining speed: <green>+<percent>%");
        DRILL_EFFECT_TANK = textFromLang("drill.effect-tank", "<gray>Tank: <green>+<bonus>");
        DRILL_EFFECT_STATTRAK = textFromLang("drill.effect-stattrak", "<gray>Counts the blocks you mine");
        DRILL_MODE_ONCE = textFromLang("drill.mode-once", "<green>fuel once");
        DRILL_MODE_PER_BLOCK = textFromLang("drill.mode-per-block", "<gold>fuel per block");

        GIVE_DRILL = textFromLang("command.give-drill", "<prefix> <green>Gave <white><drill></white> to <white><player></white>.");
        GIVE_FUEL = textFromLang("command.give-fuel", "<prefix> <green>Gave <white><amount>x <fuel></white> to <white><player></white>.");
        GIVE_UNKNOWN = textFromLang("command.give-unknown", "<prefix> <red>There is no drill / fuel with this id!");

        PARSING_DRILL_INVALID = textFromLang(
                "parsing.drill.invalid",
                "<prefix> <red>Drill <white><id></white> skipped: <reason>"
        );
        PARSING_FUEL_INVALID = textFromLang(
                "parsing.fuel.invalid",
                "<prefix> <red>Fuel <white><id></white> skipped: <reason>"
        );

        // ------------------------------------------------------------------------------------------------------------------ DATA ITEM
        DATA_NAME = textFromLang("data.name", "<gold>Item data");
        DATA_VALUE = textFromLang("data.value", "<gray>Value: <gold><value>");
        DATA_UPGRADES = textFromLang("data.upgrades", "<gray>Upgrades made: <white><count>");
        DATA_FUEL = textFromLang("data.fuel", "<gray>Fuel: <gold><fuel><dark_gray>/<yellow><tank>");
        DATA_SLOTS = textFromLang("data.slots", "<gray>Upgrade slots: <white><used><dark_gray>/<white><slots>");
        DATA_BLOCKS = textFromLang("data.blocks", "<gray>Blocks mined: <gold><blocks>");
        DATA_OWNER = textFromLang("data.owner", "<gray>Creator: <white><owner>");

        // ------------------------------------------------------------------------------------------------------------------ DRILL SLOTS
        SLOT_LOCKED_NAME = textFromLang("table.slot-locked-name", "<dark_gray>Locked");
        SLOT_LOCKED_LORE = listFromLang("table.slot-locked-lore", List.of("<gray>Put a drill in the table to unlock."));
        DRILL_UPGRADE_SLOT_NAME = textFromLang("drill.upgrade-slot-name", "<aqua>Upgrade slot");
        DRILL_UPGRADE_SLOT_LORE = listFromLang("drill.upgrade-slot-lore", List.of("<gray>Put a drill upgrade here."));
        DRILL_UPGRADE_REJECTED = textFromLang(
                "drill.upgrade-rejected",
                "<prefix> <red>This drill does not accept that item - only drill upgrades allowed for it fit here!"
        );
        DRILL_UPGRADE_DUPLICATE = textFromLang(
                "drill.upgrade-duplicate",
                "<prefix> <red>The drill already has an upgrade of this type!"
        );
        DRILL_UPGRADE_SLOT_LOCKED = textFromLang(
                "drill.upgrade-slot-locked",
                "<prefix> <red>This slot is locked, the drill has only <white><slots></white> upgrade slot(s)!"
        );
        DRILL_UPGRADE_NOT_REMOVABLE = textFromLang(
                "drill.upgrade-not-removable",
                "<prefix> <red>This upgrade is permanent and cannot be removed from the drill!"
        );
        DRILL_UPGRADE_PERMANENT_LORE = textFromLang("drill.upgrade-permanent-lore", "<red>Permanent - it cannot be removed!");

        GIVE_DRILL_UPGRADE = textFromLang(
                "command.give-drill-upgrade",
                "<prefix> <green>Gave <white><amount>x <upgrade></white> to <white><player></white>."
        );

        PARSING_DRILL_UPGRADE_INVALID = textFromLang(
                "parsing.drill-upgrade.invalid",
                "<prefix> <red>Drill upgrade <white><id></white> skipped: <reason>"
        );

        // ------------------------------------------------------------------------------------------------------------------ TOUGHNESS
        TOUGHNESS_LORE = textFromLang("toughness.lore", "<gray>Breakable Toughness: <white><value>");
        TOUGHNESS_TOO_TOUGH = textFromLang(
                "toughness.too-tough",
                "<red>This block is too tough for your tool! <gray>[needs <white><needed></white>, tool breaks <white><has></white>]"
        );
        TOUGHNESS_ADDED = textFromLang("toughness.added", "<prefix> <green><white><block></white> now has toughness <white><toughness></white>.");
        TOUGHNESS_REMOVED = textFromLang("toughness.removed", "<prefix> <gold>Removed the custom toughness of <white><block></white>.");
        TOUGHNESS_NOT_SET = textFromLang("toughness.not-set", "<prefix> <red><white><block></white> has no custom toughness!");
        TOUGHNESS_IN_CONFIG = textFromLang(
                "toughness.in-config",
                "<prefix> <red>The toughness of <white><block></white> is set in config.yml - change it there, or add the block with a new value."
        );
        TOUGHNESS_INVALID_BLOCK = textFromLang("toughness.invalid-block", "<prefix> <red><white><block></white> is not a block!");
        TOUGHNESS_LIST_EMPTY = textFromLang("toughness.list-empty", "<prefix> <gray>No block has a custom toughness yet.");
        TOUGHNESS_LIST_TITLE = textFromLang("toughness.list-title", "<dark_gray>Block toughness");
        TOUGHNESS_LIST_LEVEL = textFromLang("toughness.list-level", "<gray>Toughness: <white><toughness>");
        TOUGHNESS_LIST_SPEED = textFromLang("toughness.list-speed", "<gray>Mining speed: <white>x<speed>");
        TOUGHNESS_LIST_SOURCE_CONFIG = textFromLang("toughness.list-source-config", "<dark_gray>Set in config.yml");
        TOUGHNESS_LIST_SOURCE_COMMAND = textFromLang("toughness.list-source-command", "<dark_gray>Added with a command");
        TOUGHNESS_LIST_REMOVE = textFromLang("toughness.list-remove", "<yellow>Click to remove");
        DATA_TOUGHNESS = textFromLang("data.toughness", "<gray>Breakable toughness: <white><toughness>");
        PLACE_DENIED = textFromLang("table.place-denied", "<red>This item cannot be placed!");
        PARSING_TOUGHNESS_INVALID = textFromLang(
                "parsing.toughness.invalid",
                "<prefix> <red>Toughness <white><where></white>: <reason>"
        );

        // ------------------------------------------------------------------------------------------------------------------ CONFIRMATION MENU
        CONFIRM_TITLE = textFromLang("confirm.title", "<dark_red>Permanent upgrade");
        CONFIRM_INFO_NAME = textFromLang("confirm.info-name", "<red><b>Warning! This is permanent!");
        CONFIRM_INFO_LORE = listFromLang("confirm.info-lore", List.of(
                "<gray>You are installing <name><gray>.",
                "<red>Once installed, it can never be",
                "<red>removed from the drill.",
                "",
                "<gray>Do you want to continue?"
        ));
        CONFIRM_YES_NAME = textFromLang("confirm.yes-name", "<green><b>Confirm");
        CONFIRM_YES_LORE = listFromLang("confirm.yes-lore", List.of("<gray>Install the upgrade for good."));
        CONFIRM_NO_NAME = textFromLang("confirm.no-name", "<red><b>Cancel");
        CONFIRM_NO_LORE = listFromLang("confirm.no-lore", List.of("<gray>Go back, nothing is changed."));
        CONFIRM_ITEM_MISSING = textFromLang(
                "confirm.item-missing",
                "<prefix> <red>The upgrade item is no longer in your inventory!"
        );

        // ------------------------------------------------------------------------------------------------------------------ PARSING
        PARSING_UPGRADE_INVALID_ENCHANTMENT = textFromLang(
                "parsing.upgrade.invalid-enchantment",
                "<prefix> <red>Enchantment <white>'<enchantment>'</white> in upgrade <white><id></white> does not exist! Upgrade skipped."
        );
        PARSING_UPGRADE_INVALID_TYPE = textFromLang(
                "parsing.upgrade.invalid-type",
                "<prefix> <red>Tool type <white>'<type>'</white> in upgrade <white><id></white> is invalid; <gray>Available types: <types>"
        );
        PARSING_UPGRADE_INVALID_MATERIAL = textFromLang(
                "parsing.upgrade.invalid-material",
                "<prefix> <red>Material <white>'<material>'</white> in upgrade <white><id></white> is not a valid material! Upgrade skipped."
        );
        PARSING_UPGRADE_INVALID_MAX_LEVEL = textFromLang(
                "parsing.upgrade.invalid-max-level",
                "<prefix> <red>Max level <white>'<level>'</white> in upgrade <white><id></white> is invalid! <dark_gray>[1-255]"
        );
        PARSING_UPGRADE_INVALID_LEVELS = textFromLang(
                "parsing.upgrade.invalid-levels",
                "<prefix> <red>Levels <white>'<levels>'</white> in upgrade <white><id></white> are invalid! <dark_gray>[ex. 5, 0-9, 10+]"
        );
        PARSING_UPGRADE_NO_TYPES = textFromLang(
                "parsing.upgrade.no-types",
                "<prefix> <red>Upgrade <white><id></white> has no valid <gold>applies-to</gold> types! Upgrade skipped."
        );
    }

    // ================================================ UTILITY

    private Message textFromLang(String path, String defaultMsg) {
        return new Message(langFile.getString(path, defaultMsg), prefix);
    }

    /** Reads a list of messages [ex. item lore] from the lang file **/
    private List<Message> listFromLang(String path, List<String> defaultMsgs) {
        List<String> raw = langFile.isList(path) ? langFile.getStringList(path) : defaultMsgs;
        return raw.stream().map(line -> new Message(line, prefix)).toList();
    }

    public Message valueOf(String component) {
        return new Message(component, prefix);
    }

}
