package dev.pewienkot.powerDrills.upgrade;

import dev.pewienkot.powerDrills.PowerDrills;
import org.bukkit.GameMode;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * The brain of the table - checks whether an {@link Upgrade} can be bought and performs the purchase.
 * <p>
 * {@link #evaluate(Player, ItemStack, Upgrade)} - Read only check, used to paint the menu
 * <p>
 * {@link #apply(Player, ItemStack, Upgrade)} - Charges the player and returns the upgraded item
 */
public class UpgradeService {

    // ====================================== RESULT

    /** Outcome of an upgrade attempt, in the order in which the checks are made **/
    public enum Result {
        /** Player can buy the upgrade [or has just bought it] **/
        SUCCESS,
        NO_PERMISSION,
        MAX_LEVEL,
        CONFLICT,
        /** The upgrade costs money, but Vault / the economy is not available **/
        ECONOMY_UNAVAILABLE,
        NOT_ENOUGH_ITEMS,
        NOT_ENOUGH_XP,
        NOT_ENOUGH_MONEY
    }

    /** Upgraded item together with the result **/
    public record Outcome(Result result, ItemStack item) {}

    // ====================================== FIELDS

    private final PowerDrills plugin;

    public UpgradeService(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ====================================== CHECK

    /** @return Current level of the upgrade's enchantment on the item **/
    public int currentLevel(ItemStack tool, Upgrade upgrade) {
        return tool.getEnchantmentLevel(upgrade.enchantment());
    }

    /**
     * Checks, if the player can buy the upgrade for the item. Nothing is changed.
     * @return {@link Result#SUCCESS}, if the upgrade is available, otherwise the first failed check
     */
    public Result evaluate(Player player, ItemStack tool, Upgrade upgrade) {

        if (upgrade.permission() != null && !player.hasPermission(upgrade.permission())) {
            return Result.NO_PERMISSION;
        }

        int current = currentLevel(tool, upgrade);
        if (current >= upgrade.maxLevel()) return Result.MAX_LEVEL;

        if (!upgrade.ignoreConflicts() && conflicts(tool, upgrade.enchantment())) return Result.CONFLICT;

        if (isFree(player)) return Result.SUCCESS;

        return checkPayment(player, upgrade.costAt(current));
    }

    /**
     * Checks, if the player can pay the price. Creative players are not checked here, see {@link #isFree(Player)}
     * @return {@link Result#SUCCESS}, or the first thing the player is missing
     */
    public Result checkPayment(Player player, CostTier.ResolvedCost cost) {
        if (cost.money() > 0 && !plugin.vault().available()) return Result.ECONOMY_UNAVAILABLE;

        for (CostTier.ItemPrice price : cost.items()) {
            if (countItems(player, price.requirement()) < price.amount()) return Result.NOT_ENOUGH_ITEMS;
        }

        if (player.getLevel() < cost.xp()) return Result.NOT_ENOUGH_XP;
        if (cost.money() > 0 && !plugin.vault().has(player, cost.money())) return Result.NOT_ENOUGH_MONEY;

        return Result.SUCCESS;
    }

    /**
     * Takes the price from the player. It has to be checked with {@link #checkPayment} before.
     * @return <code>false</code>, if the money could not be taken [nothing else was taken then]
     */
    public boolean charge(Player player, CostTier.ResolvedCost cost) {
        // Money first - it is the only payment which may still fail after the checks
        if (cost.money() > 0 && !plugin.vault().withdraw(player, cost.money())) return false;

        cost.items().forEach(price -> takeItems(player, price.requirement(), price.amount()));
        if (cost.xp() > 0) player.giveExpLevels(-cost.xp());
        return true;
    }

    /** @return <code>true</code>, if the enchantment excludes any enchantment already on the item **/
    private boolean conflicts(ItemStack tool, Enchantment enchantment) {
        for (Enchantment present : tool.getEnchantments().keySet()) {
            if (!present.equals(enchantment) && enchantment.conflictsWith(present)) return true;
        }
        return false;
    }

    /** @return <code>true</code>, if the player doesn't have to pay **/
    public boolean isFree(Player player) {
        return plugin.configuration().freeInCreative() && player.getGameMode() == GameMode.CREATIVE;
    }

    // ====================================== ITEMS

    /** @return How many items matching the requirement the player carries **/
    public int countItems(Player player, ItemRequirement requirement) {
        int total = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack != null && requirement.matches(stack)) total += stack.getAmount();
        }
        return total;
    }

    /** Takes the items from the player's inventory, the amount has to be checked before **/
    private void takeItems(Player player, ItemRequirement requirement, int amount) {
        int left = amount;

        for (int slot = 0; slot < 36 && left > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack == null || !requirement.matches(stack)) continue;

            int taken = Math.min(left, stack.getAmount());
            left -= taken;

            if (taken == stack.getAmount()) {
                player.getInventory().setItem(slot, null);
            } else {
                stack.setAmount(stack.getAmount() - taken);
                player.getInventory().setItem(slot, stack);
            }
        }
    }

    // ====================================== VALUE

    /** @return Value of the item - the sum of the value of all its upgrades **/
    public double valueOf(ItemStack item) {
        double sum = 0;
        for (Upgrade upgrade : plugin.upgradeRegistry().forItem(item)) {
            sum += upgrade.value().total(currentLevel(item, upgrade));
        }
        return sum;
    }

    // ====================================== APPLY

    /**
     * Buys the upgrade. The given item is <b>not</b> modified.
     * @return The upgraded copy of the item with {@link Result#SUCCESS}, otherwise the untouched item with the reason
     */
    public Outcome apply(Player player, ItemStack tool, Upgrade upgrade) {

        // Re-check everything - the state could have changed since the menu was painted
        Result check = evaluate(player, tool, upgrade);
        if (check != Result.SUCCESS) return new Outcome(check, tool);

        int current = currentLevel(tool, upgrade);

        // --------- PAYMENT
        if (!isFree(player) && !charge(player, upgrade.costAt(current))) {
            return new Outcome(Result.NOT_ENOUGH_MONEY, tool);
        }

        // --------- UPGRADE
        ItemStack upgraded = tool.clone();
        upgraded.addUnsafeEnchantment(upgrade.enchantment(), current + 1);

        double value = valueOf(upgraded);
        upgraded.editMeta(meta -> {
            var pdc = meta.getPersistentDataContainer();

            int count = pdc.getOrDefault(plugin.keyManager().UPGRADE_COUNT, PersistentDataType.INTEGER, 0) + 1;
            pdc.set(plugin.keyManager().UPGRADE_COUNT, PersistentDataType.INTEGER, count);
            pdc.set(plugin.keyManager().UPGRADE_VALUE, PersistentDataType.DOUBLE, value);

            // A drill's lore is written by the drill, it contains the enchantments too
            var drill = plugin.drills().read(pdc);
            if (drill != null) plugin.drills().apply(upgraded, meta, drill);
            else plugin.itemLore().apply(upgraded, meta, count, value);
        });

        return new Outcome(Result.SUCCESS, upgraded);
    }

}
