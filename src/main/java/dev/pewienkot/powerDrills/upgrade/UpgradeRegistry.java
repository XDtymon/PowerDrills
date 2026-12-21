package dev.pewienkot.powerDrills.upgrade;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.registry.ParsingException;
import dev.pewienkot.powerDrills.util.ItemSpec;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Holds every {@link Upgrade} loaded from <code>config.yml</code>.
 * Broken entries are reported to the console and skipped, they never stop the plugin.
 * <p>
 * {@link #load()} - [Re]loads all upgrades
 */
public class UpgradeRegistry {

    // ====================================== FIELDS

    private final static MiniMessage MM = MiniMessage.miniMessage();

    // ====================================== FIELDS

    private final PowerDrills plugin;

    /** Upgrades in the order of the config **/
    private final Map<String, Upgrade> upgrades = new LinkedHashMap<>();

    // ====================================== INITIALIZATION

    public UpgradeRegistry(PowerDrills plugin) {
        this.plugin = plugin;
        load();
    }

    // ====================================== LOADING

    /** Clears the registry and loads all upgrades from the config **/
    public void load() {
        upgrades.clear();

        ConfigurationSection section = plugin.configuration().upgradesSection();
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(id);
                if (entry == null) continue;

                try {
                    upgrades.put(id, parse(id, entry));
                } catch (ParsingException e) {
                    plugin.getComponentLogger().warn(e.component());
                }
            }
        }

        plugin.messages().PLUGIN_UPGRADES_LOADED
                .message(Placeholder.unparsed("count", String.valueOf(upgrades.size())))
                .console();
    }

    /** Parses one entry of the <code>upgrades:</code> section **/
    private Upgrade parse(String id, ConfigurationSection entry) throws ParsingException {

        // --------- ENCHANTMENT
        String enchantmentName = entry.getString("enchantment", id);
        Enchantment enchantment = findEnchantment(enchantmentName);
        if (enchantment == null) {
            throw new ParsingException(
                    plugin.messages().PARSING_UPGRADE_INVALID_ENCHANTMENT,
                    Placeholder.unparsed("enchantment", enchantmentName),
                    Placeholder.unparsed("id", id)
            );
        }

        // --------- MAX LEVEL
        int maxLevel = entry.getInt("max-level", enchantment.getMaxLevel());
        if (maxLevel < 1 || maxLevel > 255) {
            throw new ParsingException(
                    plugin.messages().PARSING_UPGRADE_INVALID_MAX_LEVEL,
                    Placeholder.unparsed("level", String.valueOf(maxLevel)),
                    Placeholder.unparsed("id", id)
            );
        }

        // --------- ICON
        String iconName = entry.getString("icon", "ENCHANTED_BOOK");
        ItemSpec icon = ItemSpec.parse(iconName);
        if (icon == null) throw invalidMaterial(iconName, id);

        // --------- TOOL TYPES
        Set<ToolType> types = EnumSet.noneOf(ToolType.class);
        for (String typeName : entry.getStringList("applies-to")) {
            ToolType.parse(typeName).ifPresentOrElse(types::add, () -> plugin.getComponentLogger().warn(
                    plugin.messages().PARSING_UPGRADE_INVALID_TYPE.component(
                            Placeholder.unparsed("type", typeName),
                            Placeholder.unparsed("id", id),
                            Placeholder.unparsed("types", Arrays.stream(ToolType.values())
                                    .map(ToolType::name).collect(Collectors.joining(", ")))
                    )
            ));
        }
        if (types.isEmpty()) {
            throw new ParsingException(
                    plugin.messages().PARSING_UPGRADE_NO_TYPES,
                    Placeholder.unparsed("id", id)
            );
        }

        // --------- COST & VALUE
        List<CostTier> tiers = parseCost(id, entry.getConfigurationSection("cost"));
        ValueSpec value = parseValue(id, entry.get("value"), entry.getConfigurationSection("value"));

        return new Upgrade(
                id,
                enchantment,
                entry.getString("name", "<white>" + id),
                icon,
                types,
                maxLevel,
                entry.getBoolean("ignore-conflicts", false),
                entry.getString("permission"),
                tiers,
                value
        );
    }

    /**
     * Parses the <code>cost:</code> section. Every sub-section is one tier [its name is free to choose],
     * a missing section means "free"
     */
    private List<CostTier> parseCost(String id, ConfigurationSection cost) throws ParsingException {
        List<CostTier> tiers = new ArrayList<>();
        if (cost == null) return tiers;

        for (String key : cost.getKeys(false)) {
            ConfigurationSection tier = cost.getConfigurationSection(key);
            if (tier == null) continue;

            tiers.add(parseTier(id, tier, parseRange(id, tier.getString("levels", "0+"))));
        }

        return tiers;
    }

    /**
     * Parses one price tier: <code>items</code>, <code>xp</code> and <code>money</code> keys of the section.
     * Also used for the levels of drill upgrades
     * @param id    Id used in error messages
     * @param range Levels, for which the tier is used
     */
    public CostTier parseTier(String id, ConfigurationSection tier, LevelRange range) throws ParsingException {
        List<ItemRequirement> items = new ArrayList<>();

        ConfigurationSection itemsSection = tier.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String itemKey : itemsSection.getKeys(false)) {
                ConfigurationSection item = itemsSection.getConfigurationSection(itemKey);
                if (item != null) items.add(parseItem(id, item));
            }
        }

        return new CostTier(range, items, parseScalable(tier, "xp"), parseScalable(tier, "money"));
    }

    /** Parses one required item **/
    private ItemRequirement parseItem(String id, ConfigurationSection item) throws ParsingException {

        // A material or a Base64 head
        String materialName = item.getString("material", "");
        ItemSpec spec = ItemSpec.parse(materialName);
        if (spec == null) throw invalidMaterial(materialName, id);

        // Enchantments the item has to carry, ex. "unbreaking: 1"
        Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
        ConfigurationSection enchantSection = item.getConfigurationSection("enchantments");
        if (enchantSection != null) {
            for (String enchantName : enchantSection.getKeys(false)) {
                Enchantment enchantment = findEnchantment(enchantName);
                if (enchantment == null) {
                    plugin.getComponentLogger().warn(plugin.messages().PARSING_UPGRADE_INVALID_ENCHANTMENT.component(
                            Placeholder.unparsed("enchantment", enchantName),
                            Placeholder.unparsed("id", id)
                    ));
                    continue;
                }
                enchantments.put(enchantment, Math.max(1, enchantSection.getInt(enchantName, 1)));
            }
        }

        ItemStack viewItem = new ItemStack(spec.material());
        ItemMeta itemMeta = viewItem.getItemMeta();

        // ------- DISPLAY NAME
        String stringName = item.getString("name");
        if (stringName != null) {
            itemMeta.displayName(MM.deserialize(stringName));
        }

        // ------- ENCHANTMENTS
        for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
            itemMeta.addEnchant(entry.getKey(), entry.getValue(), true);
        }

        // ------- MODEL
        itemMeta.setItemModel(spec.model());

        // ------- LORE
        List<Component> newLore = new ArrayList<>();
        List<String> oldLore = item.getStringList("lore");
        for (String line : oldLore) {
            newLore.add(MM.deserialize(line));
        }

        itemMeta.lore(newLore);

        // ------- FLAGS
        itemMeta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        itemMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        viewItem.setItemMeta(itemMeta);

        viewItem.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS)
                .build()
        );

        return new ItemRequirement(
                viewItem,
                Math.max(1, item.getInt("amount", 1)),
                item.getInt("per-level", 0)
        );
    }

    /** Parses a number, which is either a plain value [<code>xp: 5</code>] or <code>base</code> + <code>per-level</code> **/
    private CostTier.Scalable parseScalable(ConfigurationSection section, String path) {
        if (section.isConfigurationSection(path)) {
            ConfigurationSection scalable = section.getConfigurationSection(path);
            if (scalable == null) return new CostTier.Scalable(section.getDouble(path, 0), 0);
            return new CostTier.Scalable(scalable.getDouble("base", 0), scalable.getDouble("per-level", 0));
        }
        return new CostTier.Scalable(section.getDouble(path, 0), 0);
    }

    /**
     * Parses <code>value:</code>
     * <ul>
     *     <li><code>value: 5</code> - 5 value for every level</li>
     *     <li>a section - <code>default</code> for levels without a tier, every other sub-section is a tier
     *     with <code>levels</code> and <code>value</code></li>
     * </ul>
     */
    private ValueSpec parseValue(String id, Object raw, ConfigurationSection section) throws ParsingException {
        if (raw instanceof Number number) return new ValueSpec(number.doubleValue(), List.of());
        if (section == null) return ValueSpec.NONE;

        List<ValueSpec.Tier> tiers = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            ConfigurationSection tier = section.getConfigurationSection(key);
            if (tier == null) continue;
            tiers.add(new ValueSpec.Tier(parseRange(id, tier.getString("levels", "0+")), tier.getDouble("value", 0)));
        }

        return new ValueSpec(section.getDouble("default", 0), tiers);
    }

    public LevelRange parseRange(String id, String raw) throws ParsingException {
        try {
            return LevelRange.parse(raw);
        } catch (IllegalArgumentException e) {
            throw new ParsingException(
                    plugin.messages().PARSING_UPGRADE_INVALID_LEVELS,
                    Placeholder.unparsed("levels", raw),
                    Placeholder.unparsed("id", id)
            );
        }
    }

    private ParsingException invalidMaterial(String material, String id) {
        return new ParsingException(
                plugin.messages().PARSING_UPGRADE_INVALID_MATERIAL,
                Placeholder.unparsed("material", material),
                Placeholder.unparsed("id", id)
        );
    }

    /**
     * @param name Key of the enchantment, ex. <code>efficiency</code> or <code>minecraft:efficiency</code>
     * @return The {@link Enchantment}, or <code>null</code> if it does not exist
     */
    public Enchantment findEnchantment(String name) {
        String lower = name.trim().toLowerCase(Locale.ROOT);
        NamespacedKey key = lower.contains(":") ? NamespacedKey.fromString(lower) : NamespacedKey.minecraft(lower);
        if (key == null) return null;

        Registry<Enchantment> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
        return registry.get(key);
    }

    // ====================================== ACCESS

    /** @return All loaded upgrades **/
    public Collection<Upgrade> all() {
        return upgrades.values();
    }

    /** @return <code>true</code>, if any upgrade costs money [Vault is needed] **/
    public boolean usesMoney() {
        return upgrades.values().stream().anyMatch(Upgrade::usesMoney);
    }

    /** @return Upgrades, which can be used on the given item, in the config's order **/
    public List<Upgrade> forItem(ItemStack item) {
        List<Upgrade> result = new ArrayList<>();
        for (Upgrade upgrade : upgrades.values()) {
            if (ToolType.matchesAny(upgrade.appliesTo(), item)) result.add(upgrade);
        }
        return result;
    }

}
