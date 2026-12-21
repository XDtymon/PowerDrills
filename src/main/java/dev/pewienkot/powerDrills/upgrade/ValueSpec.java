package dev.pewienkot.powerDrills.upgrade;

import java.util.List;

/**
 * "Value" is a score of how good the item is. Every upgrade adds some value, the value of an item is the sum of
 * what all its upgrades gave.
 * <p>
 * The value gained for an upgrade from level <code>c</code> to <code>c + 1</code> is taken from the first tier
 * containing <code>c</code>, or from {@link #perLevel} if there is no such tier.
 *
 * @param perLevel Value added for every level without a tier
 * @param tiers    Values for ranges of levels
 */
public record ValueSpec(double perLevel, List<Tier> tiers) {

    public static final ValueSpec NONE = new ValueSpec(0, List.of());

    /** Value used for a range of levels **/
    public record Tier(LevelRange range, double value) {}

    /** @return Value gained by upgrading from the given level to the next one **/
    public double gain(int currentLevel) {
        for (Tier tier : tiers) {
            if (tier.range().contains(currentLevel)) return tier.value();
        }
        return perLevel;
    }

    /** @return Value given by the whole upgrade on the given level **/
    public double total(int level) {
        double sum = 0;
        for (int current = 0; current < level; current++) sum += gain(current);
        return sum;
    }

}
