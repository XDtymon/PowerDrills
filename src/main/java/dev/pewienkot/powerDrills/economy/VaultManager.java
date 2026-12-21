package dev.pewienkot.powerDrills.economy;

import dev.pewienkot.powerDrills.PowerDrills;
import dev.pewienkot.powerDrills.util.Numbers;
import org.bukkit.entity.Player;

/**
 * Safe access to the money from Vault. Vault is a <b>soft</b> dependency - without it everything but
 * the money payments works.
 * <p>
 * {@link #state()} - What is the status of the Vault connection right now?
 * <p>
 * The economy plugin may register itself after this plugin, so the state is checked on every call.
 */
public class VaultManager {

    /** Status of the connection with Vault **/
    public enum State {
        /** Turned off in <code>config.yml</code> **/
        DISABLED,
        /** Vault plugin is not installed **/
        MISSING,
        /** Vault is installed, but there is no economy plugin [ex. EssentialsX] **/
        NO_ECONOMY,
        /** Everything works **/
        CONNECTED
    }

    // ====================================== FIELDS

    private final PowerDrills plugin;

    /** Created lazily, only when Vault is installed **/
    private VaultHook hook;

    public VaultManager(PowerDrills plugin) {
        this.plugin = plugin;
    }

    // ====================================== STATE

    /** @return Current state of the Vault connection **/
    public State state() {
        if (!plugin.configuration().vaultEnabled()) return State.DISABLED;
        if (!plugin.getServer().getPluginManager().isPluginEnabled("Vault")) return State.MISSING;

        try {
            if (hook == null) hook = new VaultHook();
            return hook.available() ? State.CONNECTED : State.NO_ECONOMY;
        } catch (LinkageError e) {
            // Vault's classes could not be loaded
            return State.MISSING;
        }
    }

    /** @return <code>true</code>, if money can be used right now **/
    public boolean available() {
        return state() == State.CONNECTED;
    }

    // ====================================== ECONOMY

    /** @return <code>true</code>, if the player has the given amount of money **/
    public boolean has(Player player, double amount) {
        return available() && hook.has(player, amount);
    }

    /** @return <code>true</code>, if the money was taken **/
    public boolean withdraw(Player player, double amount) {
        return available() && hook.withdraw(player, amount);
    }

    /** @return Amount formatted by the economy plugin [ex. <code>$250</code>] **/
    public String format(double amount) {
        return available() ? hook.format(amount) : Numbers.format(amount);
    }

    /** @return Name of the economy plugin, <code>-</code> if there is none **/
    public String economyName() {
        return available() ? hook.name() : "-";
    }

}
