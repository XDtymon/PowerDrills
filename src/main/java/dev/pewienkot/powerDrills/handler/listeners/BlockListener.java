package dev.pewienkot.powerDrills.handler.listeners;

import dev.pewienkot.powerDrills.PowerDrills;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

/**
 * Class listening to destroying of blocks
 * A destroyed block is no longer an Upgrade Table
 */
public class BlockListener implements Listener {

    // ============== FIELDS

    private final PowerDrills plugin;

    // ============== INITIALIZATION

    public BlockListener(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ============== LISTENERS

    /** Called when a player breaks a block **/
    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (plugin.tables().remove(event.getBlock())) {
            plugin.messages().TABLE_REMOVED.message().send(event.getPlayer());
        }
    }

    /** Called when an entity [ex. Creeper] blows up blocks **/
    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().forEach(plugin.tables()::remove);
    }

    /** Called when a block [ex. Bed in the Nether] blows up blocks **/
    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        event.blockList().forEach(plugin.tables()::remove);
    }

}
