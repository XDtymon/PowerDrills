package dev.pewienkot.powerDrills.upgrade;

import dev.pewienkot.powerDrills.util.ItemSpec;
import org.bukkit.enchantments.Enchantment;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One upgrade configured in <code>upgrades:</code> section of <code>config.yml</code>.
 *
 * @param id               Key of the section in the config
 * @param enchantment      Enchantment raised by the upgrade
 * @param name             MiniMessage name displayed in the menu
 * @param icon             Material of the menu button
 * @param appliesTo        Tool types, which can use this upgrade
 * @param maxLevel         Highest reachable level [may exceed the vanilla one]
 * @param ignoreConflicts  Skip the enchantment conflict check?
 * @param permission       Permission needed to use this upgrade, <code>null</code> if none
 * @param tiers            Prices for ranges of levels, a level without a tier is free
 * @param value            How much value the upgrade gives
 */
public record Upgrade(
        String id,
        Enchantment enchantment,
        String name,
        ItemSpec icon,
        Set<ToolType> appliesTo,
        int maxLevel,
        boolean ignoreConflicts,
        @Nullable String permission,
        List<CostTier> tiers,
        ValueSpec value
) {

    /** @return Price of the upgrade from the given current level **/
    public CostTier.ResolvedCost costAt(int currentLevel) {
        for (CostTier tier : tiers) {
            if (tier.range().contains(currentLevel)) return tier.resolve(currentLevel);
        }
        return CostTier.ResolvedCost.FREE;
    }

    /** @return <code>true</code>, if any level of this upgrade costs money **/
    public boolean usesMoney() {
        return tiers.stream().anyMatch(tier -> !tier.money().isZero());
    }

    /**
     * @return Name used in lore placeholders, ex. <code>&lt;level_efficiency&gt;</code>.
     * Only lowercase letters, digits, '_' and '-' are kept, because MiniMessage tags can't contain more
     */
    public String tagKey() {
        return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
    }

}
