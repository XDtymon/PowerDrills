package dev.pewienkot.powerDrills.table;

import dev.pewienkot.powerDrills.PowerDrills;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers which blocks are Upgrade Tables [set with <code>/upgradetable apply</code>].
 * Saved in <code>tables.yml</code> inside of the plugin's folder.
 * <p>
 * {@link #add(Block)} / {@link #remove(Block)} - Register / unregister a table, saves the file
 * <p>
 * {@link #isTable(Block)} - Is the block a table?
 */
public class TableManager {

    // ====================================== KEY

    /** Position of a table, the world is stored as its {@link UUID} **/
    private record TableKey(UUID world, int x, int y, int z) {

        static TableKey of(Block block) {
            return new TableKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
        }

        String serialize() {
            return world + ";" + x + ";" + y + ";" + z;
        }

        static TableKey parse(String raw) {
            String[] parts = raw.split(";");
            return new TableKey(
                    UUID.fromString(parts[0]),
                    Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])
            );
        }
    }

    // ====================================== FIELDS

    private final PowerDrills plugin;
    private final File file;

    private final Set<TableKey> tables = ConcurrentHashMap.newKeySet();

    // ====================================== INITIALIZATION

    public TableManager(PowerDrills plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "tables.yml");
        load();
    }

    // ====================================== LOAD / SAVE

    /** Loads the tables from the file **/
    private void load() {
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String raw : yaml.getStringList("tables")) {
            try {
                tables.add(TableKey.parse(raw));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Skipping invalid table entry in tables.yml: " + raw);
            }
        }
    }

    /** Saves the tables to the file **/
    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();

        List<String> serialized = new ArrayList<>();
        tables.forEach(key -> serialized.add(key.serialize()));
        yaml.set("tables", serialized);

        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save tables.yml: " + e.getMessage());
        }
    }

    // ====================================== ACCESS

    /** @return <code>true</code>, if the block is an Upgrade Table **/
    public boolean isTable(Block block) {
        return tables.contains(TableKey.of(block));
    }

    /** @return <code>false</code>, if the block already was a table **/
    public boolean add(Block block) {
        boolean added = tables.add(TableKey.of(block));
        if (added) save();
        return added;
    }

    /** @return <code>false</code>, if the block wasn't a table **/
    public boolean remove(Block block) {
        boolean removed = tables.remove(TableKey.of(block));
        if (removed) save();
        return removed;
    }

    /** @return Amount of registered tables **/
    public int size() {
        return tables.size();
    }

}
