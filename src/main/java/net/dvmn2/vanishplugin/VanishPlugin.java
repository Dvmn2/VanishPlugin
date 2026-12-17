package net.dvmn2.vanishplugin;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.dvmn2.vanishplugin.command.VanishCommand;
import net.dvmn2.vanishplugin.listener.CommandGuardListener;
import net.dvmn2.vanishplugin.listener.ConnectionListener;
import net.dvmn2.vanishplugin.listener.PickupListener;
import net.dvmn2.vanishplugin.listener.TraceListener;
import net.dvmn2.vanishplugin.storage.PlayerStateStore;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Composition root: wiring and enable/disable order. */
public final class VanishPlugin extends JavaPlugin {

    private volatile VanishSettings settings;
    private VanishManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadSettings();

        PlayerStateStore store = new PlayerStateStore(getDataFolder().toPath().resolve("data.yml"), getLogger());
        manager = new VanishManager(this, store, () -> settings);
        manager.start();

        PluginManager plugins = getServer().getPluginManager();
        plugins.registerEvents(new ConnectionListener(manager), this);
        plugins.registerEvents(new TraceListener(manager), this);
        plugins.registerEvents(new PickupListener(manager), this);
        plugins.registerEvents(new CommandGuardListener(manager, () -> settings), this);

        VanishCommand command = new VanishCommand(this, manager);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(command.build(), "Vanish from visible players"));

        getLogger().info("Enabled.");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.shutdown();
        }
    }

    /** Re-reads config.yml and rebuilds everything derived from it. */
    public void reloadAll() {
        reloadConfig();
        reloadSettings();
        manager.onSettingsReloaded();
    }

    private void reloadSettings() {
        settings = VanishSettings.parse(getConfig(), getLogger());
        Lang.setLanguage(settings.language());
    }
}
