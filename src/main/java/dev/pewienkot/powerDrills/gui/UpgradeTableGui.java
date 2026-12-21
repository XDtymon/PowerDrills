package dev.pewienkot.powerDrills.gui;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.drill.DrillData;
import dev.pewienkot.powerDrills.drill.DrillType;
import dev.pewienkot.powerDrills.drill.DrillUpgradeDef;
import dev.pewienkot.powerDrills.drill.DrillUpgradeType;
import dev.pewienkot.powerDrills.drill.FuelDef;
import dev.pewienkot.powerDrills.messages.Message;
import dev.pewienkot.powerDrills.messages.Messages;
import dev.pewienkot.powerDrills.upgrade.CostTier;
import dev.pewienkot.powerDrills.upgrade.ToolType;
import dev.pewienkot.powerDrills.upgrade.Upgrade;
import dev.pewienkot.powerDrills.upgrade.UpgradeService;
import dev.pewienkot.powerDrills.util.Numbers;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.Click;
import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.gui.Markers;
import xyz.xenondevs.invui.gui.PagedGui;
import xyz.xenondevs.invui.gui.SlotElement;
import xyz.xenondevs.invui.inventory.VirtualInventory;
import xyz.xenondevs.invui.inventory.event.ItemPreUpdateEvent;
import xyz.xenondevs.invui.inventory.event.PlayerUpdateReason;
import xyz.xenondevs.invui.inventory.event.UpdateReason;
import xyz.xenondevs.invui.item.AbstractItem;
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemBuilder;
import xyz.xenondevs.invui.item.ItemProvider;
import xyz.xenondevs.invui.window.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The Upgrade Table menu, made with InvUI. One instance = one open table of one {@link Player}.
 * <p>
 * Layout [9 x 6]:
 * <pre>
 * # # # # # # # # #
 * # D # # T # # F #     D - data of the item, T - slot for the tool / weapon / drill, F - refuel slot
 * # # x x x x x # O     x - upgrade buttons [paged]
 * # # x x x x x # O     O - upgrade slots of a drill
 * # # x x x x x # O
 * # &lt; # # # # # &gt; #     &lt; &gt; - page buttons
 * </pre>
 * The refuel slot F and the upgrade slots O are locked until a <b>drill</b> is put into T. Then F accepts fuel,
 * and as many O slots as the drill has accept drill upgrade items.
 * <p>
 * {@link #open()} - Opens the table for the player
 * <p>
 * The item put into T [and fuel left in F] is given back when the table is closed. Upgrades in O stay in the drill.
 */
public class UpgradeTableGui {

    // ====================================== CONSTANTS

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    /** Index of the refuel slot in the menu [row 1, column 7] **/
    private static final int FUEL_SLOT = 16;

    /** Indexes of the upgrade slots in the menu [column 8, rows 2-4] **/
    private static final int[] UPGRADE_SLOTS = {26, 35, 44};

    // ====================================== FIELDS

    private final PowerDrills plugin;
    private final Player player;

    /** Single slot inventory, which holds the item being upgraded [max 1 item] **/
    private final VirtualInventory toolInventory = new VirtualInventory(new int[]{1});

    /** Slot for the drill fuel **/
    private final VirtualInventory fuelInventory = new VirtualInventory(new int[]{64});

    /** Upgrade slots of the drill, one item each **/
    private final VirtualInventory upgradeInventory = new VirtualInventory(new int[]{1, 1, 1});

    private final DataItem dataItem = new DataItem();
    private final PageButton previousButton = new PageButton(false);
    private final PageButton nextButton = new PageButton(true);

    /** Fills F and O when there is no drill [or the slot is not available] **/
    private Item lockedItem;

    /** Number of upgrade slots the menu is laid out for, <code>-1</code> = no drill **/
    private int layout = -2;

    /** The table window is being replaced by the confirmation menu - nothing may be given back now **/
    private boolean switching;

    /** The confirmation menu of a permanent upgrade is waiting for an answer **/
    private boolean confirmPending;
    private boolean confirmDecided;

    /** Set when the plugin closes the table [reload, shutdown] **/
    private boolean closed;

    private Window confirmWindow;

    private PagedGui<Item> gui;
    private Window window;

    // ====================================== INITIALIZATION

    public UpgradeTableGui(PowerDrills plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    // ====================================== OPEN / CLOSE

    /** Builds the menu and opens it **/
    public void open() {

        lockedItem = Item.simple(new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
                .setName(messages().SLOT_LOCKED_NAME.component())
                .addLoreLines(messages().SLOT_LOCKED_LORE.stream().map(Message::component).toList()));

        gui = PagedGui.itemsBuilder()
                .setStructure(
                        "####T####",
                        "#D#####F#",
                        "###xxx##O",
                        "##xxxxx#O",
                        "##xxxxx#O",
                        "###<#>###"
                )
                .addIngredient('#', new ItemBuilder(plugin.configuration().background().create(1)).setName(Component.space()))
                .addIngredient('D', dataItem)
                .addIngredient('T', toolInventory)
                .addIngredient('x', Markers.CONTENT_LIST_SLOT_HORIZONTAL)
                // F and O are locked until a drill is inserted, see updateLayout()
                .addIngredient('F', lockedItem)
                .addIngredient('O', lockedItem)
                .addIngredient('<', previousButton)
                .addIngredient('>', nextButton)
                .build();

        // --------- TOOL SLOT: only upgradable items and drills can enter
        toolInventory.addPreUpdateHandler(event -> {
            ItemStack incoming = event.getNewItem();
            if (incoming != null && !incoming.isEmpty()
                    && !ToolType.isUpgradable(incoming) && !plugin.drills().isDrill(incoming)) {
                event.setCancelled(true);

                // Shift-click tries every slot of the menu, a refusal there is no news for the player
                if (!isShiftClick(event)) messages().TABLE_INVALID_ITEM.message().send(player);
            }
        });

        toolInventory.addPostUpdateHandler(event -> {
            // A tool gets the "Breakable Toughness" line as soon as it is in the table
            ItemStack fixed = plugin.toughness().withLoreLine(toolInventory.getItem(0));
            if (fixed != null) toolInventory.setItem(UpdateReason.SUPPRESSED, 0, fixed);

            refresh();
        });

        // --------- FUEL SLOT: only fuel accepted by the drill in the table can enter
        fuelInventory.addPreUpdateHandler(event -> {
            ItemStack incoming = event.getNewItem();
            if (incoming == null || incoming.isEmpty()) return;

            if (!acceptsFuel(incoming)) {
                event.setCancelled(true);
                if (!isShiftClick(event)) messages().DRILL_FUEL_REJECTED.message().send(player);
            }
        });

        // Fuel put into the slot goes straight into the tank
        fuelInventory.addPostUpdateHandler(event -> refuel());

        // --------- UPGRADE SLOTS
        upgradeInventory.addPreUpdateHandler(event -> {
            if (!allowUpgradeChange(event)) event.setCancelled(true);
        });

        upgradeInventory.addPostUpdateHandler(event -> saveUpgrades());

        plugin.openTables().add(this);
        refresh();
        openWindow();
    }

    /** Opens the table window, also used to come back from the confirmation menu **/
    private void openWindow() {
        window = Window.builder()
                .setViewer(player)
                .setTitle(messages().TABLE_TITLE.component())
                .setUpperGui(gui)
                .addCloseHandler(reason -> {
                    // The confirmation menu is replacing this window - the items stay in their slots
                    if (switching) return;

                    returnItems();
                    plugin.openTables().remove(this);
                })
                .build();

        window.open();
    }

    /** Closes the table, the items go back to the player **/
    public void close() {
        closed = true;

        if (confirmWindow != null && confirmWindow.isOpen()) confirmWindow.close();

        if (window != null && window.isOpen()) {
            window.close();
            return;
        }

        // No table window is open [it was replaced by the confirmation menu] - give the items back by hand
        returnItems();
        plugin.openTables().remove(this);
    }

    /** @return <code>true</code>, if the player moved the item with shift-click **/
    private boolean isShiftClick(ItemPreUpdateEvent event) {
        return event.getUpdateReason() instanceof PlayerUpdateReason.Click click
                && click.click().clickType().isShiftClick();
    }

    /** Gives the items from the tool and fuel slots back to the player, or drops them if the inventory is full **/
    private void returnItems() {
        ItemStack tool = toolInventory.getItem(0);
        ItemStack fuel = fuelInventory.getItem(0);

        // Suppressed - nothing has to react to emptying the slots
        toolInventory.setItem(UpdateReason.SUPPRESSED, 0, null);
        fuelInventory.setItem(UpdateReason.SUPPRESSED, 0, null);

        // Upgrades are saved in the drill, the slots are only their picture
        for (int i = 0; i < UPGRADE_SLOTS.length; i++) upgradeInventory.setItem(UpdateReason.SUPPRESSED, i, null);

        give(tool);
        give(fuel);
    }

    private void give(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;

        player.getInventory().addItem(stack).values()
                .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
    }

    // ====================================== REFRESH

    /** Repaints everything for the item in the tool slot **/
    private void refresh() {
        ItemStack tool = toolInventory.getItem(0);
        DrillData data = plugin.drills().read(tool);
        DrillType def = data == null ? null : plugin.drills().def(data);

        updateLayout(def);
        syncUpgradeSlots(data, def);

        // Fuel left in the slot of a drill, which is gone, would be invisible - give it back right away
        if (def == null) {
            ItemStack fuel = fuelInventory.getItem(0);
            fuelInventory.setItem(UpdateReason.SUPPRESSED, 0, null);
            give(fuel);
        }

        List<Item> buttons = new ArrayList<>();
        if (tool != null && !tool.isEmpty()) {
            plugin.upgradeRegistry().forItem(tool).forEach(upgrade -> buttons.add(new UpgradeButton(upgrade)));
        }

        int page = gui.getPage();
        gui.setContent(buttons);
        gui.setPage(Math.clamp(gui.getPageCount() - 1, 0, page));

        dataItem.notifyWindows();
        previousButton.notifyWindows();
        nextButton.notifyWindows();
    }

    /**
     * Opens the refuel slot and as many upgrade slots as the drill has, all the others stay locked.
     * Does nothing if the layout is already right.
     */
    private void updateLayout(DrillType def) {
        int wanted = def == null ? -1 : def.slots();
        if (wanted == layout) return;
        layout = wanted;

        gui.setSlotElement(FUEL_SLOT, def == null
                ? new SlotElement.Item(lockedItem)
                : new SlotElement.InventoryLink(fuelInventory, 0, fuelPlaceholder()));

        for (int i = 0; i < UPGRADE_SLOTS.length; i++) {
            boolean open = def != null && i < def.slots();

            gui.setSlotElement(UPGRADE_SLOTS[i], open
                    ? new SlotElement.InventoryLink(upgradeInventory, i, upgradePlaceholder())
                    : new SlotElement.Item(lockedItem));
        }
    }

    /** Makes the upgrade slots show what the drill really has installed **/
    private void syncUpgradeSlots(DrillData data, DrillType def) {
        for (int i = 0; i < UPGRADE_SLOTS.length; i++) {
            String wanted = data == null || def == null || i >= def.slots() ? null : data.slot(i);

            DrillUpgradeDef shown = upgradeInventory.getItem(i) == null ? null
                    : plugin.drills().upgradeOf(upgradeInventory.getItem(i));
            String have = shown == null ? null : shown.id();

            if (Objects.equals(wanted, have)) continue;

            DrillUpgradeDef upgrade = wanted == null ? null : plugin.drillRegistry().upgrade(wanted);
            upgradeInventory.setItem(UpdateReason.SUPPRESSED, i,
                    upgrade == null ? null : plugin.drills().createUpgrade(upgrade, 1));
        }
    }

    private ItemProvider fuelPlaceholder() {
        return new ItemBuilder(Material.BLAZE_POWDER)
                .setName(messages().DRILL_REFUEL_NAME.component())
                .addLoreLines(messages().DRILL_REFUEL_LORE.stream().map(Message::component).toList());
    }

    private ItemProvider upgradePlaceholder() {
        return new ItemBuilder(Material.LIGHT_BLUE_STAINED_GLASS_PANE)
                .setName(messages().DRILL_UPGRADE_SLOT_NAME.component())
                .addLoreLines(messages().DRILL_UPGRADE_SLOT_LORE.stream().map(Message::component).toList());
    }

    // ====================================== FUEL

    /** @return <code>true</code>, if a drill is in the tool slot and it accepts the item as fuel **/
    private boolean acceptsFuel(ItemStack item) {
        FuelDef fuel = plugin.drills().fuelOf(item);
        DrillData data = plugin.drills().read(toolInventory.getItem(0));
        if (fuel == null || data == null) return false;

        DrillType def = plugin.drills().def(data);
        return def != null && def.accepts(fuel);
    }

    /** Moves the fuel from the refuel slot into the tank. What does not fit stays in the slot **/
    private void refuel() {
        ItemStack tool = toolInventory.getItem(0);
        ItemStack stack = fuelInventory.getItem(0);
        if (stack == null || stack.isEmpty() || !acceptsFuel(stack)) return;

        FuelDef fuel = plugin.drills().fuelOf(stack);
        DrillData data = plugin.drills().read(tool);
        DrillType def = plugin.drills().def(data);

        int tank = plugin.drills().tank(def, data);
        int space = tank - data.fuel();
        if (space <= 0) {
            messages().DRILL_TANK_FULL.message().send(player);
            return;
        }

        // The last item may be only partly used, the rest of its fuel is lost
        int used = Math.min(stack.getAmount(), (int) Math.ceil(space / (double) fuel.units()));
        int added = Math.min(space, used * fuel.units());
        data.setFuel(data.fuel() + added);

        ItemStack left = stack.clone();
        left.setAmount(stack.getAmount() - used);
        fuelInventory.setItem(UpdateReason.SUPPRESSED, 0, left.getAmount() <= 0 ? null : left);

        // Post update handler of the tool slot repaints the menu
        if (tool == null) return;
        ItemStack updated = tool.clone();
        plugin.drills().save(updated, data);
        toolInventory.setItem(null, 0, updated);

        messages().DRILL_FUEL_ADDED.message(
                Placeholder.unparsed("amount", String.valueOf(added)),
                Placeholder.unparsed("fuel", String.valueOf(data.fuel())),
                Placeholder.unparsed("tank", String.valueOf(tank))
        ).send(player);
        player.playSound(player.getLocation(), Sound.ITEM_BUCKET_FILL_LAVA, 1f, 1f);
    }

    // ====================================== DRILL UPGRADES

    /**
     * Decides, if a change of an upgrade slot is allowed. The player is told why, when it is not.
     * A permanent upgrade is not put in right away - the player has to confirm it in a menu first.
     * <p>
     * Shift-click tries every slot of the menu one after another, so it stays quiet about items which are not
     * upgrades at all [ex. the fuel on its way to the refuel slot].
     */
    private boolean allowUpgradeChange(ItemPreUpdateEvent event) {
        boolean shift = isShiftClick(event);
        int slot = event.getSlot();
        ItemStack previous = event.getPreviousItem();
        ItemStack incoming = event.getNewItem();

        // A permanent upgrade never leaves the drill
        DrillUpgradeDef old = previous == null ? null : plugin.drills().upgradeOf(previous);
        if (old != null && !old.removable()) {
            if (!shift) messages().DRILL_UPGRADE_NOT_REMOVABLE.message().send(player);
            return false;
        }

        // Taking an upgrade out is fine
        if (incoming == null || incoming.isEmpty()) return true;

        DrillUpgradeDef upgrade = plugin.drills().upgradeOf(incoming);
        if (upgrade == null) {
            if (!shift) messages().DRILL_UPGRADE_REJECTED.message().send(player);
            return false;
        }

        // With shift-click the first slot speaks for all of them
        if (!checkPlacement(slot, upgrade, !shift || slot == 0)) return false;

        if (!upgrade.removable()) {
            askConfirmation(slot, upgrade);
            return false;
        }

        return true;
    }

    /**
     * @param tell Should the player be told why the upgrade does not fit?
     * @return <code>true</code>, if the upgrade can go into the slot of the drill in the table
     */
    private boolean checkPlacement(int slot, DrillUpgradeDef upgrade, boolean tell) {
        DrillData data = plugin.drills().read(toolInventory.getItem(0));
        DrillType def = data == null ? null : plugin.drills().def(data);

        if (def == null || !def.accepts(upgrade)) {
            if (tell) messages().DRILL_UPGRADE_REJECTED.message().send(player);
            return false;
        }

        if (slot >= def.slots()) {
            if (tell) {
                messages().DRILL_UPGRADE_SLOT_LOCKED.message(
                        Placeholder.unparsed("slots", String.valueOf(def.slots()))).send(player);
            }
            return false;
        }

        // A drill can use only one upgrade of every type
        for (int i = 0; i < UPGRADE_SLOTS.length; i++) {
            if (i == slot || upgradeInventory.getItem(i) == null) continue;

            DrillUpgradeDef other = plugin.drills().upgradeOf(upgradeInventory.getItem(i));
            if (other != null && other.type() == upgrade.type()) {
                if (tell) messages().DRILL_UPGRADE_DUPLICATE.message().send(player);
                return false;
            }
        }

        return true;
    }

    // ====================================== CONFIRMATION OF PERMANENT UPGRADES

    /**
     * Asks the player to confirm installing a permanent upgrade.
     * Does nothing if a question is already open - shift-click asks once for every slot it tries.
     */
    private void askConfirmation(int slot, DrillUpgradeDef upgrade) {
        if (confirmPending) return;
        confirmPending = true;

        // Opening a window in the middle of a click is unsafe, so wait one tick
        plugin.getServer().getScheduler().runTask(plugin, () -> openConfirmation(slot, upgrade));
    }

    /**
     * Opens the menu: the warning on the top, the upgrade in the middle, a red button to cancel and
     * a green one to confirm. The item which was on the cursor goes back to the inventory when the table closes.
     */
    private void openConfirmation(int slot, DrillUpgradeDef upgrade) {
        if (closed || !player.isOnline()) {
            confirmPending = false;
            return;
        }

        ItemProvider background = new ItemBuilder(plugin.configuration().background().create(1)).setName(Component.space());
        ItemProvider info = new ItemBuilder(Material.TNT)
                .setName(messages().CONFIRM_INFO_NAME.component())
                .addLoreLines(messages().CONFIRM_INFO_LORE.stream()
                        .map(m -> m.component(Placeholder.parsed("name", upgrade.name()))).toList());

        Gui confirm = Gui.builder()
                .setStructure(
                        "####i####",
                        "####u####",
                        "###r#g###"
                )
                .addIngredient('#', background)
                .addIngredient('i', Item.simple(info))
                .addIngredient('u', Item.simple(new ItemBuilder(plugin.drills().createUpgrade(upgrade, 1))))
                .addIngredient('r', new ConfirmButton(false, slot, upgrade))
                .addIngredient('g', new ConfirmButton(true, slot, upgrade))
                .build();

        confirmDecided = false;

        confirmWindow = Window.builder()
                .setViewer(player)
                .setTitle(messages().CONFIRM_TITLE.component())
                .setUpperGui(confirm)
                .addCloseHandler(reason -> {
                    if (confirmDecided) return;

                    // The player left - there is no time to wait, the items have to go back now
                    if (reason == InventoryCloseEvent.Reason.DISCONNECT) {
                        confirmDecided = true;
                        returnItems();
                        plugin.openTables().remove(this);
                        return;
                    }

                    // Closed with Escape = cancelled
                    finishConfirmation(slot, upgrade, false);
                })
                .build();

        // The table window is closed by this - its close handler must not give the items back
        switching = true;
        try {
            confirmWindow.open();
        } finally {
            switching = false;
        }
    }

    /** Applies the answer and brings the table back **/
    private void finishConfirmation(int slot, DrillUpgradeDef upgrade, boolean accepted) {
        if (confirmDecided) return;
        confirmDecided = true;
        confirmPending = false;

        // Closing or opening windows inside of a click / close handler is unsafe, so wait one tick
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (closed || !player.isOnline()) {
                if (!closed) {
                    returnItems();
                    plugin.openTables().remove(this);
                }
                return;
            }

            if (accepted) installConfirmed(slot, upgrade);
            openWindow();
        });
    }

    /** Puts the confirmed upgrade into its slot, the item is taken from the player **/
    private void installConfirmed(int slot, DrillUpgradeDef upgrade) {

        // The checks are made again - a moment ago the drill was in the table, but the player could do anything
        if (!checkPlacement(slot, upgrade, true)) return;

        ItemStack item = takeUpgradeItem(upgrade);
        if (item == null) {
            messages().CONFIRM_ITEM_MISSING.message().send(player);
            return;
        }

        // A removable upgrade, which was in the slot, goes back to the player
        ItemStack old = upgradeInventory.getItem(slot);
        upgradeInventory.setItem(UpdateReason.SUPPRESSED, slot, item);
        give(old);

        saveUpgrades();
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1.2f);
    }

    /** @return One item of the upgrade taken from the cursor or the inventory, <code>null</code> if there is none **/
    private ItemStack takeUpgradeItem(DrillUpgradeDef upgrade) {
        ItemStack cursor = player.getItemOnCursor();
        if (isUpgrade(cursor, upgrade)) {
            ItemStack one = cursor.asOne();
            cursor.setAmount(cursor.getAmount() - 1);
            player.setItemOnCursor(cursor.getAmount() <= 0 ? null : cursor);
            return one;
        }

        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!isUpgrade(stack, upgrade)) continue;

            ItemStack one = stack.asOne();
            stack.setAmount(stack.getAmount() - 1);
            player.getInventory().setItem(slot, stack.getAmount() <= 0 ? null : stack);
            return one;
        }

        return null;
    }

    private boolean isUpgrade(ItemStack stack, DrillUpgradeDef upgrade) {
        if (stack == null || stack.isEmpty()) return false;

        DrillUpgradeDef found = plugin.drills().upgradeOf(stack);
        return found != null && found.id().equals(upgrade.id());
    }

    /** Red [cancel] and green [confirm] button of the confirmation menu **/
    private final class ConfirmButton extends AbstractItem {

        private final boolean accept;
        private final int slot;
        private final DrillUpgradeDef upgrade;

        private ConfirmButton(boolean accept, int slot, DrillUpgradeDef upgrade) {
            this.accept = accept;
            this.slot = slot;
            this.upgrade = upgrade;
        }

        @Override
        public @NonNull ItemProvider getItemProvider(@NonNull Player viewer) {
            return accept
                    ? new ItemBuilder(Material.LIME_CONCRETE)
                    .setName(messages().CONFIRM_YES_NAME.component())
                    .addLoreLines(messages().CONFIRM_YES_LORE.stream().map(m -> m.component()).toList())
                    : new ItemBuilder(Material.RED_CONCRETE)
                    .setName(messages().CONFIRM_NO_NAME.component())
                    .addLoreLines(messages().CONFIRM_NO_LORE.stream().map(m -> m.component()).toList());
        }

        @Override
        public void handleClick(@NonNull ClickType clickType, @NonNull Player clicker, @NonNull Click click) {
            finishConfirmation(slot, upgrade, accept);
        }
    }

    /** Writes what is in the upgrade slots into the drill **/
    private void saveUpgrades() {
        ItemStack tool = toolInventory.getItem(0);
        DrillData data = plugin.drills().read(tool);
        if (data == null) return;

        for (int i = 0; i < UPGRADE_SLOTS.length; i++) {
            ItemStack stack = upgradeInventory.getItem(i);
            DrillUpgradeDef upgrade = stack == null ? null : plugin.drills().upgradeOf(stack);
            data.setSlot(i, upgrade == null ? null : upgrade.id());
        }

        // Post update handler of the tool slot repaints the menu
        ItemStack updated = tool.clone();
        plugin.drills().save(updated, data);
        toolInventory.setItem(null, 0, updated);
    }

    // ====================================== UTILITY

    private Messages messages() {
        return plugin.messages();
    }

    private UpgradeService service() {
        return plugin.upgradeService();
    }

    /** @return Parsed MiniMessage text without the default italic style **/
    private Component parse(String miniMessage) {
        return MINI.deserialize(miniMessage).decoration(TextDecoration.ITALIC, false);
    }

    /** @return A bar of 20 characters, as full as the tank **/
    private Component fuelBar(int fuel, int tank) {
        int total = 20;
        int filled = tank <= 0 ? 0 : (int) Math.round(total * (double) fuel / tank);
        filled = Math.clamp(filled, 0, total);

        return Component.text("|".repeat(filled), NamedTextColor.GREEN)
                .append(Component.text("|".repeat(total - filled), NamedTextColor.DARK_GRAY))
                .decoration(TextDecoration.ITALIC, false);
    }

    /** Lines with the price, red when the player can't afford a part of it **/
    private List<Component> costLines(Player viewer, CostTier.ResolvedCost cost) {
        List<Component> lines = new ArrayList<>();

        for (CostTier.ItemPrice price : cost.items()) {
            boolean enough = service().countItems(viewer, price.requirement()) >= price.amount();
            var message = enough ? messages().UPGRADE_COST_ITEM : messages().UPGRADE_COST_ITEM_MISSING;
            lines.add(message.component(
                    Placeholder.unparsed("amount", String.valueOf(price.amount())),
                    Placeholder.component("item", price.requirement().displayName())
            ));
        }

        if (cost.xp() > 0) {
            var message = viewer.getLevel() >= cost.xp()
                    ? messages().UPGRADE_COST_XP
                    : messages().UPGRADE_COST_XP_MISSING;
            lines.add(message.component(Placeholder.unparsed("amount", String.valueOf(cost.xp()))));
        }

        if (cost.money() > 0) {
            var message = plugin.vault().has(viewer, cost.money())
                    ? messages().UPGRADE_COST_MONEY
                    : messages().UPGRADE_COST_MONEY_MISSING;
            lines.add(message.component(Placeholder.unparsed("amount", plugin.vault().format(cost.money()))));
        }

        return lines;
    }

    // ====================================== BUTTONS

    /**
     * The D item - data about the item in the tool slot: its value, the number of upgrades and, for a drill,
     * the fuel, free slots, the StatTrak counter and the creator. A hint when the slot is empty,
     * a warning when there is nothing to upgrade.
     */
    private final class DataItem extends AbstractItem {

        @Override
        public @NonNull ItemProvider getItemProvider(@NonNull Player viewer) {
            ItemStack tool = toolInventory.getItem(0);

            if (tool == null || tool.isEmpty()) {
                return new ItemBuilder(Material.PAPER)
                        .setName(messages().TABLE_INSERT_NAME.component())
                        .addLoreLines(messages().TABLE_INSERT_LORE.stream().map(Message::component).toList());
            }

            List<Component> lore = new ArrayList<>();

            lore.add(messages().DATA_VALUE.component(
                    Placeholder.unparsed("value", Numbers.format(service().valueOf(tool)))));

            int count = tool.getItemMeta().getPersistentDataContainer()
                    .getOrDefault(plugin.keyManager().UPGRADE_COUNT, PersistentDataType.INTEGER, 0);
            lore.add(messages().DATA_UPGRADES.component(Placeholder.unparsed("count", String.valueOf(count))));

            if (plugin.toughness().applicable(tool)) {
                lore.add(messages().DATA_TOUGHNESS.component(
                        Placeholder.unparsed("toughness", String.valueOf(plugin.toughness().toolToughness(tool)))));
            }

            DrillData data = plugin.drills().read(tool);
            DrillType def = data == null ? null : plugin.drills().def(data);

            if (def != null) {
                int tank = plugin.drills().tank(def, data);

                lore.add(Component.empty());
                lore.add(messages().DATA_FUEL.component(
                        Placeholder.unparsed("fuel", String.valueOf(data.fuel())),
                        Placeholder.unparsed("tank", String.valueOf(tank))));
                lore.add(fuelBar(data.fuel(), tank));
                lore.add(messages().DATA_SLOTS.component(
                        Placeholder.unparsed("used", String.valueOf(data.slotsUsed())),
                        Placeholder.unparsed("slots", String.valueOf(def.slots()))));

                if (plugin.drills().active(data, DrillUpgradeType.STATTRAK) != null) {
                    lore.add(messages().DATA_BLOCKS.component(
                            Placeholder.unparsed("blocks", String.valueOf(data.blocks()))));
                }

                lore.add(messages().DATA_OWNER.component(Placeholder.unparsed("owner", data.ownerName())));
            } else if (plugin.upgradeRegistry().forItem(tool).isEmpty()) {
                lore.add(Component.empty());
                lore.add(messages().TABLE_NO_UPGRADES_NAME.component());
            }

            return new ItemBuilder(Material.BOOK)
                    .setName(messages().DATA_NAME.component())
                    .addLoreLines(lore);
        }

        @Override
        public void handleClick(@NonNull ClickType clickType, @NonNull Player player, @NonNull Click click) {
            // Informational only
        }
    }

    /** Button of a single {@link Upgrade}, click to buy the next level **/
    private final class UpgradeButton extends AbstractItem {

        private final Upgrade upgrade;

        private UpgradeButton(Upgrade upgrade) {
            this.upgrade = upgrade;
        }

        @Override
        public @NonNull ItemProvider getItemProvider(@NonNull Player viewer) {
            ItemStack tool = toolInventory.getItem(0);
            if (tool == null || tool.isEmpty()) {
                return new ItemBuilder(Material.BARRIER).setName(messages().TABLE_EMPTY_NAME.component());
            }

            UpgradeService.Result result = service().evaluate(viewer, tool, upgrade);
            int current = service().currentLevel(tool, upgrade);

            List<Component> lore = new ArrayList<>();
            lore.add(messages().UPGRADE_CURRENT.component(Placeholder.unparsed("level", String.valueOf(current))));

            if (result != UpgradeService.Result.MAX_LEVEL) {
                lore.add(messages().UPGRADE_NEXT.component(Placeholder.unparsed("level", String.valueOf(current + 1))));

                // --------- VALUE
                double gain = upgrade.value().gain(current);
                if (gain > 0) {
                    lore.add(messages().UPGRADE_VALUE.component(Placeholder.unparsed("amount", Numbers.format(gain))));
                }

                // --------- COST
                if (!service().isFree(viewer)) lore.addAll(costLines(viewer, upgrade.costAt(current)));
            }

            lore.add(Component.empty());

            // --------- STATUS
            switch (result) {
                case SUCCESS -> lore.add(messages().UPGRADE_CLICK.component());
                case MAX_LEVEL -> lore.add(messages().UPGRADE_MAX.component());
                case CONFLICT -> lore.add(messages().UPGRADE_CONFLICT.component());
                case NO_PERMISSION -> lore.add(messages().UPGRADE_NO_PERMISSION.component());
                case ECONOMY_UNAVAILABLE -> lore.add(messages().UPGRADE_ECONOMY_UNAVAILABLE.component());
                case NOT_ENOUGH_ITEMS, NOT_ENOUGH_XP, NOT_ENOUGH_MONEY -> { /* the red cost line already says it */ }
            }

            return new ItemBuilder(upgrade.icon().create(1))
                    .setName(parse(upgrade.name()))
                    .addLoreLines(lore)
                    .hideTooltip(DataComponentTypes.ATTRIBUTE_MODIFIERS)
                    .setGlint(result == UpgradeService.Result.MAX_LEVEL);
        }

        @Override
        public void handleClick(ClickType clickType, @NonNull Player clicker, @NonNull Click click) {
            if (!clickType.isLeftClick()) return;

            ItemStack tool = toolInventory.getItem(0);
            if (tool == null || tool.isEmpty()) {
                messages().RESULT_NO_TOOL.message().send(clicker);
                return;
            }

            UpgradeService.Outcome outcome = service().apply(clicker, tool, upgrade);

            switch (outcome.result()) {
                case SUCCESS -> {
                    // Post update handler of the inventory repaints the menu
                    toolInventory.setItem(null, 0, outcome.item());
                    messages().RESULT_SUCCESS.message(
                            Placeholder.parsed("name", upgrade.name()),
                            Placeholder.unparsed("level", String.valueOf(service().currentLevel(outcome.item(), upgrade)))
                    ).send(clicker);
                    clicker.playSound(clicker.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
                    return;
                }
                case NO_PERMISSION -> messages().RESULT_NO_PERMISSION.message().send(clicker);
                case MAX_LEVEL -> messages().RESULT_MAX_LEVEL.message().send(clicker);
                case CONFLICT -> messages().RESULT_CONFLICT.message().send(clicker);
                case ECONOMY_UNAVAILABLE -> messages().RESULT_ECONOMY_UNAVAILABLE.message().send(clicker);
                case NOT_ENOUGH_ITEMS -> messages().RESULT_NOT_ENOUGH_ITEMS.message().send(clicker);
                case NOT_ENOUGH_XP -> messages().RESULT_NOT_ENOUGH_XP.message().send(clicker);
                case NOT_ENOUGH_MONEY -> messages().RESULT_NOT_ENOUGH_MONEY.message().send(clicker);
            }

            clicker.playSound(clicker.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
        }
    }

    /** Switches pages of the upgrade list **/
    private final class PageButton extends AbstractItem {

        private final boolean forward;

        private PageButton(boolean forward) {
            this.forward = forward;
        }

        /** @return <code>true</code>, if there is a page to go to **/
        private boolean available() {
            return forward ? gui.getPage() < gui.getPageCount() - 1 : gui.getPage() > 0;
        }

        @Override
        public @NonNull ItemProvider getItemProvider(@NonNull Player viewer) {
            if (!available()) return new ItemBuilder(plugin.configuration().background().create(1)).setName(Component.space());

            return new ItemBuilder(Material.ARROW).setName(
                    forward ? messages().TABLE_NEXT_PAGE.component() : messages().TABLE_PREV_PAGE.component()
            );
        }

        @Override
        public void handleClick(@NonNull ClickType clickType, @NonNull Player clicker, @NonNull Click click) {
            if (!available()) return;

            gui.setPage(gui.getPage() + (forward ? 1 : -1));
            previousButton.notifyWindows();
            nextButton.notifyWindows();
        }
    }

}
