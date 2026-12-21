package dev.pewienkot.powerDrills.drill;

import com.google.common.collect.Multimap;
import dev.pewienkot.powerDrills.PowerDrills;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Creates drills, drill upgrades and reads / writes the data of drills. The data lives in the item's persistent
 * data, so a drill keeps its fuel, upgrades and counter wherever it goes.
 * <p>
 * {@link #isDrill(ItemStack)} - Is the item a drill?
 * <p>
 * {@link #read(ItemStack)} - Reads the data of a drill
 * <p>
 * {@link #save(ItemStack, DrillData)} - Writes the data, refreshes the lore, the mining speed and the fuel bar
 */
public class DrillManager {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final PowerDrills plugin;

    public DrillManager(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ====================================== CHECK / READ

    /** @return <code>true</code>, if the item is a drill **/
    public boolean isDrill(ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(plugin.keyManager().DRILL_ID, PersistentDataType.STRING);
    }

    /** @return Data of the drill, <code>null</code> if the item is not a drill **/
    public @Nullable DrillData read(ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return null;
        return read(item.getItemMeta().getPersistentDataContainer());
    }

    /** @return Data of the drill, <code>null</code> if the container does not belong to a drill **/
    public @Nullable DrillData read(PersistentDataContainer pdc) {
        var keys = plugin.keyManager();

        String id = pdc.get(keys.DRILL_ID, PersistentDataType.STRING);
        if (id == null) return null;

        UUID owner = null;
        String rawOwner = pdc.get(keys.DRILL_OWNER, PersistentDataType.STRING);
        if (rawOwner != null) {
            try {
                owner = UUID.fromString(rawOwner);
            } catch (IllegalArgumentException ignored) {
                // Unknown creator
            }
        }

        DrillData data = new DrillData(
                id,
                pdc.getOrDefault(keys.DRILL_FUEL, PersistentDataType.INTEGER, 0),
                owner,
                pdc.getOrDefault(keys.DRILL_OWNER_NAME, PersistentDataType.STRING, "?"),
                pdc.getOrDefault(keys.DRILL_BLOCKS, PersistentDataType.LONG, 0L)
        );

        // Slots are saved as "area-1;;speed-2" - an empty part is an empty slot
        String rawSlots = pdc.get(keys.DRILL_SLOTS, PersistentDataType.STRING);
        if (rawSlots != null) {
            String[] parts = rawSlots.split(";", -1);
            for (int i = 0; i < parts.length && i < DrillType.MAX_SLOTS; i++) {
                data.setSlot(i, parts[i].isEmpty() ? null : parts[i]);
            }
        }

        return data;
    }

    /** @return The kind of the drill, <code>null</code> if it was removed from the config **/
    public @Nullable DrillType def(DrillData data) {
        return plugin.drillRegistry().drill(data.id());
    }

    /** @return Kind of the fuel the item is, <code>null</code> if it is not a fuel **/
    public @Nullable FuelDef fuelOf(ItemStack item) {
        String id = markerOf(item, plugin.keyManager().FUEL_TYPE);
        return id == null ? null : plugin.drillRegistry().fuel(id);
    }

    /** @return Kind of the drill upgrade the item is, <code>null</code> if it is not one **/
    public @Nullable DrillUpgradeDef upgradeOf(ItemStack item) {
        String id = markerOf(item, plugin.keyManager().DRILL_UPGRADE);
        return id == null ? null : plugin.drillRegistry().upgrade(id);
    }

    /** @return The id an item is marked with, <code>null</code> if it has no such marker **/
    private @Nullable String markerOf(ItemStack item, org.bukkit.NamespacedKey key) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    // ====================================== STATS

    /** @return The installed upgrade of the type, <code>null</code> if the drill has none **/
    public @Nullable DrillUpgradeDef active(DrillData data, DrillUpgradeType type) {
        for (String id : data.installed()) {
            DrillUpgradeDef upgrade = plugin.drillRegistry().upgrade(id);
            if (upgrade != null && upgrade.type() == type) return upgrade;
        }
        return null;
    }

    /** @return Size of the fuel tank, with the tank upgrade **/
    public int tank(DrillType def, DrillData data) {
        DrillUpgradeDef upgrade = active(data, DrillUpgradeType.TANK);
        return def.tank() + (upgrade == null ? 0 : upgrade.tankBonus());
    }

    // ====================================== CREATE

    /**
     * @param def   Kind of the drill
     * @param owner The creator, shown in the lore
     * @return A new, empty drill
     */
    public ItemStack create(DrillType def, OfflinePlayer owner) {
        ItemStack item = def.item().create(1);

        DrillData data = new DrillData(
                def.id(), 0, owner.getUniqueId(),
                owner.getName() == null ? "?" : owner.getName(), 0
        );

        item.editMeta(meta -> {
            meta.displayName(MINI.deserialize(def.name()).decoration(TextDecoration.ITALIC, false));
            apply(item, meta, data);
        });

        return item;
    }

    /**
     * @param def    Kind of the upgrade
     * @param amount Size of the stack
     * @return A new drill upgrade item, with its effect described in the lore
     */
    public ItemStack createUpgrade(DrillUpgradeDef def, int amount) {
        ItemStack item = def.item().create(amount);
        var messages = plugin.messages();

        item.editMeta(meta -> {
            meta.displayName(MINI.deserialize(def.name()).decoration(TextDecoration.ITALIC, false));

            List<Component> lore = new ArrayList<>();
            def.lore().forEach(line -> lore.add(MINI.deserialize(line).decoration(TextDecoration.ITALIC, false)));
            if (!lore.isEmpty()) lore.add(Component.empty());

            // What the upgrade does
            switch (def.type()) {
                case AREA -> lore.add(messages.DRILL_EFFECT_AREA.component(
                        Placeholder.unparsed("size", def.area().text()),
                        Placeholder.component("mode", def.fuelMode() == FuelMode.ONCE
                                ? messages.DRILL_MODE_ONCE.component()
                                : messages.DRILL_MODE_PER_BLOCK.component())));
                case SPEED -> lore.add(messages.DRILL_EFFECT_SPEED.component(
                        Placeholder.unparsed("percent", dev.pewienkot.powerDrills.util.Numbers.format(def.breakSpeed() * 100))));
                case TANK -> lore.add(messages.DRILL_EFFECT_TANK.component(
                        Placeholder.unparsed("bonus", String.valueOf(def.tankBonus()))));
                case STATTRAK -> lore.add(messages.DRILL_EFFECT_STATTRAK.component());
            }

            if (!def.removable()) lore.add(messages.DRILL_UPGRADE_PERMANENT_LORE.component());
            meta.lore(lore);

            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            meta.getPersistentDataContainer().set(plugin.keyManager().DRILL_UPGRADE, PersistentDataType.STRING, def.id());
        });

        return item;
    }

    // ====================================== SAVE

    /** Writes the data into the item, then rebuilds its lore, mining speed and fuel bar **/
    public void save(ItemStack item, DrillData data) {
        item.editMeta(meta -> apply(item, meta, data));
    }

    /** Same as {@link #save}, for a meta which is being edited. The fuel is never above the tank. **/
    public void apply(ItemStack item, ItemMeta meta, DrillData data) {
        DrillType def = def(data);
        var keys = plugin.keyManager();

        if (def != null) data.setFuel(Math.min(data.fuel(), tank(def, data)));

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keys.DRILL_ID, PersistentDataType.STRING, data.id());
        pdc.set(keys.DRILL_FUEL, PersistentDataType.INTEGER, data.fuel());
        pdc.set(keys.DRILL_OWNER_NAME, PersistentDataType.STRING, data.ownerName());
        if (data.owner() != null) pdc.set(keys.DRILL_OWNER, PersistentDataType.STRING, data.owner().toString());
        pdc.set(keys.DRILL_SLOTS, PersistentDataType.STRING, encodeSlots(data));
        pdc.set(keys.DRILL_BLOCKS, PersistentDataType.LONG, data.blocks());

        // The lore lists the enchantments itself, and the attributes [attack speed...] are only noise
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);

        if (def == null) return;

        DrillUpgradeDef speed = active(data, DrillUpgradeType.SPEED);
        applySpeed(item.getType(), meta, speed == null ? 0 : speed.breakSpeed());

        if (def.fuelBar()) applyFuelBar(item.getType(), meta, plugin.drills().tank(def, data), data.fuel());

        plugin.drillLore().apply(item, meta, data, def);
    }

    // ====================================== FUEL BAR

    /**
     * Makes the durability bar of the item show the fuel: full bar = full tank.
     * The drill itself never takes damage, see <code>DrillListener</code>.
     */
    private void applyFuelBar(Material material, ItemMeta meta, int tank, int fuel) {
        // Only items which can't stack may have durability
        if (material.getMaxStackSize() != 1 || !(meta instanceof Damageable damageable)) return;

        damageable.setMaxDamage(tank);
        damageable.setDamage(Math.max(0, tank - fuel));
    }

    // ====================================== MINING SPEED

    /**
     * Sets the mining speed bonus as an attribute of the item.
     * @param bonus <code>0.5</code> = 50% faster, <code>0</code> removes the bonus
     */
    private void applySpeed(Material material, ItemMeta meta, double bonus) {
        var key = plugin.keyManager().DRILL_SPEED;

        // Setting any attribute replaces the defaults of the item [ex. attack damage], so copy them first
        if (bonus > 0 && !meta.hasAttributeModifiers()) {
            Multimap<Attribute, AttributeModifier> defaults = material.getDefaultAttributeModifiers(EquipmentSlot.HAND);
            defaults.forEach(meta::addAttributeModifier);
        }

        Collection<AttributeModifier> existing = meta.getAttributeModifiers(Attribute.BLOCK_BREAK_SPEED);
        if (existing != null) {
            for (AttributeModifier modifier : new ArrayList<>(existing)) {
                if (key.equals(modifier.getKey())) meta.removeAttributeModifier(Attribute.BLOCK_BREAK_SPEED, modifier);
            }
        }

        if (bonus > 0) {
            meta.addAttributeModifier(Attribute.BLOCK_BREAK_SPEED, new AttributeModifier(
                    key, bonus, AttributeModifier.Operation.ADD_SCALAR, EquipmentSlotGroup.MAINHAND
            ));
        }
    }

    // ====================================== ENCODING

    private String encodeSlots(DrillData data) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < DrillType.MAX_SLOTS; i++) {
            if (i > 0) builder.append(';');
            if (data.slot(i) != null) builder.append(data.slot(i));
        }
        return builder.toString();
    }

}
