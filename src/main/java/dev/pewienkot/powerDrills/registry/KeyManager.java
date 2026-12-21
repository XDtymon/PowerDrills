package dev.pewienkot.powerDrills.registry;

import dev.pewienkot.powerDrills.PowerDrills;
import org.bukkit.NamespacedKey;

/**
 * Class for managing {@link NamespacedKey}s
 */
public class KeyManager {

    // =========================== FIELDS

    /** Key used for counting how many upgrades were made on the item **/
    public final NamespacedKey UPGRADE_COUNT;

    /** Key used for saving the item's value [see ValueSpec] **/
    public final NamespacedKey UPGRADE_VALUE;

    /** Key used for remembering how many lore lines were added by the plugin **/
    public final NamespacedKey LORE_LINES;

    // --------------------------- TOUGHNESS
    /** Optional override of the toughness a tool can break, saved on the item **/
    public final NamespacedKey TOOL_TOUGHNESS;
    /** Marks that the first line of the item's lore is the "Breakable Toughness" line of the plugin **/
    public final NamespacedKey TOUGHNESS_LINE;
    /** Key of the mining speed modifier given to a player digging a tough block **/
    public final NamespacedKey TOUGHNESS_SPEED;

    // --------------------------- DRILLS
    /** Marks an item as a drill, holds the id of the drill **/
    public final NamespacedKey DRILL_ID;
    public final NamespacedKey DRILL_FUEL;
    public final NamespacedKey DRILL_OWNER;
    public final NamespacedKey DRILL_OWNER_NAME;
    /** Upgrades in the slots of a drill, ex. <code>area-1;;speed-2</code> **/
    public final NamespacedKey DRILL_SLOTS;
    /** Blocks counted by StatTrak **/
    public final NamespacedKey DRILL_BLOCKS;
    /** Key of the mining speed bonus of a drill [attribute modifier] **/
    public final NamespacedKey DRILL_SPEED;
    /** Marks an item as a drill upgrade, holds the id of the upgrade **/
    public final NamespacedKey DRILL_UPGRADE;
    /** Marks an item as drill fuel, holds the id of the fuel **/
    public final NamespacedKey FUEL_TYPE;

    // =========================== REGISTRY

    public KeyManager(PowerDrills plugin) {
        this.UPGRADE_COUNT = new NamespacedKey(plugin, "upgrade_count");
        this.UPGRADE_VALUE = new NamespacedKey(plugin, "upgrade_value");
        this.LORE_LINES = new NamespacedKey(plugin, "lore_lines");

        this.TOOL_TOUGHNESS = new NamespacedKey(plugin, "tool_toughness");
        this.TOUGHNESS_LINE = new NamespacedKey(plugin, "toughness_line");
        this.TOUGHNESS_SPEED = new NamespacedKey(plugin, "toughness_speed");

        this.DRILL_ID = new NamespacedKey(plugin, "drill_id");
        this.DRILL_FUEL = new NamespacedKey(plugin, "drill_fuel");
        this.DRILL_OWNER = new NamespacedKey(plugin, "drill_owner");
        this.DRILL_OWNER_NAME = new NamespacedKey(plugin, "drill_owner_name");
        this.DRILL_SLOTS = new NamespacedKey(plugin, "drill_slots");
        this.DRILL_BLOCKS = new NamespacedKey(plugin, "drill_blocks");
        this.DRILL_SPEED = new NamespacedKey(plugin, "drill_speed");
        this.DRILL_UPGRADE = new NamespacedKey(plugin, "drill_upgrade");
        this.FUEL_TYPE = new NamespacedKey(plugin, "fuel_type");
    }

}
