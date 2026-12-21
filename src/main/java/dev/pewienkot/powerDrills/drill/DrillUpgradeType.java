package dev.pewienkot.powerDrills.drill;

import java.util.Locale;
import java.util.Optional;

/**
 * Kinds of upgrades which can be installed in a drill's upgrade slot.
 * The config key of a type is its lowercase name, ex. <code>area</code>.
 */
public enum DrillUpgradeType {

    /** Mines more blocks at once, ex. 3x3x1 **/
    AREA,

    /** Faster mining [block break speed] **/
    SPEED,

    /** Bigger fuel tank **/
    TANK,

    /** Counts the blocks mined with the drill **/
    STATTRAK;

    /** @return Key used in <code>config.yml</code> and in the item's data **/
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return The type of the given key, if it exists **/
    public static Optional<DrillUpgradeType> parse(String key) {
        try {
            return Optional.of(valueOf(key.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
