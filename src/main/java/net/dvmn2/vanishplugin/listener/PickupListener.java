package net.dvmn2.vanishplugin.listener;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import net.dvmn2.vanishplugin.VanishManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;

/** Applies the pickup toggle to items, arrows and experience. Main thread only. */
public final class PickupListener implements Listener {

    private final VanishManager manager;

    public PickupListener(VanishManager manager) {
        this.manager = manager;
    }

    @EventHandler(ignoreCancelled = true)
    public void onItem(PlayerAttemptPickupItemEvent event) {
        if (!manager.canPickup(event.getPlayer())) {
            event.setFlyAtPlayer(false);
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onArrow(PlayerPickupArrowEvent event) {
        if (!manager.canPickup(event.getPlayer())) {
            event.setFlyAtPlayer(false);
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExperience(PlayerPickupExperienceEvent event) {
        if (!manager.canPickup(event.getPlayer())) {
            event.setCancelled(true);
        }
    }
}
