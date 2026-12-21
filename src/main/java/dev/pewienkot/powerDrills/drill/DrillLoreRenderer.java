package dev.pewienkot.powerDrills.drill;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.upgrade.Upgrade;
import dev.pewienkot.powerDrills.util.Numbers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Writes the lore of a drill, configured in <code>drill-lore:</code> section of the config.
 * The default order is: enchantments, upgrades, fuel, the creator.
 * <p>
 * Lines alone in a line:
 * <ul>
 *     <li><code>&lt;enchants&gt;</code> - a line for every enchantment of the drill</li>
 *     <li><code>&lt;drill_upgrades&gt;</code> - a line for every upgrade slot [the upgrade, or an empty-slot line]</li>
 * </ul>
 * Placeholders: <code>&lt;fuel&gt;</code> <code>&lt;tank&gt;</code> <code>&lt;slots&gt;</code>
 * <code>&lt;slots_used&gt;</code> <code>&lt;owner&gt;</code> <code>&lt;drill_name&gt;</code>
 * <code>&lt;value&gt;</code> <code>&lt;blocks&gt;</code> [a line with &lt;blocks&gt; is hidden
 * until the StatTrak upgrade is installed]
 */
public class DrillLoreRenderer {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final PowerDrills plugin;

    public DrillLoreRenderer(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ====================================== APPLY

    /** Replaces the lines added by the plugin last time with the current ones **/
    public void apply(ItemStack item, ItemMeta meta, DrillData data, DrillType def) {
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());

        int previous = meta.getPersistentDataContainer()
                .getOrDefault(plugin.keyManager().LORE_LINES, PersistentDataType.INTEGER, 0);
        for (int i = 0; i < previous && !lore.isEmpty(); i++) lore.removeLast();

        List<Component> rendered = render(item, data, def);
        lore.addAll(rendered);

        plugin.toughness().syncLoreLine(item, meta, lore, def.toughness());

        meta.lore(lore);
        meta.getPersistentDataContainer().set(plugin.keyManager().LORE_LINES, PersistentDataType.INTEGER, rendered.size());
    }

    // ====================================== RENDER

    private List<Component> render(ItemStack item, DrillData data, DrillType def) {
        var config = plugin.configuration();
        boolean statTrak = plugin.drills().active(data, DrillUpgradeType.STATTRAK) != null;

        TagResolver common = TagResolver.resolver(
                Placeholder.unparsed("fuel", String.valueOf(data.fuel())),
                Placeholder.unparsed("tank", String.valueOf(plugin.drills().tank(def, data))),
                Placeholder.unparsed("slots", String.valueOf(def.slots())),
                Placeholder.unparsed("slots_used", String.valueOf(data.slotsUsed())),
                Placeholder.unparsed("blocks", String.valueOf(data.blocks())),
                Placeholder.unparsed("owner", data.ownerName()),
                Placeholder.unparsed("value", Numbers.format(plugin.upgradeService().valueOf(item))),
                Placeholder.parsed("drill_name", def.name())
        );

        List<Component> result = new ArrayList<>();

        for (String template : config.drillLoreLines()) {
            String stripped = template.strip();

            if (stripped.equalsIgnoreCase("<enchants>")) {
                result.addAll(enchantLines(item));
                continue;
            }

            if (stripped.equalsIgnoreCase("<drill_upgrades>")) {
                result.addAll(upgradeLines(def, data));
                continue;
            }

            // The counter is a secret until StatTrak is installed
            if (!statTrak && template.toLowerCase().contains("<blocks>")) continue;

            result.add(line(template, common));
        }

        return result;
    }

    /** One line per enchantment, the ones which are upgrades use the name from the config **/
    private List<Component> enchantLines(ItemStack item) {
        List<Component> lines = new ArrayList<>();

        item.getEnchantments().entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().getKey().asString()))
                .forEach(entry -> {
                    Enchantment enchantment = entry.getKey();

                    Component name = Component.translatable(enchantment);
                    for (Upgrade upgrade : plugin.upgradeRegistry().all()) {
                        if (upgrade.enchantment().equals(enchantment)) {
                            name = MINI.deserialize(upgrade.name());
                            break;
                        }
                    }

                    lines.add(line(plugin.configuration().drillEnchantLine(),
                            Placeholder.component("name", name),
                            Placeholder.unparsed("level", String.valueOf(entry.getValue()))));
                });

        return lines;
    }

    /** One line for every slot of the drill: the installed upgrade, or an empty-slot line **/
    private List<Component> upgradeLines(DrillType def, DrillData data) {
        List<Component> lines = new ArrayList<>();

        for (int i = 0; i < def.slots(); i++) {
            DrillUpgradeDef upgrade = data.slot(i) == null ? null : plugin.drillRegistry().upgrade(data.slot(i));

            if (upgrade == null) {
                lines.add(line(plugin.configuration().drillEmptySlotLine()));
            } else {
                lines.add(line(plugin.configuration().drillUpgradeLine(), Placeholder.parsed("name", upgrade.name())));
            }
        }

        return lines;
    }

    private Component line(String template, TagResolver... resolvers) {
        return MINI.deserialize(template, resolvers).decoration(TextDecoration.ITALIC, false);
    }

}
