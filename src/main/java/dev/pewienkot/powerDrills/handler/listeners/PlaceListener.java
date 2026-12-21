package dev.pewienkot.powerDrills.handler.listeners;

import dev.pewienkot.powerDrills.PowerDrills;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;

/**
 * Class listening to placing of blocks
 * Items of the plugin [fuels, upgrades, drills...] can look like blocks - heads or any block material -
 * but they can never be placed
 */
public class PlaceListener implements Listener {

    // ============== FIELDS

    private final PowerDrills plugin;

    // ============== INITIALIZATION

    public PlaceListener(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ============== LISTENERS

    /** Called when a player places a block **/
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!plugin.isPluginItem(event.getItemInHand())) return;

        event.setCancelled(true);
        plugin.messages().PLACE_DENIED.message().actionbar(event.getPlayer());
    }

    /** Called when a dispenser shoots an item - it places heads and some other blocks **/
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (plugin.isPluginItem(event.getItem())) event.setCancelled(true);
    }
}
