package dev.pewienkot.powerDrills.drill;

import dev.pewienkot.powerDrills.util.ItemSpec;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An upgrade of drills, which is an <b>item</b>. Configured in the <code>drill-upgrades:</code> section of
 * <code>config.yml</code>. Upgrades are not tied to one drill - every drill decides which of them it accepts
 * with its white / black list.
 * <p>
 * The player puts the item into an upgrade slot of a drill, which is visible in the table when a drill is in it.
 *
 * @param id         Key of the section, also the id saved in the drill
 * @param type       Kind of the upgrade
 * @param item       Look of the item
 * @param name       MiniMessage name of the item
 * @param lore       MiniMessage lore of the item [the effect is added below it automatically]
 * @param removable  <code>false</code> = once installed, it can never be taken out of the drill
 * @param area       Area of the upgrade [only for {@link DrillUpgradeType#AREA}]
 * @param fuelMode   How the fuel is used [only for {@link DrillUpgradeType#AREA}]
 * @param breakSpeed Bonus to the mining speed, <code>0.5</code> = +50% [only for {@link DrillUpgradeType#SPEED}]
 * @param tankBonus  Bonus to the tank [only for {@link DrillUpgradeType#TANK}]
 */
public record DrillUpgradeDef(
        String id,
        DrillUpgradeType type,
        ItemSpec item,
        String name,
        List<String> lore,
        boolean removable,
        @Nullable AreaShape area,
        FuelMode fuelMode,
        double breakSpeed,
        int tankBonus
) {}
