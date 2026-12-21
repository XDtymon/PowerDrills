package dev.pewienkot.powerDrills.handler.listeners;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.drill.AreaShape;
import dev.pewienkot.powerDrills.drill.DrillData;
import dev.pewienkot.powerDrills.drill.DrillType;
import dev.pewienkot.powerDrills.drill.DrillUpgradeDef;
import dev.pewienkot.powerDrills.drill.DrillUpgradeType;
import dev.pewienkot.powerDrills.drill.FuelMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemMendEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Class listening to mining with drills
 * <p>
 * Every mined block costs fuel, a drill without fuel can't mine.
 * The area upgrade breaks the blocks around the mined one,
 * the StatTrak upgrade counts everything which was mined.
 */
public class DrillListener implements Listener {

    // ============== FIELDS

    private final PowerDrills plugin;

    /** Players, whose extra blocks are being broken right now - their events are our own **/
    private final Set<UUID> breaking = new HashSet<>();

    // ============== INITIALIZATION

    public DrillListener(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ============== LISTENERS

    /**
     * Called when a player starts digging a block
     * Stops the digging of a drill with an empty tank, so there is no animation of a block which will not break
     */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(BlockDamageEvent event) {
        Player player = event.getPlayer();
        DrillData data = plugin.drills().read(player.getInventory().getItemInMainHand());
        if (data == null) return;

        DrillType def = plugin.drills().def(data);
        if (def == null || data.fuel() >= def.fuelPerBlock()) return;

        event.setCancelled(true);
        plugin.messages().DRILL_NO_FUEL.message().actionbar(player);
    }

    /**
     * Called when a player breaks a block
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();

        // Blocks broken by the area upgrade are not new actions
        if (breaking.contains(player.getUniqueId())) return;

        ItemStack hand = player.getInventory().getItemInMainHand();
        DrillData data = plugin.drills().read(hand);
        if (data == null) return;

        DrillType def = plugin.drills().def(data);
        if (def == null) return;

        int cost = def.fuelPerBlock();
        if (data.fuel() < cost) {
            event.setCancelled(true);
            plugin.messages().DRILL_NO_FUEL.message().actionbar(player);
            return;
        }

        // The block which is being broken by vanilla
        int fuel = data.fuel() - cost;
        long mined = 1;

        // --------- AREA
        DrillUpgradeDef area = plugin.drills().active(data, DrillUpgradeType.AREA);
        boolean areaOn = area != null && area.area() != null && !(player.isSneaking() && def.sneakDisablesArea());

        if (areaOn) {
            Block origin = event.getBlock();
            boolean perBlock = area.fuelMode() == FuelMode.PER_BLOCK;

            breaking.add(player.getUniqueId());
            try {
                for (Block block : targets(player, origin, area.area(), hand, def)) {
                    if (perBlock && fuel < cost) break;

                    // Breaks like the player did - protection plugins can still say no
                    if (!player.breakBlock(block)) continue;

                    mined++;
                    if (perBlock) fuel -= cost;

                    // The drill may have broken
                    if (!plugin.drills().isDrill(player.getInventory().getItemInMainHand())) break;
                }
            } finally {
                breaking.remove(player.getUniqueId());
            }
        }

        // --------- SAVE
        ItemStack current = player.getInventory().getItemInMainHand();
        DrillData fresh = plugin.drills().read(current);
        if (fresh == null) return;

        fresh.setFuel(fuel);
        if (plugin.drills().active(fresh, DrillUpgradeType.STATTRAK) != null) fresh.addBlocks(mined);
        plugin.drills().save(current, fresh);
    }

    /**
     * Called when an item is about to lose durability
     * A drill never wears out, its durability bar shows the fuel
     */
    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent event) {
        if (plugin.drills().isDrill(event.getItem())) event.setCancelled(true);
    }

    /**
     * Called when an item is repaired with Mending
     * Repairing would refill the fuel bar without fuel, the bar is always set from the real fuel
     */
    @EventHandler(ignoreCancelled = true)
    public void onItemMend(PlayerItemMendEvent event) {
        if (plugin.drills().isDrill(event.getItem())) event.setCancelled(true);
    }

    // ============== UTILITY

    /** @return Blocks around the mined one, which the drill is allowed to break **/
    private List<Block> targets(Player player, Block origin, AreaShape shape, ItemStack tool, DrillType def) {
        BlockFace face = BlockFace.UP;

        RayTraceResult hit = player.rayTraceBlocks(6);
        if (hit != null && origin.equals(hit.getHitBlock()) && hit.getHitBlockFace() != null) {
            face = hit.getHitBlockFace();
        }

        List<Block> targets = new ArrayList<>();
        for (Block block : shape.blocks(origin, face)) {
            if (canMine(block, tool, def)) targets.add(block);
        }
        return targets;
    }

    private boolean canMine(Block block, ItemStack tool, DrillType def) {
        if (block.getType().isAir() || block.isLiquid()) return false;

        // Bedrock and other unbreakable blocks
        if (block.getType().getHardness() < 0) return false;

        if (def.onlyPreferredTool() && !block.isPreferredTool(tool)) return false;

        // Too tough for the drill
        if (!plugin.toughness().canBreak(tool, block.getType())) return false;

        // Never destroy chests and other containers by accident
        return !(block.getState(false) instanceof Container);
    }
}
