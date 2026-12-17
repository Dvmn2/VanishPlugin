package net.dvmn2.vanishplugin.listener;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import net.dvmn2.vanishplugin.VanishManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Keeps vanished players out of join/quit messages and the server list. Main thread only. */
public final class ConnectionListener implements Listener {

    private final VanishManager manager;

    public ConnectionListener(VanishManager manager) {
        this.manager = manager;
    }

    // LOWEST: other plugins must already see the correct visibility in their join handlers.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        manager.handleJoin(event.getPlayer());
    }

    // HIGHEST: overrides join messages set by other plugins.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoinMessage(PlayerJoinEvent event) {
        if (manager.isVanished(event.getPlayer())) {
            event.joinMessage(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        if (manager.isVanished(event.getPlayer())) {
            event.quitMessage(null);
        }
        manager.handleQuit(event.getPlayer());
    }

    @EventHandler
    public void onPing(PaperServerListPingEvent event) {
        event.getListedPlayers().removeIf(listed -> {
            Player player = Bukkit.getPlayer(listed.id());
            return player != null && manager.isVanished(player);
        });
        // The sample may be shorter than the online list, so the count is taken from the server.
        int vanished = manager.vanishedPlayers().size();
        event.setNumPlayers(Math.max(0, event.getNumPlayers() - vanished));
    }
}
