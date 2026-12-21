package dev.pewienkot.powerDrills.economy;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * The <b>only</b> class which touches Vault's classes.
 * It is created by {@link VaultManager} after checking that Vault is installed,
 * so the plugin never crashes with a missing class when Vault isn't there.
 */
final class VaultHook {

    /** @return The economy provider, or <code>null</code> if no economy plugin is registered [yet] **/
    private Economy economy() {
        RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager().getRegistration(Economy.class);
        return registration == null ? null : registration.getProvider();
    }

    boolean available() {
        return economy() != null;
    }

    boolean has(OfflinePlayer player, double amount) {
        Economy economy = economy();
        return economy != null && economy.has(player, amount);
    }

    boolean withdraw(OfflinePlayer player, double amount) {
        Economy economy = economy();
        return economy != null && economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    String format(double amount) {
        Economy economy = economy();
        return economy == null ? String.valueOf(amount) : economy.format(amount);
    }

    String name() {
        Economy economy = economy();
        return economy == null ? "-" : economy.getName();
    }
}
