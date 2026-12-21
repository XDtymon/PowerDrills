package dev.pewienkot.powerDrills.upgrade;

import dev.pewienkot.powerDrills.util.ItemSpec;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An item the player has to pay with. Can be a plain material or a special item,
 * ex. an enchanted Lapis Lazuli with a custom name and lore.
 * <p>
 * Matching rules:
 * <ul>
 *     <li>plain requirement [only material] - accepts <b>only</b> items without custom name, lore and enchantments,
 *     so players don't spend their special items by accident</li>
 *     <li>name - the item's name has to be the same [colors are ignored]</li>
 *     <li>lore - every configured line has to be present in the item's lore [colors are ignored]</li>
 *     <li>enchantments - the item has to have each enchantment on the given level or higher</li>
 * </ul>
 *
 * @param amount       Amount for the first level of the tier
 * @param perLevel     Additional amount for every next level of the tier
 */
public record ItemRequirement(
        ItemStack item,
        int amount,
        int perLevel
) {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    // ====================================== AMOUNT

    /** @return Amount of items needed, <code>offset</code> levels after the start of the tier **/
    public int amountAt(int offset) {
        return Math.max(1, amount + perLevel * offset);
    }

    // ====================================== DISPLAY

    /** @return Name shown in the menu - the custom name if there is one, otherwise the material's name **/
    public Component displayName() {
        if (item == null) return Component.text("ITEM");
        if (item.displayName() == Component.empty()) return Component.translatable(item.getType());
        return item.displayName();
    }

    // ====================================== MATCHING

    /** @return <code>true</code>, if only the material is required **/
    public boolean isPlain() {
        return !item.hasItemMeta();
    }

    /** @return <code>true</code>, if the given item can be used as a payment **/
    public boolean matches(ItemStack playerItem) {
        if (!item.isSimilar(playerItem)) return false;
        int itemAmount = item.getAmount();
        int playerAmount = playerItem.getAmount();
        return playerAmount >= itemAmount;
    }

    private static String plain(Component component) {
        return PLAIN.serialize(component).strip();
    }

}
