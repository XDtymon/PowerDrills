package dev.pewienkot.powerDrills.handler.listeners;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.gui.UpgradeTableGui;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Class listening to Interactions [ex. player clicks a block]
 * Opens the Upgrade Table, when a block registered with <code>/upgradetable apply</code> is right clicked
 */
public class InteractionListener implements Listener {

    // ============== FIELDS

    private final PowerDrills plugin;

    // ============== INITIALIZATION

    public InteractionListener(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ============== LISTENERS

    /**
     * Called on an Interaction with a block
     */
    @EventHandler
    public void onInteraction(PlayerInteractEvent event) {

        // Only the main hand, the event is fired twice
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Block block = event.getClickedBlock();
        // Only blocks registered with /upgradetable apply
        if (block == null || !plugin.tables().isTable(block)) return;

        Player player = event.getPlayer();
        if (!player.hasPermission("upgradeTable.use")) return;

        // Sneaking with an item in hand = the player wants to place a block, not to use the table
        ItemStack held = event.getItem();
        boolean holdingItem = held != null && !held.isEmpty();
        if (plugin.configuration().sneakBypass() && player.isSneaking() && holdingItem) return;

        // Cancel the vanilla action of the block
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);

        new UpgradeTableGui(plugin, player).open();
    }
}
