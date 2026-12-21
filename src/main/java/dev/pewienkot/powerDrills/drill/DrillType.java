package dev.pewienkot.powerDrills.drill;

import dev.pewienkot.powerDrills.util.ItemSpec;

import java.util.Set;

/**
 * A kind of drill, configured in the <code>drills:</code> section of <code>config.yml</code>.
 *
 * @param id                Key of the section
 * @param item              Look of the item
 * @param name              MiniMessage name of the item
 * @param tank              Size of the fuel tank, without upgrades
 * @param slots             Number of upgrade slots, at most {@link #MAX_SLOTS}
 * @param fuelPerBlock      Fuel used for one mined block
 * @param toughness         Toughness of blocks the drill is able to break, 1 = only the weakest
 * @param fuelBar           Does the durability bar of the item show the fuel?
 * @param onlyPreferredTool Does the area upgrade mine only blocks, which the drill is made for?
 * @param sneakDisablesArea Does sneaking turn the area off?
 * @param upgradeWhitelist  Ids of the only upgrades the drill accepts, empty = no limit
 * @param upgradeBlacklist  Ids of upgrades the drill never accepts
 * @param fuelWhitelist     Ids of the only fuels the drill accepts, empty = no limit
 * @param fuelBlacklist     Ids of fuels the drill never accepts
 */
public record DrillType(
        String id,
        ItemSpec item,
        String name,
        int tank,
        int slots,
        int fuelPerBlock,
        int toughness,
        boolean fuelBar,
        boolean onlyPreferredTool,
        boolean sneakDisablesArea,
        Set<String> upgradeWhitelist,
        Set<String> upgradeBlacklist,
        Set<String> fuelWhitelist,
        Set<String> fuelBlacklist
) {

    /** Number of upgrade slots the table has room for **/
    public static final int MAX_SLOTS = 3;

    /** @return <code>true</code>, if the drill accepts the fuel **/
    public boolean accepts(FuelDef fuel) {
        return allowed(fuelWhitelist, fuelBlacklist, fuel.id());
    }

    /** @return <code>true</code>, if the drill accepts the upgrade **/
    public boolean accepts(DrillUpgradeDef upgrade) {
        return allowed(upgradeWhitelist, upgradeBlacklist, upgrade.id());
    }

    /** The blacklist always wins, an empty whitelist lets everything through **/
    private static boolean allowed(Set<String> whitelist, Set<String> blacklist, String id) {
        if (blacklist.contains(id)) return false;
        return whitelist.isEmpty() || whitelist.contains(id);
    }
}
