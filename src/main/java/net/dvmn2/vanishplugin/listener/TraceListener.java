package net.dvmn2.vanishplugin.listener;

import net.dvmn2.vanishplugin.VanishManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.GenericGameEvent;
import org.jetbrains.annotations.Nullable;

/** Suppresses the traces a vanished player would leave in the world and chat. Main thread only. */
public final class TraceListener implements Listener {

    private final VanishManager manager;

    public TraceListener(VanishManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        // A death message naming a vanished killer would reveal the killer too.
        if (isVanished(event.getPlayer()) || isVanished(event.getDamageSource().getCausingEntity())) {
            event.deathMessage(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        if (manager.isVanished(event.getPlayer())) {
            event.message(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent event) {
        if (!(event.getTarget() instanceof Player player)) {
            return;
        }
        // Orbs follow whoever may collect them; mobs ignore every vanished player.
        boolean ignored = event.getEntity() instanceof ExperienceOrb
                ? !manager.canPickup(player)
                : manager.isVanished(player);
        if (ignored) {
            event.setCancelled(true);
        }
    }

    // Not ignoreCancelled: interactions with air arrive already cancelled, physical ones must still be denied.
    @EventHandler(priority = EventPriority.HIGH)
    public void onPhysical(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL && manager.isVanished(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    /** Vibrations: sculk sensors, shriekers and wardens. */
    @EventHandler(ignoreCancelled = true)
    public void onGameEvent(GenericGameEvent event) {
        if (isVanished(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    private boolean isVanished(@Nullable Entity entity) {
        return entity instanceof Player player && manager.isVanished(player);
    }
}
