package net.dvmn2.vanishplugin;

import net.dvmn2.vanishplugin.storage.PlayerState;
import net.dvmn2.vanishplugin.storage.PlayerStateStore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Owns the vanish state and applies it to online players. Main thread only.
 * Invariant: a viewer sees a target unless the target is vanished and the viewer is not.
 */
public final class VanishManager {

    /** Result of a mode change. */
    public enum Change { CHANGED, UNCHANGED }

    /** Mobs further away than this cannot be chasing the player. */
    private static final double FORGET_RADIUS_BLOCKS = 64.0;
    private static final String FEEDBACK_PERMISSION = "minecraft.admin.command_feedback";
    private static final String COMPLETION_PERMISSION = "paper.bypass-visibility.tab-completion";

    private final JavaPlugin plugin;
    private final PlayerStateStore store;
    private final Supplier<VanishSettings> settings;
    private final Map<UUID, PlayerState> states = new HashMap<>();
    private final Map<UUID, PermissionAttachment> guards = new HashMap<>();

    public VanishManager(JavaPlugin plugin, PlayerStateStore store, Supplier<VanishSettings> settings) {
        this.plugin = plugin;
        this.store = store;
        this.settings = settings;
    }

    public void start() {
        states.putAll(store.load());
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (isVanished(player)) {
                applyTraits(player, true);
            }
            refreshVisibility(player);
            if (isVanished(player)) {
                markInTab(player, true);
            }
        }
        updateGuards(null);
    }

    public void shutdown() {
        store.save(states);
        // On server stop players must stay hidden until they are disconnected.
        if (plugin.getServer().isStopping()) {
            return;
        }
        for (Player target : plugin.getServer().getOnlinePlayers()) {
            if (isVanished(target)) {
                applyTraits(target, false);
                markInTab(target, false);
                for (Player viewer : plugin.getServer().getOnlinePlayers()) {
                    viewer.showPlayer(plugin, target);
                }
            }
        }
        guards.forEach((id, attachment) -> attachment.remove());
        guards.clear();
    }

    public void onSettingsReloaded() {
        updateGuards(null);
    }

    public boolean isVanished(Player player) {
        return state(player).vanished();
    }

    public boolean canPickup(Player player) {
        return state(player).canPickup();
    }

    public List<Player> vanishedPlayers() {
        return plugin.getServer().getOnlinePlayers().stream()
                .filter(this::isVanished)
                .map(Player.class::cast)
                .toList();
    }

    public Change setVanished(Player player, boolean vanished) {
        if (isVanished(player) == vanished) {
            return Change.UNCHANGED;
        }
        update(player, state(player).withVanished(vanished));
        applyTraits(player, vanished);
        // The name is restored before visible players get the entry and marked only after they lose it.
        if (!vanished) {
            markInTab(player, false);
        }
        refreshVisibility(player);
        if (vanished) {
            markInTab(player, true);
        }
        if (vanished) {
            forgetTarget(player);
        }
        announce(player, vanished);
        updateGuards(null);
        return Change.CHANGED;
    }

    /** Changes pickup for the current mode of the player. */
    public void setPickup(Player player, boolean enabled) {
        update(player, state(player).withPickup(enabled));
    }

    /** Must run before the server introduces the joining player to the others. */
    public void handleJoin(Player player) {
        if (isVanished(player)) {
            applyTraits(player, true);
        }
        refreshVisibility(player);
        if (isVanished(player)) {
            markInTab(player, true);
        }
        updateGuards(null);
    }

    public void handleQuit(Player player) {
        PermissionAttachment attachment = guards.remove(player.getUniqueId());
        if (attachment != null) {
            attachment.remove();
        }
        updateGuards(player);
    }

    private PlayerState state(Player player) {
        return states.getOrDefault(player.getUniqueId(), PlayerState.defaults());
    }

    private void update(Player player, PlayerState state) {
        states.put(player.getUniqueId(), state);
        store.save(states);
    }

    private void refreshVisibility(Player player) {
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (!other.equals(player)) {
                refresh(player, other);
                refresh(other, player);
            }
        }
    }

    private void refresh(Player viewer, Player target) {
        if (isVanished(target) && !isVanished(viewer)) {
            viewer.hidePlayer(plugin, target);
        } else {
            viewer.showPlayer(plugin, target);
        }
    }

    private static void applyTraits(Player player, boolean vanished) {
        player.setSleepingIgnored(vanished);
        player.setAffectsSpawning(!vanished);
        player.setCollidable(!vanished);
    }

    /** Only vanished viewers have the tab entry of a vanished player, so the mark is seen by them alone. */
    private static void markInTab(Player player, boolean vanished) {
        player.playerListName(vanished
                ? Component.text(player.getName(), NamedTextColor.GRAY, TextDecoration.ITALIC)
                : null);
    }

    private static void forgetTarget(Player player) {
        for (Entity entity : player.getNearbyEntities(FORGET_RADIUS_BLOCKS, FORGET_RADIUS_BLOCKS,
                FORGET_RADIUS_BLOCKS)) {
            if (entity instanceof Mob mob && player.equals(mob.getTarget())) {
                mob.setTarget(null);
            }
        }
    }

    private void announce(Player player, boolean vanished) {
        if (!settings.get().fakeMessagesEnabled()) {
            return;
        }
        // Client-side translation keys give exactly the vanilla text in every language.
        String key = vanished ? "multiplayer.player.left" : "multiplayer.player.joined";
        Component message = Component.translatable(key, NamedTextColor.YELLOW, player.displayName());
        for (Player viewer : plugin.getServer().getOnlinePlayers()) {
            if (!viewer.equals(player) && !isVanished(viewer)) {
                viewer.sendMessage(message);
            }
        }
    }

    /**
     * While somebody is vanished, takes from visible players the permissions that make the server
     * send them names of vanished players.
     */
    private void updateGuards(@Nullable Player leaving) {
        boolean anyVanished = plugin.getServer().getOnlinePlayers().stream()
                .anyMatch(player -> !player.equals(leaving) && isVanished(player));
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.equals(leaving)) {
                continue;
            }
            PermissionAttachment attachment =
                    guards.computeIfAbsent(player.getUniqueId(), id -> player.addAttachment(plugin));
            boolean guard = anyVanished && !isVanished(player);
            setDenied(attachment, COMPLETION_PERMISSION, guard);
            setDenied(attachment, FEEDBACK_PERMISSION, guard && settings.get().muteCommandFeedback());
        }
    }

    private static void setDenied(PermissionAttachment attachment, String permission, boolean denied) {
        if (denied) {
            attachment.setPermission(permission, false);
        } else {
            attachment.unsetPermission(permission);
        }
    }
}
