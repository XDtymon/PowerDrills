package dev.pewienkot.powerDrills.upgrade;

import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Kinds of items, which an {@link Upgrade} can be applied to.
 * Types are matched by the {@link Material}'s name, so new vanilla tools [ex. spears] work out of the box.
 * <p>
 * The first group are the <b>basic</b> types, the last ones [WEAPON, TOOL, ARMOR, ANY] are <b>groups</b>.
 */
public enum ToolType {

    // ------------------------------------------------ BASIC TYPES
    PICKAXE(n -> n.endsWith("_PICKAXE")),
    AXE(n -> n.endsWith("_AXE")),
    SHOVEL(n -> n.endsWith("_SHOVEL")),
    HOE(n -> n.endsWith("_HOE")),
    SWORD(n -> n.endsWith("_SWORD")),
    SPEAR(n -> n.endsWith("_SPEAR")),
    BOW(n -> n.equals("BOW")),
    CROSSBOW(n -> n.equals("CROSSBOW")),
    TRIDENT(n -> n.equals("TRIDENT")),
    MACE(n -> n.equals("MACE")),
    FISHING_ROD(n -> n.equals("FISHING_ROD")),
    SHEARS(n -> n.equals("SHEARS")),
    SHIELD(n -> n.equals("SHIELD")),
    ELYTRA(n -> n.equals("ELYTRA")),
    HELMET(n -> n.endsWith("_HELMET")),
    CHESTPLATE(n -> n.endsWith("_CHESTPLATE")),
    LEGGINGS(n -> n.endsWith("_LEGGINGS")),
    BOOTS(n -> n.endsWith("_BOOTS")),

    // ------------------------------------------------ GROUPS
    /** Everything made for fighting **/
    WEAPON(n -> SWORD.matchesName(n) || AXE.matchesName(n) || SPEAR.matchesName(n) || MACE.matchesName(n)
            || TRIDENT.matchesName(n) || BOW.matchesName(n) || CROSSBOW.matchesName(n)),

    /** Everything made for digging / farming **/
    TOOL(n -> PICKAXE.matchesName(n) || AXE.matchesName(n) || SHOVEL.matchesName(n) || HOE.matchesName(n)),

    /** All armor pieces **/
    ARMOR(n -> HELMET.matchesName(n) || CHESTPLATE.matchesName(n) || LEGGINGS.matchesName(n) || BOOTS.matchesName(n)),

    /** Every item, which the table is able to hold **/
    ANY(n -> WEAPON.matchesName(n) || TOOL.matchesName(n) || ARMOR.matchesName(n)
            || FISHING_ROD.matchesName(n) || SHEARS.matchesName(n) || SHIELD.matchesName(n) || ELYTRA.matchesName(n));

    // ------------------------------------------------ FIELDS

    private final Predicate<String> matcher;

    ToolType(Predicate<String> matcher) {
        this.matcher = matcher;
    }

    // ------------------------------------------------ MATCHING

    /** @return <code>true</code>, if the material's name belongs to this type **/
    public boolean matchesName(String materialName) {
        return matcher.test(materialName);
    }

    /** @return <code>true</code>, if the item belongs to this type **/
    public boolean matches(ItemStack item) {
        return item != null && !item.isEmpty() && matchesName(item.getType().name());
    }

    /** @return <code>true</code>, if the item belongs to at least one of the types **/
    public static boolean matchesAny(Set<ToolType> types, ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        String name = item.getType().name();
        return types.stream().anyMatch(type -> type.matchesName(name));
    }

    /** @return {@link ToolType} of the given name [case insensitive], if it exists **/
    public static Optional<ToolType> parse(String name) {
        try {
            return Optional.of(valueOf(name.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** @return <code>true</code>, if the table is able to hold this item **/
    public static boolean isUpgradable(ItemStack item) {
        return ANY.matches(item);
    }

}
