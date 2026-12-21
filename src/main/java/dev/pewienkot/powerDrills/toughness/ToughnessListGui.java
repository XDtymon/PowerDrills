package dev.pewienkot.powerDrills.toughness;

import dev.pewienkot.powerDrills.PowerDrills;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.Click;
import xyz.xenondevs.invui.gui.Markers;
import xyz.xenondevs.invui.gui.PagedGui;
import xyz.xenondevs.invui.item.AbstractItem;
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemBuilder;
import xyz.xenondevs.invui.item.ItemProvider;
import xyz.xenondevs.invui.window.Window;

import java.util.ArrayList;
import java.util.List;

/**
 * The list of blocks with a custom toughness [<code>/upgradetable toughness-manager list</code>], made with InvUI.
 * <p>
 * Every block shows its toughness, mining speed and where the toughness was set.
 * Admins [<code>upgradeTable.toughness</code>] can remove an entry added with a command by clicking it.
 * <p>
 * {@link #open()} - Opens the list for the player
 */
public class ToughnessListGui {

    // ====================================== FIELDS

    private final PowerDrills plugin;
    private final Player player;

    private final PageButton previousButton = new PageButton(false);
    private final PageButton nextButton = new PageButton(true);

    private PagedGui<Item> gui;

    // ====================================== INITIALIZATION

    public ToughnessListGui(PowerDrills plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    // ====================================== OPEN

    /** Builds the list and opens it **/
    public void open() {
        gui = PagedGui.itemsBuilder()
                .setStructure(
                        "#########",
                        "#xxxxxxx#",
                        "#xxxxxxx#",
                        "#xxxxxxx#",
                        "#xxxxxxx#",
                        "#<#####>#"
                )
                .addIngredient('#', new ItemBuilder(plugin.configuration().background().create(1)).setName(Component.space()))
                .addIngredient('x', Markers.CONTENT_LIST_SLOT_HORIZONTAL)
                .addIngredient('<', previousButton)
                .addIngredient('>', nextButton)
                .build();

        gui.setContent(items());

        Window.builder()
                .setViewer(player)
                .setTitle(plugin.messages().TOUGHNESS_LIST_TITLE.component())
                .setUpperGui(gui)
                .build()
                .open();
    }

    /** @return One item for every block with a custom toughness **/
    private List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (ToughnessManager.Entry entry : plugin.toughness().entries()) items.add(new EntryItem(entry));
        return items;
    }

    // ====================================== ITEMS

    /** A block and its toughness. Click to remove, when it was added with a command **/
    private final class EntryItem extends AbstractItem {

        private final ToughnessManager.Entry entry;

        private EntryItem(ToughnessManager.Entry entry) {
            this.entry = entry;
        }

        @Override
        public @NonNull ItemProvider getItemProvider(@NonNull Player viewer) {
            var messages = plugin.messages();

            // Some blocks have no item [ex. water], they are shown as a barrier with their name
            Material icon = entry.block().isItem() ? entry.block() : Material.BARRIER;
            ItemBuilder builder = new ItemBuilder(icon).setName(Component.translatable(entry.block()));

            List<Component> lore = new ArrayList<>();
            lore.add(messages.TOUGHNESS_LIST_LEVEL.component(
                    Placeholder.unparsed("toughness", String.valueOf(entry.toughness()))));
            lore.add(messages.TOUGHNESS_LIST_SPEED.component(
                    Placeholder.unparsed("speed", String.valueOf(plugin.toughness().speed(entry.toughness())))));
            lore.add(entry.source() == ToughnessManager.Source.CONFIG
                    ? messages.TOUGHNESS_LIST_SOURCE_CONFIG.component()
                    : messages.TOUGHNESS_LIST_SOURCE_COMMAND.component());

            if (removable(viewer)) {
                lore.add(Component.empty());
                lore.add(messages.TOUGHNESS_LIST_REMOVE.component());
            }

            return builder.addLoreLines(lore);
        }

        private boolean removable(Player viewer) {
            return entry.source() == ToughnessManager.Source.COMMAND && viewer.hasPermission("upgradeTable.toughness");
        }

        @Override
        public void handleClick(@NonNull ClickType clickType, @NonNull Player clicker, @NonNull Click click) {
            if (!removable(clicker)) return;

            plugin.toughness().remove(entry.block());
            plugin.messages().TOUGHNESS_REMOVED.message(
                    Placeholder.unparsed("block", entry.block().name())).send(clicker);

            // The block may still have a toughness from the config
            gui.setContent(items());
        }
    }

    /** Switches pages of the list **/
    private final class PageButton extends AbstractItem {

        private final boolean forward;

        private PageButton(boolean forward) {
            this.forward = forward;
        }

        private boolean available() {
            return forward ? gui.getPage() < gui.getPageCount() - 1 : gui.getPage() > 0;
        }

        @Override
        public @NonNull ItemProvider getItemProvider(@NonNull Player viewer) {
            if (!available()) return new ItemBuilder(plugin.configuration().background().create(1)).setName(Component.space());

            return new ItemBuilder(Material.ARROW).setName(
                    forward ? plugin.messages().TABLE_NEXT_PAGE.component() : plugin.messages().TABLE_PREV_PAGE.component());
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
