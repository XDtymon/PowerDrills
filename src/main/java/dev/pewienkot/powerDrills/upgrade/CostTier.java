package dev.pewienkot.powerDrills.upgrade;

import java.util.List;

/**
 * Price used for a range of levels. Example: diamonds for levels 0-9, a netherite ingot for level 10,
 * and diamonds again for levels 11-19 are three tiers.
 *
 * @param range Levels, for which the tier is used
 * @param items Items to pay, all of them are needed
 * @param xp    XP levels to pay
 * @param money Money to pay [Vault]
 */
public record CostTier(LevelRange range, List<ItemRequirement> items, Scalable xp, Scalable money) {

    /**
     * Number, which grows with every level of the tier: <code>base + perLevel * offset</code>
     *
     * @param base     Value on the first level of the tier
     * @param perLevel Value added for every next level
     */
    public record Scalable(double base, double perLevel) {

        public static final Scalable ZERO = new Scalable(0, 0);

        public double at(int offset) {
            return Math.max(0, base + perLevel * offset);
        }

        public boolean isZero() {
            return base <= 0 && perLevel <= 0;
        }
    }

    /** One item of the price with its final amount **/
    public record ItemPrice(ItemRequirement requirement, int amount) {}

    /**
     * Price of one specific upgrade
     *
     * @param items Items to pay
     * @param xp    XP levels to pay
     * @param money Money to pay
     */
    public record ResolvedCost(List<ItemPrice> items, int xp, double money) {

        public static final ResolvedCost FREE = new ResolvedCost(List.of(), 0, 0);

        public boolean isFree() {
            return items.isEmpty() && xp <= 0 && money <= 0;
        }
    }

    /** @return Final price of the upgrade from the given current level **/
    public ResolvedCost resolve(int currentLevel) {
        int offset = range.offset(currentLevel);

        List<ItemPrice> prices = items.stream()
                .map(item -> new ItemPrice(item, item.amountAt(offset)))
                .toList();

        return new ResolvedCost(prices, (int) Math.round(xp.at(offset)), money.at(offset));
    }

}
