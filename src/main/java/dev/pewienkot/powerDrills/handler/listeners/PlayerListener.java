package dev.pewienkot.powerDrills.handler.listeners;

import dev.pewienkot.powerDrills.PowerDrills;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Class listening to Player's events
 * Warns admins, when Vault is needed but not working
 */
public class PlayerListener implements Listener {

    // ============== FIELDS

    private final PowerDrills plugin;

    // ============== INITIALIZATION

    public PlayerListener(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ============== LISTENERS

    /** Called when a player joins the server **/
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.configuration().vaultWarnAdmins()) return;
        if (!event.getPlayer().hasPermission("upgradeTable.admin")) return;

        // Nobody needs the warning, when no upgrade costs money
        if (!plugin.upgradeRegistry().usesMoney()) return;

        plugin.vaultWarning().ifPresent(message -> message.message().send(event.getPlayer()));
    }
}
