package dev.pewienkot.powerDrills.upgrade;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.util.Numbers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes the custom lore of upgraded items, defined in <code>item-lore:</code> section of the config.
 * <p>
 * Placeholders [<code>UPGRADE</code> is the id of an upgrade from the config]:
 * <ul>
 *     <li><code>&lt;value&gt;</code> - value of the whole item</li>
 *     <li><code>&lt;upgrade_count&gt;</code> - how many upgrades were bought for the item</li>
 *     <li><code>&lt;level_UPGRADE&gt;</code>, <code>&lt;max_UPGRADE&gt;</code> - level / max level</li>
 *     <li><code>&lt;value_UPGRADE&gt;</code> - value given by that upgrade</li>
 *     <li><code>&lt;upgrade_UPGRADE&gt;</code> - a ready line, ex. " - Efficiency: 5"
 *     [the whole line is skipped when the item doesn't have the upgrade]</li>
 *     <li><code>&lt;upgrades&gt;</code> - [alone in a line] all <code>&lt;upgrade_UPGRADE&gt;</code> lines of the item</li>
 * </ul>
 * Lines added by the plugin are remembered, so the next upgrade replaces them instead of stacking new ones.
 */
public class ItemLoreRenderer {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final Pattern UPGRADE_TAG = Pattern.compile("<upgrade_([a-z0-9_-]+)>", Pattern.CASE_INSENSITIVE);

    private final PowerDrills plugin;

    public ItemLoreRenderer(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ====================================== APPLY

    /**
     * Writes the lore into the item's meta
     * @param item        The upgraded item [its enchantments are already final]
     * @param meta        Meta of the item, which will be changed
     * @param upgradeCount Amount of upgrades bought for the item
     * @param value       Total value of the item
     */
    public void apply(ItemStack item, ItemMeta meta, int upgradeCount, double value) {
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());

        if (plugin.configuration().loreEnabled()) {

            // Remove what we have added last time [always at the end of the lore]
            int previous = meta.getPersistentDataContainer()
                    .getOrDefault(plugin.keyManager().LORE_LINES, PersistentDataType.INTEGER, 0);
            for (int i = 0; i < previous && !lore.isEmpty(); i++) lore.removeLast();

            List<Component> rendered = render(item, upgradeCount, value);
            lore.addAll(rendered);

            meta.getPersistentDataContainer().set(plugin.keyManager().LORE_LINES, PersistentDataType.INTEGER, rendered.size());
        }

        // "Breakable Toughness: X" is always the first line of a tool
        plugin.toughness().syncLoreLine(item, meta, lore, plugin.toughness().toolToughness(item));

        meta.lore(lore);
    }

    // ====================================== RENDER

    /** @return Lines of the configured lore with all placeholders replaced **/
    @SuppressWarnings("unsubstituted")
    public List<Component> render(ItemStack item, int upgradeCount, double value) {
        TagResolver.Builder resolvers = TagResolver.builder()
                .resolver(Placeholder.unparsed("value", Numbers.format(value)))
                .resolver(Placeholder.unparsed("upgrade_count", String.valueOf(upgradeCount)));

        List<Component> upgradeLines = new ArrayList<>();

        // Does the item have the upgrade? Used to skip lines of upgrades which are missing
        Map<String, Boolean> owned = new HashMap<>();

        for (Upgrade upgrade : plugin.upgradeRegistry().forItem(item)) {
            String key = upgrade.tagKey();
            int level = item.getEnchantmentLevel(upgrade.enchantment());
            String upgradeValue = Numbers.format(upgrade.value().total(level));


            resolvers.resolver(Placeholder.unparsed("level_" + key, String.valueOf(level)));
            resolvers.resolver(Placeholder.unparsed("max_" + key, String.valueOf(upgrade.maxLevel())));
            resolvers.resolver(Placeholder.unparsed("value_" + key, upgradeValue));

            Component line = Component.empty();
            if (level > 0) {
                // Inside the line <value> and <level> belong to this one upgrade
                line = MINI.deserialize(plugin.configuration().upgradeLineFormat(),
                        Placeholder.parsed("name", upgrade.name()),
                        Placeholder.unparsed("level", String.valueOf(level)),
                        Placeholder.unparsed("max", String.valueOf(upgrade.maxLevel())),
                        Placeholder.unparsed("value", upgradeValue)
                ).decoration(TextDecoration.ITALIC, false);
                upgradeLines.add(line);
            }

            owned.put(key, level > 0);
            resolvers.resolver(Placeholder.component("upgrade_" + key, line));
        }

        TagResolver resolver = resolvers.build();
        List<Component> result = new ArrayList<>();

        for (String template : plugin.configuration().loreLines()) {

            // --------- <upgrades> alone in a line = one line for each upgrade
            if (template.strip().equalsIgnoreCase("<upgrades>")) {
                result.addAll(upgradeLines);
                continue;
            }

            // --------- lines of upgrades the item doesn't have are dropped
            if (referencesMissingUpgrade(template, owned)) continue;

            result.add(MINI.deserialize(template, resolver).decoration(TextDecoration.ITALIC, false));
        }

        return result;
    }

    /** @return <code>true</code>, if the line uses &lt;upgrade_UPGRADE&gt; of an upgrade the item doesn't have **/
    private boolean referencesMissingUpgrade(String template, Map<String, Boolean> owned) {
        Matcher matcher = UPGRADE_TAG.matcher(template);
        while (matcher.find()) {
            Boolean has = owned.get(matcher.group(1).toLowerCase());
            if (has != null && !has) return true;
        }
        return false;
    }

}
