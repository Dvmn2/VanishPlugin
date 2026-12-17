package net.dvmn2.vanishplugin.listener;

import net.dvmn2.vanishplugin.Lang;
import net.dvmn2.vanishplugin.VanishManager;
import net.dvmn2.vanishplugin.VanishSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Closes the gaps of vanilla commands, which resolve hidden players and deliver their messages
 * to everybody. Main thread only.
 */
public final class CommandGuardListener implements Listener {

    private static final Set<String> PRIVATE_MESSAGE = Set.of("msg", "tell", "w");
    private static final Set<String> BROADCAST = Set.of("me", "say", "teammsg", "tm");
    private static final String VANILLA_NAMESPACE = "minecraft:";

    private final VanishManager manager;
    private final Supplier<VanishSettings> settings;

    public CommandGuardListener(VanishManager manager, Supplier<VanishSettings> settings) {
        this.manager = manager;
        this.settings = settings;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String[] parts = event.getMessage().substring(1).trim().split(" +");
        String label = parts[0].toLowerCase(Locale.ROOT);
        if (label.startsWith(VANILLA_NAMESPACE)) {
            label = label.substring(VANILLA_NAMESPACE.length());
        }
        Player sender = event.getPlayer();
        String[] args = Arrays.copyOfRange(parts, 1, parts.length);
        if (manager.isVanished(sender)) {
            if (!settings.get().vanishedChatCommandsEnabled()) {
                guardVanished(event, sender, label, args);
            }
        } else if (namesVanished(label, args)) {
            event.setCancelled(true);
            // The vanilla answer for an offline name.
            sender.sendMessage(Component.translatable("argument.entity.notfound.player", NamedTextColor.RED));
        }
    }

    private void guardVanished(PlayerCommandPreprocessEvent event, Player sender, String label, String[] args) {
        boolean reveals = BROADCAST.contains(label)
                || PRIVATE_MESSAGE.contains(label) && args.length > 0 && mayReachVisible(sender, args[0]);
        if (reveals) {
            event.setCancelled(true);
            sender.sendMessage(Lang.get(Lang.Key.CHAT_BLOCKED, sender));
        }
    }

    private boolean mayReachVisible(Player sender, String target) {
        if (target.startsWith("@")) {
            return true;
        }
        Player player = sender.getServer().getPlayerExact(target);
        return player != null && !manager.isVanished(player);
    }

    private boolean namesVanished(String label, String[] args) {
        if (PRIVATE_MESSAGE.contains(label)) {
            return args.length > 0 && isVanishedName(args[0]);
        }
        return settings.get().guardedCommands().contains(label)
                && Arrays.stream(args).anyMatch(this::isVanishedName);
    }

    private boolean isVanishedName(String name) {
        return manager.vanishedPlayers().stream().anyMatch(player -> player.getName().equalsIgnoreCase(name));
    }
}
