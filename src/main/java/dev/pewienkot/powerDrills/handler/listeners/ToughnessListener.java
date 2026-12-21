package dev.pewienkot.powerDrills.handler.listeners;

import dev.pewienkot.powerDrills.PowerDrills;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Class listening to mining, which enforces the block toughness
 * <p>
 * A block tougher than the tool can't be broken. Mining a tough block can also be slower, this is done with
 * a temporary modifier of the player's block break speed, which lasts only while the player digs that block.
 */
public class ToughnessListener implements Listener {

    // ============== FIELDS

    private final PowerDrills plugin;

    // ============== INITIALIZATION

    public ToughnessListener(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ============== LISTENERS

    /**
     * Called when a player starts digging a block
     * Stops digging of a block which is too tough, slows down digging of the others
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(BlockDamageEvent event) {
        Player player = event.getPlayer();

        // Whatever was set for the previous block is over
        clearSpeed(player);
        if (ignores(player)) return;

        int needed = plugin.toughness().of(event.getBlock().getType());
        int has = plugin.toughness().toolToughness(player.getInventory().getItemInMainHand());

        if (has < needed) {
            event.setCancelled(true);
            tooTough(player, needed, has);
            return;
        }

        double speed = plugin.toughness().speed(needed);
        if (speed < 1.0) applySpeed(player, speed);
    }

    /**
     * Called when a player breaks a block
     * The last word - it also stops the blocks broken by other means than digging [ex. a drill's area]
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        clearSpeed(player);
        if (ignores(player)) return;

        int needed = plugin.toughness().of(event.getBlock().getType());
        int has = plugin.toughness().toolToughness(player.getInventory().getItemInMainHand());

        if (has < needed) {
            event.setCancelled(true);
            tooTough(player, needed, has);
        }
    }

    /** Called when a player stops digging a block **/
    @EventHandler
    public void onAbort(BlockDamageAbortEvent event) {
        clearSpeed(event.getPlayer());
    }

    /** Called when a player changes the held item **/
    @EventHandler
    public void onHeld(PlayerItemHeldEvent event) {
        clearSpeed(event.getPlayer());
    }

    /** Called when a player leaves **/
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clearSpeed(event.getPlayer());
    }

    // ============== UTILITY

    /** @return <code>true</code>, if the toughness does not apply to the player **/
    private boolean ignores(Player player) {
        return !plugin.configuration().toughnessEnabled()
                || player.getGameMode() == GameMode.CREATIVE
                || player.hasPermission("upgradeTable.toughness.bypass");
    }

    private void tooTough(Player player, int needed, int has) {
        plugin.messages().TOUGHNESS_TOO_TOUGH.message(
                Placeholder.unparsed("needed", String.valueOf(needed)),
                Placeholder.unparsed("has", String.valueOf(has))
        ).actionbar(player);
    }

    /** Slows the player's digging down to the multiplier **/
    private void applySpeed(Player player, double multiplier) {
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute == null) return;

        var key = plugin.keyManager().TOUGHNESS_SPEED;
        attribute.removeModifier(key);

        // 0.8 = "-0.2 of the base speed"
        attribute.addTransientModifier(new AttributeModifier(key, multiplier - 1.0, AttributeModifier.Operation.ADD_SCALAR));
    }

    private void clearSpeed(Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute != null) attribute.removeModifier(plugin.keyManager().TOUGHNESS_SPEED);
    }
}
