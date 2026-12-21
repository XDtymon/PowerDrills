package dev.pewienkot.powerDrills.drill;

import dev.pewienkot.powerDrills.util.ItemSpec;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * A kind of drill fuel, configured in the <code>fuels:</code> section of <code>config.yml</code>.
 * It is a custom item, recognized by a marker in its data, so it can't be faked with an anvil.
 *
 * @param id    Key of the section
 * @param item  Look of the item [a material, a head...]
 * @param name  MiniMessage name
 * @param lore  MiniMessage lore, <code>&lt;fuel&gt;</code> is replaced with the amount of fuel in one item
 * @param units Fuel in one item
 * @param glow  Does the item have the enchantment glint?
 */
public record FuelDef(String id, ItemSpec item, String name, List<String> lore, int units, boolean glow) {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    /**
     * @param key    Key used to mark the item
     * @param amount Size of the stack
     * @return A new fuel item
     */
    public ItemStack create(NamespacedKey key, int amount) {
        ItemStack stack = item.create(amount);

        stack.editMeta(meta -> {
            meta.displayName(MINI.deserialize(name).decoration(TextDecoration.ITALIC, false));

            List<Component> lines = lore.stream()
                    .map(line -> MINI.deserialize(line, Placeholder.unparsed("fuel", String.valueOf(units)))
                            .decoration(TextDecoration.ITALIC, false))
                    .toList();
            meta.lore(lines);

            if (glow) meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        });

        return stack;
    }
}
