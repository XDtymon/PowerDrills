package dev.pewienkot.powerDrills.command.powerDrills;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.command.CommandBase;
import dev.pewienkot.powerDrills.drill.DrillType;
import dev.pewienkot.powerDrills.drill.DrillUpgradeDef;
import dev.pewienkot.powerDrills.drill.FuelDef;
import dev.pewienkot.powerDrills.gui.UpgradeTableGui;
import dev.pewienkot.powerDrills.toughness.ToughnessListGui;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Simple CommandTree
 * <p>
 * <code>/upgradetable</code> - opens the table [same as <code>open</code>]
 * <p>
 * <code>/upgradetable open [player]</code> - opens the table from anywhere
 * <p>
 * <code>/upgradetable apply</code> - makes the block you look at an Upgrade Table
 * <p>
 * <code>/upgradetable remove</code> - makes the block you look at a normal block again
 * <p>
 * <code>/upgradetable give drill &lt;id&gt; [player]</code> - gives a new drill, the player becomes its creator
 * <p>
 * <code>/upgradetable give fuel &lt;id&gt; [amount] [player]</code> - gives drill fuel
 * <p>
 * <code>/upgradetable give drillupgrade &lt;id&gt; [amount] [player]</code> - gives a drill upgrade item
 * <p>
 * <code>/upgradetable toughness-manager add &lt;block&gt; &lt;toughness&gt;</code> - sets a custom toughness of a block
 * <p>
 * <code>/upgradetable toughness-manager remove &lt;block&gt;</code> - removes it
 * <p>
 * <code>/upgradetable toughness-manager list</code> - shows all blocks with a custom toughness
 * <p>
 * <code>/upgradetable status</code> - shows the plugin's state [upgrades, tables, Vault]
 * <p>
 * <code>/upgradetable reload</code> - reloads the plugin
 * <p>
 * Opening from anywhere can be turned off with <code>command.enabled</code> in <code>config.yml</code>
 */
public class PowerDrillsCommandTree extends CommandBase {

    /** How far a player can be from the block, which is applied / removed **/
    private static final int TARGET_RANGE = 6;

    // ========================================= REGISTRY

    public PowerDrillsCommandTree(PowerDrills plugin) {
        super(plugin);
    }

    // ========================================= REGISTER

    /** @return CommandTree's root  **/
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {

        // The name can be changed in config.yml [command.name]
        String mainCommand = plugin.configuration().commandName();

        return Commands.literal(mainCommand)

                // --------- /upgradetable
                // No requirement here, otherwise the sub-commands would vanish too - permission is checked on execute
                .executes(ctx -> open(ctx.getSource(), null))

                // --------- OPEN
                .then(Commands.literal("open")
                        .requires(ctx -> perm(ctx, viewPermission()))
                        // /upgradetable open
                        .executes(ctx -> open(ctx.getSource(), null))
                        // /upgradetable open <player>
                        .then(playerArg()
                                .requires(ctx -> perm(ctx, "upgradeTable.open-others"))
                                .executes(ctx -> open(ctx.getSource(), player(ctx, "player")))
                        )
                )

                // --------- APPLY
                .then(Commands.literal("apply")
                        .requires(ctx -> perm(ctx, "upgradeTable.apply"))
                        .executes(ctx -> apply(ctx.getSource()))
                )

                // --------- REMOVE
                .then(Commands.literal("remove")
                        .requires(ctx -> perm(ctx, "upgradeTable.apply"))
                        .executes(ctx -> remove(ctx.getSource()))
                )

                // --------- GIVE
                .then(Commands.literal("give")
                        .requires(ctx -> perm(ctx, "upgradeTable.give"))

                        // /upgradetable give drill <id> [player]
                        .then(Commands.literal("drill")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((ctx, builder) -> suggest(builder,
                                                plugin.drillRegistry().drills().stream().map(DrillType::id).toList()))
                                        .executes(ctx -> giveDrill(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id"), null))
                                        .then(playerArg()
                                                .executes(ctx -> giveDrill(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"), player(ctx, "player"))))
                                )
                        )

                        // /upgradetable give drillupgrade <id> [amount] [player]
                        .then(Commands.literal("drillupgrade")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((ctx, builder) -> suggest(builder,
                                                plugin.drillRegistry().upgrades().stream().map(DrillUpgradeDef::id).toList()))
                                        .executes(ctx -> giveDrillUpgrade(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id"), 1, null))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 2304))
                                                .executes(ctx -> giveDrillUpgrade(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        IntegerArgumentType.getInteger(ctx, "amount"), null))
                                                .then(playerArg()
                                                        .executes(ctx -> giveDrillUpgrade(ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "id"),
                                                                IntegerArgumentType.getInteger(ctx, "amount"),
                                                                player(ctx, "player"))))
                                        )
                                )
                        )

                        // /upgradetable give fuel <id> [amount] [player]
                        .then(Commands.literal("fuel")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((ctx, builder) -> suggest(builder,
                                                plugin.drillRegistry().fuels().stream().map(FuelDef::id).toList()))
                                        .executes(ctx -> giveFuel(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id"), 1, null))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 2304))
                                                .executes(ctx -> giveFuel(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        IntegerArgumentType.getInteger(ctx, "amount"), null))
                                                .then(playerArg()
                                                        .executes(ctx -> giveFuel(ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "id"),
                                                                IntegerArgumentType.getInteger(ctx, "amount"),
                                                                player(ctx, "player"))))
                                        )
                                )
                        )
                )

                // --------- TOUGHNESS MANAGER
                .then(Commands.literal("toughness-manager")

                        // /upgradetable toughness-manager add <block> <toughness>
                        .then(Commands.literal("add")
                                .requires(ctx -> perm(ctx, "upgradeTable.toughness"))
                                .then(Commands.argument("block", StringArgumentType.word())
                                        .suggests((ctx, builder) -> suggest(builder, blockNames()))
                                        .then(Commands.argument("toughness", IntegerArgumentType.integer(1))
                                                .executes(ctx -> toughnessAdd(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "block"),
                                                        IntegerArgumentType.getInteger(ctx, "toughness"))))
                                )
                        )

                        // /upgradetable toughness-manager remove <block>
                        .then(Commands.literal("remove")
                                .requires(ctx -> perm(ctx, "upgradeTable.toughness"))
                                .then(Commands.argument("block", StringArgumentType.word())
                                        .suggests((ctx, builder) -> suggest(builder, blockNames()))
                                        .executes(ctx -> toughnessRemove(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "block")))
                                )
                        )

                        // /upgradetable toughness-manager list
                        .then(Commands.literal("list")
                                .requires(ctx -> perm(ctx, "upgradeTable.toughness.list"))
                                .executes(ctx -> toughnessList(ctx.getSource()))
                        )
                )

                // --------- STATUS
                .then(Commands.literal("status")
                        .requires(ctx -> perm(ctx, "upgradeTable.reload"))
                        .executes(ctx -> status(ctx.getSource()))
                )

                // --------- RELOAD
                .then(Commands.literal("reload")
                        .requires(ctx -> perm(ctx, "upgradeTable.reload"))
                        .executes(ctx -> reload(ctx.getSource()))
                );
    }

    // =================================== UTILITY

    /** @return View permission value of the command **/
    @Override
    public String viewPermission() {
        return "upgradeTable.command";
    }

    /** @return The block, which the player looks at, or <code>null</code> [a message is sent then] **/
    private Block targetBlock(Player player) {
        Block block = player.getTargetBlockExact(TARGET_RANGE);

        if (block == null || block.getType().isAir()) {
            messages().TABLE_NO_TARGET.message().send(player);
            return null;
        }
        return block;
    }

    // ==================================== EXECUTE

    public int reload(CommandSourceStack source) {
        plugin.reload();
        messages().PLUGIN_RELOAD.message().send(source.getSender());
        return Command.SINGLE_SUCCESS;
    }

    /** Shows how many upgrades and tables are loaded and the state of Vault **/
    public int status(CommandSourceStack source) {
        CommandSender sender = source.getSender();

        messages().STATUS.message(
                Placeholder.unparsed("upgrades", String.valueOf(plugin.upgradeRegistry().all().size())),
                Placeholder.unparsed("tables", String.valueOf(plugin.tables().size()))
        ).send(sender);

        // Vault: a warning, or a confirmation when everything works
        switch (plugin.vault().state()) {
            case CONNECTED -> messages().VAULT_CONNECTED
                    .message(Placeholder.unparsed("economy", plugin.vault().economyName())).send(sender);
            default -> plugin.vaultWarning().ifPresent(message -> message.message().send(sender));
        }

        return Command.SINGLE_SUCCESS;
    }

    /** Makes the block the player looks at an Upgrade Table **/
    public int apply(CommandSourceStack source) {
        if (!(source.getSender() instanceof Player player)) {
            messages().PLAYER_ONLY.message().send(source.getSender());
            return 0;
        }

        Block block = targetBlock(player);
        if (block == null) return 0;

        if (plugin.tables().add(block)) {
            messages().TABLE_APPLIED.message().send(player);
            return Command.SINGLE_SUCCESS;
        }

        messages().TABLE_ALREADY.message().send(player);
        return 0;
    }

    /** Makes the Upgrade Table the player looks at a normal block again **/
    public int remove(CommandSourceStack source) {
        if (!(source.getSender() instanceof Player player)) {
            messages().PLAYER_ONLY.message().send(source.getSender());
            return 0;
        }

        Block block = targetBlock(player);
        if (block == null) return 0;

        if (plugin.tables().remove(block)) {
            messages().TABLE_REMOVED.message().send(player);
            return Command.SINGLE_SUCCESS;
        }

        messages().TABLE_NOT_FOUND.message().send(player);
        return 0;
    }

    /**
     * Opens the table
     * @param target Player, who gets the table, <code>null</code> means the sender
     */
    public int open(CommandSourceStack source, Player target) {
        CommandSender sender = source.getSender();

        // --------- Can be turned off in the config
        if (!plugin.configuration().commandEnabled()) {
            messages().COMMAND_DISABLED.message().send(sender);
            return 0;
        }

        // --------- Opening for yourself, ex. /upgradetable
        if (target == null) {
            if (!(sender instanceof Player self)) {
                messages().PLAYER_ONLY.message().send(sender);
                return 0;
            }
            if (!self.hasPermission(viewPermission())) {
                messages().COMMAND_NO_PERMISSION.message().send(self);
                return 0;
            }
            target = self;
        }

        new UpgradeTableGui(plugin, target).open();
        return Command.SINGLE_SUCCESS;
    }

    // ==================================== GIVE

    /** Suggests the ids, which start like the text typed so far **/
    private CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder, Collection<String> ids) {
        ids.stream()
                .filter(id -> id.toLowerCase().startsWith(builder.getRemainingLowerCase()))
                .forEach(builder::suggest);
        return builder.buildFuture();
    }

    /** @return The receiver of /give, the sender when no player was given, <code>null</code> [message sent] if neither **/
    private Player receiver(CommandSourceStack source, Player target) {
        if (target != null) return target;

        if (source.getSender() instanceof Player self) return self;

        messages().PLAYER_ONLY.message().send(source.getSender());
        return null;
    }

    /** Gives items to the player, what does not fit falls on the ground **/
    private void give(Player target, ItemStack item) {
        target.getInventory().addItem(item).values()
                .forEach(left -> target.getWorld().dropItem(target.getLocation(), left));
    }

    public int giveDrill(CommandSourceStack source, String id, Player target) {
        DrillType def = plugin.drillRegistry().drill(id);
        if (def == null) {
            messages().GIVE_UNKNOWN.message().send(source.getSender());
            return 0;
        }

        Player receiver = receiver(source, target);
        if (receiver == null) return 0;

        // The receiver is the creator of the drill
        give(receiver, plugin.drills().create(def, receiver));

        messages().GIVE_DRILL.message(
                Placeholder.parsed("drill", def.name()),
                Placeholder.unparsed("player", receiver.getName())
        ).send(source.getSender());
        return Command.SINGLE_SUCCESS;
    }

    public int giveFuel(CommandSourceStack source, String id, int amount, Player target) {
        FuelDef fuel = plugin.drillRegistry().fuel(id);
        if (fuel == null) {
            messages().GIVE_UNKNOWN.message().send(source.getSender());
            return 0;
        }

        Player receiver = receiver(source, target);
        if (receiver == null) return 0;

        // A stack can't be bigger than its maximum, so give it in portions
        int left = amount;
        while (left > 0) {
            int portion = Math.min(left, fuel.item().material().getMaxStackSize());
            give(receiver, fuel.create(plugin.keyManager().FUEL_TYPE, portion));
            left -= portion;
        }

        messages().GIVE_FUEL.message(
                Placeholder.unparsed("amount", String.valueOf(amount)),
                Placeholder.parsed("fuel", fuel.name()),
                Placeholder.unparsed("player", receiver.getName())
        ).send(source.getSender());
        return Command.SINGLE_SUCCESS;
    }

    public int giveDrillUpgrade(CommandSourceStack source, String id, int amount, Player target) {
        DrillUpgradeDef def = plugin.drillRegistry().upgrade(id);
        if (def == null) {
            messages().GIVE_UNKNOWN.message().send(source.getSender());
            return 0;
        }

        Player receiver = receiver(source, target);
        if (receiver == null) return 0;

        // A stack can't be bigger than its maximum, so give it in portions
        int left = amount;
        while (left > 0) {
            int portion = Math.min(left, def.item().material().getMaxStackSize());
            give(receiver, plugin.drills().createUpgrade(def, portion));
            left -= portion;
        }

        messages().GIVE_DRILL_UPGRADE.message(
                Placeholder.unparsed("amount", String.valueOf(amount)),
                Placeholder.parsed("upgrade", def.name()),
                Placeholder.unparsed("player", receiver.getName())
        ).send(source.getSender());
        return Command.SINGLE_SUCCESS;
    }

    // ==================================== TOUGHNESS

    /**
     * @param alias A name from <code>toughness.list-aliases</code> of the config, ex. <code>wytrzymalosci</code>
     * @return A command with that name, which does the same as <code>toughness-manager list</code>
     */
    public LiteralCommandNode<CommandSourceStack> toughnessListAlias(String alias) {
        return Commands.literal(alias)
                .requires(ctx -> perm(ctx, "upgradeTable.toughness.list"))
                .executes(ctx -> toughnessList(ctx.getSource()))
                .build();
    }

    /** @return Names of all materials, which are blocks **/
    private Collection<String> blockNames() {
        List<String> names = new ArrayList<>();
        for (Material material : Material.values()) {
            if (!material.isLegacy() && material.isBlock() && !material.isAir()) names.add(material.name());
        }
        return names;
    }

    /** @return The block of the name, <code>null</code> [message sent] if there is no such block **/
    private Material blockOrNull(CommandSender sender, String name) {
        Material block = Material.matchMaterial(name);

        if (block == null || !block.isBlock() || block.isAir()) {
            messages().TOUGHNESS_INVALID_BLOCK.message(Placeholder.unparsed("block", name)).send(sender);
            return null;
        }
        return block;
    }

    public int toughnessAdd(CommandSourceStack source, String name, int toughness) {
        Material block = blockOrNull(source.getSender(), name);
        if (block == null) return 0;

        plugin.toughness().add(block, toughness);
        messages().TOUGHNESS_ADDED.message(
                Placeholder.unparsed("block", block.name()),
                Placeholder.unparsed("toughness", String.valueOf(toughness))
        ).send(source.getSender());
        return Command.SINGLE_SUCCESS;
    }

    public int toughnessRemove(CommandSourceStack source, String name) {
        CommandSender sender = source.getSender();
        Material block = blockOrNull(sender, name);
        if (block == null) return 0;

        var placeholder = Placeholder.unparsed("block", block.name());
        switch (plugin.toughness().remove(block)) {
            case REMOVED -> {
                messages().TOUGHNESS_REMOVED.message(placeholder).send(sender);
                return Command.SINGLE_SUCCESS;
            }
            case IN_CONFIG -> messages().TOUGHNESS_IN_CONFIG.message(placeholder).send(sender);
            case NOT_SET -> messages().TOUGHNESS_NOT_SET.message(placeholder).send(sender);
        }
        return 0;
    }

    public int toughnessList(CommandSourceStack source) {
        if (!(source.getSender() instanceof Player player)) {
            messages().PLAYER_ONLY.message().send(source.getSender());
            return 0;
        }

        if (plugin.toughness().entries().isEmpty()) {
            messages().TOUGHNESS_LIST_EMPTY.message().send(player);
            return 0;
        }

        new ToughnessListGui(plugin, player).open();
        return Command.SINGLE_SUCCESS;
    }

}
