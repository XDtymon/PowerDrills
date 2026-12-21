package dev.pewienkot.powerDrills.toughness;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.drill.DrillData;
import dev.pewienkot.powerDrills.drill.DrillType;
import dev.pewienkot.powerDrills.upgrade.ToolType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block toughness. Every block has toughness <code>1</code>, unless it is listed in the <code>toughnesses:</code>
 * section of the config, or was added with <code>/upgradetable toughness-manager add</code>
 * [saved in <code>toughness.yml</code>, and winning over the config].
 * <p>
 * A tool breaks only blocks, which are not tougher than the tool: {@link #toolToughness(ItemStack)}.
 * A tough block can also be mined slower, see {@link #speed(int)}.
 * <p>
 * {@link #load()} - [Re]loads the config and the file
 * <p>
 * {@link #of(Material)} - Toughness of a block
 * <p>
 * {@link #canBreak(ItemStack, Material)} - May the tool break the block?
 */
public class ToughnessManager {

    // ====================================== TYPES

    /** Where the toughness of a block was set **/
    public enum Source { CONFIG, COMMAND }

    /** A block with a custom toughness **/
    public record Entry(Material block, int toughness, Source source) {}

    /** What happened to a block after {@link #remove(Material)} **/
    public enum RemoveResult {
        REMOVED,
        /** The toughness is set in <code>config.yml</code>, so it can't be removed with a command **/
        IN_CONFIG,
        NOT_SET
    }

    // ====================================== FIELDS

    private final PowerDrills plugin;
    private final File file;

    /** Blocks from <code>toughnesses:</code> of the config **/
    private final Map<Material, Integer> configBlocks = new HashMap<>();

    /** Blocks added with the command **/
    private final Map<Material, Integer> commandBlocks = new LinkedHashMap<>();

    /** Mining speed multiplier of every toughness level **/
    private final Map<Integer, Double> speeds = new HashMap<>();

    /** Toughness of tools, by material **/
    private final Map<Material, Integer> toolMaterials = new HashMap<>();

    // ====================================== INITIALIZATION

    public ToughnessManager(PowerDrills plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "toughness.yml");
        load();
    }

    // ====================================== LOADING

    /** Clears everything and loads the config and <code>toughness.yml</code> **/
    public void load() {
        configBlocks.clear();
        commandBlocks.clear();
        speeds.clear();
        toolMaterials.clear();

        loadConfig();
        loadTools();
        loadFile();
    }

    /** Reads the <code>toughnesses:</code> section: a level, its blocks and its speed multiplier **/
    private void loadConfig() {
        ConfigurationSection root = plugin.getConfig().getConfigurationSection("toughnesses");
        if (root == null) return;

        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) continue;

            int level;
            try {
                level = Integer.parseInt(key.trim());
            } catch (NumberFormatException e) {
                level = 0;
            }
            if (level < 1) {
                warn("'" + key + "'", "the toughness has to be a natural number [1, 2, 3...]");
                continue;
            }

            double speed = section.getDouble("speed", 1.0);
            if (speed <= 0) {
                warn("'" + key + "'", "speed has to be above 0, using 1.0");
                speed = 1.0;
            }
            speeds.put(level, speed);

            for (String name : section.getStringList("blocks")) {
                Material block = Material.matchMaterial(name);
                if (block == null || !block.isBlock() || block.isAir()) {
                    warn("'" + key + "'", "'" + name + "' is not a block");
                    continue;
                }
                configBlocks.put(block, level);
            }
        }
    }

    /** Reads <code>toughness.tools:</code> - a toughness for materials of tools **/
    private void loadTools() {
        ConfigurationSection tools = plugin.getConfig().getConfigurationSection("toughness.tools");
        if (tools == null) return;

        for (String name : tools.getKeys(false)) {
            Material material = Material.matchMaterial(name);
            int value = tools.getInt(name, 1);

            if (material == null || !material.isItem() || value < 1) {
                warn("tools." + name, "it has to be an item material with a natural number as the toughness");
                continue;
            }
            toolMaterials.put(material, value);
        }
    }

    private void loadFile() {
        if (!file.exists()) return;

        ConfigurationSection blocks = YamlConfiguration.loadConfiguration(file).getConfigurationSection("blocks");
        if (blocks == null) return;

        for (String name : blocks.getKeys(false)) {
            Material block = Material.matchMaterial(name);
            int value = blocks.getInt(name, 1);

            if (block == null || !block.isBlock() || value < 1) {
                plugin.getLogger().warning("Skipping invalid entry '" + name + "' in toughness.yml");
                continue;
            }
            commandBlocks.put(block, value);
        }
    }

    /** Saves the blocks added with the command **/
    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        commandBlocks.forEach((block, value) -> yaml.set("blocks." + block.name(), value));

        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save toughness.yml: " + e.getMessage());
        }
    }

    private void warn(String where, String reason) {
        plugin.getComponentLogger().warn(plugin.messages().PARSING_TOUGHNESS_INVALID.component(
                Placeholder.unparsed("where", where),
                Placeholder.unparsed("reason", reason)
        ));
    }

    // ====================================== BLOCKS

    /** @return Toughness of the block, <code>1</code> if it has no custom one **/
    public int of(Material block) {
        Integer custom = commandBlocks.get(block);
        if (custom == null) custom = configBlocks.get(block);
        return custom == null ? 1 : custom;
    }

    /** @return Mining speed multiplier of blocks of the toughness, <code>1.0</code> = no change **/
    public double speed(int toughness) {
        return speeds.getOrDefault(toughness, 1.0);
    }

    /** Sets a custom toughness of the block and saves it **/
    public void add(Material block, int toughness) {
        commandBlocks.put(block, Math.max(1, toughness));
        save();
    }

    /** Removes a toughness added with the command **/
    public RemoveResult remove(Material block) {
        if (commandBlocks.remove(block) != null) {
            save();
            return RemoveResult.REMOVED;
        }
        return configBlocks.containsKey(block) ? RemoveResult.IN_CONFIG : RemoveResult.NOT_SET;
    }

    /** @return Every block with a custom toughness, the weakest first. The command wins over the config **/
    public List<Entry> entries() {
        Map<Material, Entry> merged = new LinkedHashMap<>();
        configBlocks.forEach((block, value) -> merged.put(block, new Entry(block, value, Source.CONFIG)));
        commandBlocks.forEach((block, value) -> merged.put(block, new Entry(block, value, Source.COMMAND)));

        List<Entry> list = new ArrayList<>(merged.values());
        list.sort(Comparator.comparingInt(Entry::toughness).thenComparing(entry -> entry.block().name()));
        return list;
    }

    // ====================================== TOOLS

    /**
     * @return Toughness of blocks the tool is able to break. A tool without any value breaks <code>1</code>.
     * The value comes from the item's own setting, from its drill, or from <code>toughness.tools</code> of the config
     */
    public int toolToughness(@Nullable ItemStack tool) {
        if (tool == null || tool.isEmpty()) return 1;

        if (tool.hasItemMeta()) {
            Integer own = tool.getItemMeta().getPersistentDataContainer()
                    .get(plugin.keyManager().TOOL_TOUGHNESS, PersistentDataType.INTEGER);
            if (own != null) return Math.max(1, own);
        }

        DrillData data = plugin.drills().read(tool);
        DrillType def = data == null ? null : plugin.drills().def(data);
        if (def != null) return def.toughness();

        return toolMaterials.getOrDefault(tool.getType(), 1);
    }

    /** @return <code>true</code>, if the tool is allowed to break the block **/
    public boolean canBreak(@Nullable ItemStack tool, Material block) {
        if (!plugin.configuration().toughnessEnabled()) return true;
        return toolToughness(tool) >= of(block);
    }

    /** @return <code>true</code>, if the item is a tool, which shows its toughness in the lore **/
    public boolean applicable(ItemStack item) {
        if (item == null || item.isEmpty()) return false;

        if (plugin.drills().isDrill(item) || ToolType.TOOL.matches(item) || toolMaterials.containsKey(item.getType())) {
            return true;
        }
        return item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer()
                .has(plugin.keyManager().TOOL_TOUGHNESS, PersistentDataType.INTEGER);
    }

    // ====================================== LORE

    /** @return The first line of a tool's lore: <code>Breakable Toughness: 1</code> **/
    public Component line(int value) {
        return plugin.messages().TOUGHNESS_LORE.component(Placeholder.unparsed("value", String.valueOf(value)));
    }

    /**
     * Makes the "Breakable Toughness" line the <b>first</b> line of the lore, replacing the one from last time.
     * Used by every lore renderer while it edits a meta. Does nothing for items which are not tools.
     * @param lore  The lore being built, it is changed
     * @param value Toughness shown in the line
     */
    public void syncLoreLine(ItemStack item, ItemMeta meta, List<Component> lore, int value) {
        var pdc = meta.getPersistentDataContainer();
        var key = plugin.keyManager().TOUGHNESS_LINE;

        // Remove ours from last time, it is always the first line
        if (pdc.has(key, PersistentDataType.INTEGER) && !lore.isEmpty()) lore.removeFirst();
        pdc.remove(key);

        if (!plugin.configuration().toughnessLore() || !applicable(item)) return;

        lore.addFirst(line(value));
        pdc.set(key, PersistentDataType.INTEGER, 1);
    }

    /**
     * @return A copy of the tool with the up to date toughness line, <code>null</code> if nothing has to change.
     * Used when a tool is put into the table
     */
    public @Nullable ItemStack withLoreLine(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !plugin.configuration().toughnessLore() || !applicable(item)) return null;

        int value = toolToughness(item);
        ItemMeta meta = item.getItemMeta();
        List<Component> lore = meta.lore();

        boolean flagged = meta.getPersistentDataContainer().has(plugin.keyManager().TOUGHNESS_LINE, PersistentDataType.INTEGER);
        if (flagged && lore != null && !lore.isEmpty() && lore.getFirst().equals(line(value))) return null;

        ItemStack copy = item.clone();
        copy.editMeta(edited -> {
            List<Component> lines = edited.lore() == null ? new ArrayList<>() : new ArrayList<>(edited.lore());
            syncLoreLine(copy, edited, lines, value);
            edited.lore(lines);
        });
        return copy;
    }

}
