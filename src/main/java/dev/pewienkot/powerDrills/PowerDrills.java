package dev.pewienkot.powerDrills;

import dev.pewienkot.powerDrills.command.powerDrills.PowerDrillsCommandTree;
import dev.pewienkot.powerDrills.configuration.PluginConfiguration;
import dev.pewienkot.powerDrills.drill.DrillLoreRenderer;
import dev.pewienkot.powerDrills.drill.DrillManager;
import dev.pewienkot.powerDrills.drill.DrillRegistry;
import dev.pewienkot.powerDrills.economy.VaultManager;
import dev.pewienkot.powerDrills.gui.UpgradeTableGui;
import dev.pewienkot.powerDrills.handler.ListenerHandler;
import dev.pewienkot.powerDrills.messages.Message;
import dev.pewienkot.powerDrills.messages.Messages;
import dev.pewienkot.powerDrills.registry.KeyManager;
import dev.pewienkot.powerDrills.table.TableManager;
import dev.pewienkot.powerDrills.toughness.ToughnessManager;
import dev.pewienkot.powerDrills.upgrade.ItemLoreRenderer;
import dev.pewienkot.powerDrills.upgrade.UpgradeRegistry;
import dev.pewienkot.powerDrills.upgrade.UpgradeService;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PowerDrills extends JavaPlugin {

    // ------------------------------------------------ FIELDS

    /** Plugin's configuration **/
    private PluginConfiguration configuration;

    /** Plugin's messages **/
    private Messages messages;

    /** Plugin's {@link org.bukkit.NamespacedKey}s **/
    private KeyManager keyManager;

    /** All upgrades from the config **/
    private UpgradeRegistry upgradeRegistry;

    /** Checks and performs the upgrades **/
    private UpgradeService upgradeService;

    /** Drills and fuels from the config **/
    private DrillRegistry drillRegistry;

    /** Creates drills and their upgrades, reads and writes their data **/
    private DrillManager drillManager;

    /** Lore of drills **/
    private DrillLoreRenderer drillLore;

    /** Block toughness **/
    private ToughnessManager toughnessManager;

    /** Soft dependency - money payments **/
    private VaultManager vaultManager;

    /** Blocks registered with /upgradetable apply **/
    private TableManager tableManager;

    /** Writes the custom lore of upgraded items **/
    private ItemLoreRenderer itemLore;

    /** Plugin's listenerHandler **/
    private ListenerHandler listenerHandler;

    /** Tables, which are open right now **/
    private final Set<UpgradeTableGui> openTables = ConcurrentHashMap.newKeySet();

    // ================================================= STARTUP

    // --------------------------- ENABLE
    @Override
    public void onEnable() {
        initialize();
    }

    // --------------------------- DISABLE
    @Override
    public void onDisable() {
        // Closing gives the items from the table slots back to the players
        closeTables();

        if (tableManager != null) tableManager.save();
    }

    // ================================================= INITIALIZATION

    public void initialize() {

        // --------- CONFIG & MESSAGES
        // Messages need the language file loaded by the configuration
        configuration = new PluginConfiguration(this);
        messages = new Messages(this);

        // --------- NAMESPACED KEYS
        keyManager = new KeyManager(this);

        // --------- VAULT [soft dependency]
        vaultManager = new VaultManager(this);

        // --------- UPGRADES
        upgradeRegistry = new UpgradeRegistry(this);
        itemLore = new ItemLoreRenderer(this);
        upgradeService = new UpgradeService(this);

        // --------- DRILLS
        drillRegistry = new DrillRegistry(this);
        drillManager = new DrillManager(this);
        drillLore = new DrillLoreRenderer(this);

        // --------- TABLES
        tableManager = new TableManager(this);

        // --------- TOUGHNESS
        toughnessManager = new ToughnessManager(this);

        // --------- COMMANDS
        // Changing commands requires a restart
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            PowerDrillsCommandTree tree = new PowerDrillsCommandTree(this);

            // The main command with its other names, ex. /ulepszenia does the same as /upgradetable
            List<String> aliases = new ArrayList<>(configuration.commandAliases());
            aliases.remove(configuration.commandName());
            event.registrar().register(tree.build().build(), "Opens and manages the Upgrade Table", aliases);

            // Short commands for the list of toughnesses, ex. /wytrzymalosci
            for (String alias : configuration.toughnessListAliases()) {
                if (alias.equals(configuration.commandName()) || aliases.contains(alias)) continue;
                event.registrar().register(tree.toughnessListAlias(alias), "Shows blocks with a custom toughness");
            }
        });

        // --------- LISTENERS
        listenerHandler = new ListenerHandler(this);

        // --------- VAULT STATUS
        // Next tick - the economy plugin may enable after this one
        getServer().getScheduler().runTask(this, this::reportVault);

        // --------- OTHER
        if (configuration.isDebug()) {
            getComponentLogger().info(Component.text("Plugin launched in debug mode!", NamedTextColor.GOLD));
        }

    }

    // ================================================= RELOAD

    public void reload() {
        // Open tables hold the old upgrades - close them first
        closeTables();

        configuration.reload();
        messages = new Messages(this);

        upgradeRegistry.load();
        drillRegistry.load();
        toughnessManager.load();
        listenerHandler.reload();
        reportVault();
    }

    // ================================================= UTILITY

    public void fatalErrorStop(Component component) {
        getServer().getConsoleSender().sendMessage(component);
        getServer().getPluginManager().disablePlugin(this);
    }

    /** @return <code>true</code>, if the item was made by this plugin [a fuel, an upgrade, a drill...] **/
    public boolean isPluginItem(ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return false;

        var pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(keyManager.DRILL_ID) || pdc.has(keyManager.DRILL_UPGRADE)
                || pdc.has(keyManager.FUEL_TYPE) || pdc.has(keyManager.UPGRADE_COUNT);
    }

    /** @return Warning about the Vault state, empty if Vault works **/
    public Optional<Message> vaultWarning() {
        return switch (vaultManager.state()) {
            case CONNECTED -> Optional.empty();
            case MISSING -> Optional.of(messages.VAULT_MISSING);
            case NO_ECONOMY -> Optional.of(messages.VAULT_NO_ECONOMY);
            case DISABLED -> Optional.of(messages.VAULT_DISABLED);
        };
    }

    /**
     * Prints the Vault state to the console. A problem is a loud warning only when some upgrade costs money,
     * otherwise it is not worth the noise
     */
    private void reportVault() {
        if (vaultManager.available()) {
            messages.VAULT_CONNECTED
                    .message(net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("economy", vaultManager.economyName()))
                    .console();
            return;
        }

        if (upgradeRegistry.usesMoney()) vaultWarning().ifPresent(message -> message.message().console());
    }

    /** Closes all open tables **/
    private void closeTables() {
        new ArrayList<>(openTables).forEach(UpgradeTableGui::close);
        openTables.clear();
    }

    // ================================================= ACCESS

    public PluginConfiguration configuration() {
        return configuration;
    }

    public KeyManager keyManager() {
        return keyManager;
    }

    public Messages messages() {
        return messages;
    }

    public UpgradeRegistry upgradeRegistry() {
        return upgradeRegistry;
    }

    public UpgradeService upgradeService() {
        return upgradeService;
    }

    public DrillRegistry drillRegistry() {
        return drillRegistry;
    }

    /** @return Creates drills, reads and writes their data **/
    public DrillManager drills() {
        return drillManager;
    }

    public DrillLoreRenderer drillLore() {
        return drillLore;
    }

    public ToughnessManager toughness() {
        return toughnessManager;
    }

    public VaultManager vault() {
        return vaultManager;
    }

    public TableManager tables() {
        return tableManager;
    }

    public ItemLoreRenderer itemLore() {
        return itemLore;
    }

    public ListenerHandler listenerHandler() {
        return listenerHandler;
    }

    /** @return Tables, which are open right now **/
    public Set<UpgradeTableGui> openTables() {
        return openTables;
    }
}
