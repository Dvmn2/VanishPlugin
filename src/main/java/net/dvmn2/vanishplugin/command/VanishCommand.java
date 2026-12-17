package net.dvmn2.vanishplugin.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.dvmn2.vanishplugin.Lang;
import net.dvmn2.vanishplugin.Permissions;
import net.dvmn2.vanishplugin.VanishManager;
import net.dvmn2.vanishplugin.VanishPlugin;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The /vanish command.
 * <pre>
 * /vanish                               toggle own mode
 * /vanish on|off [&lt;players&gt;]
 * /vanish pickup                        toggle own pickup
 * /vanish pickup on|off [&lt;players&gt;]
 * /vanish list
 * /vanish reload
 * </pre>
 */
public final class VanishCommand {

    private static final String ARG_TARGETS = "targets";

    private final VanishPlugin plugin;
    private final VanishManager manager;

    public VanishCommand(VanishPlugin plugin, VanishManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("vanish")
                .requires(src -> has(src, Permissions.USE) || has(src, Permissions.PICKUP)
                        || has(src, Permissions.RELOAD))
                .executes(ctx -> withSelf(ctx, Permissions.USE,
                        player -> changeMode(ctx, player, !manager.isVanished(player))))
                .then(modeNode("on", true))
                .then(modeNode("off", false))
                .then(Commands.literal("pickup")
                        .requires(src -> has(src, Permissions.PICKUP))
                        .executes(ctx -> withSelf(ctx, Permissions.PICKUP,
                                player -> changePickup(ctx, player, !manager.canPickup(player))))
                        .then(pickupNode("on", true))
                        .then(pickupNode("off", false)))
                .then(Commands.literal("list")
                        .requires(src -> has(src, Permissions.USE))
                        .executes(this::list))
                .then(Commands.literal("reload")
                        .requires(src -> has(src, Permissions.RELOAD))
                        .executes(this::reload))
                .build();
    }

    private LiteralArgumentBuilder<CommandSourceStack> modeNode(String literal, boolean vanished) {
        return Commands.literal(literal)
                .requires(src -> has(src, Permissions.USE))
                .executes(ctx -> withSelf(ctx, Permissions.USE,
                        player -> changeMode(ctx, player, vanished)))
                .then(Commands.argument(ARG_TARGETS, ArgumentTypes.players())
                        .requires(src -> has(src, Permissions.OTHERS))
                        .executes(ctx -> forTargets(ctx, player -> changeMode(ctx, player, vanished))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> pickupNode(String literal, boolean enabled) {
        return Commands.literal(literal)
                .executes(ctx -> withSelf(ctx, Permissions.PICKUP,
                        player -> changePickup(ctx, player, enabled)))
                .then(Commands.argument(ARG_TARGETS, ArgumentTypes.players())
                        .requires(src -> has(src, Permissions.OTHERS))
                        .executes(ctx -> forTargets(ctx, player -> changePickup(ctx, player, enabled))));
    }

    /** One change applied to one player. */
    private interface PlayerAction {
        void apply(Player player);
    }

    private static int withSelf(CommandContext<CommandSourceStack> ctx, String permission, PlayerAction action) {
        CommandSender sender = ctx.getSource().getSender();
        if (!sender.hasPermission(permission)) {
            return 0;
        }
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            sender.sendMessage(Lang.get(Lang.Key.ONLY_PLAYERS, sender));
            return 0;
        }
        action.apply(player);
        return Command.SINGLE_SUCCESS;
    }

    private static int forTargets(CommandContext<CommandSourceStack> ctx, PlayerAction action) {
        CommandSender sender = ctx.getSource().getSender();
        List<Player> targets = resolve(ctx);
        if (targets == null || targets.isEmpty()) {
            sender.sendMessage(Lang.get(Lang.Key.NO_PLAYERS_FOUND, sender));
            return 0;
        }
        targets.forEach(action::apply);
        return targets.size();
    }

    private static @Nullable List<Player> resolve(CommandContext<CommandSourceStack> ctx) {
        try {
            return ctx.getArgument(ARG_TARGETS, PlayerSelectorArgumentResolver.class).resolve(ctx.getSource());
        } catch (CommandSyntaxException ex) {
            // The caller reports that nobody was found.
            return null;
        }
    }

    private void changeMode(CommandContext<CommandSourceStack> ctx, Player target, boolean vanished) {
        CommandSender sender = ctx.getSource().getSender();
        boolean changed = manager.setVanished(target, vanished) == VanishManager.Change.CHANGED;
        Lang.Key self;
        Lang.Key other;
        if (changed) {
            self = vanished ? Lang.Key.VANISHED_SELF : Lang.Key.VISIBLE_SELF;
            other = vanished ? Lang.Key.VANISHED_OTHER : Lang.Key.VISIBLE_OTHER;
        } else {
            self = vanished ? Lang.Key.ALREADY_VANISHED_SELF : Lang.Key.ALREADY_VISIBLE_SELF;
            other = vanished ? Lang.Key.ALREADY_VANISHED_OTHER : Lang.Key.ALREADY_VISIBLE_OTHER;
        }
        report(sender, target, self, other, changed);
    }

    private void changePickup(CommandContext<CommandSourceStack> ctx, Player target, boolean enabled) {
        manager.setPickup(target, enabled);
        report(ctx.getSource().getSender(), target,
                enabled ? Lang.Key.PICKUP_ON_SELF : Lang.Key.PICKUP_OFF_SELF,
                enabled ? Lang.Key.PICKUP_ON_OTHER : Lang.Key.PICKUP_OFF_OTHER,
                true);
    }

    private static void report(CommandSender sender, Player target, Lang.Key self, Lang.Key other,
            boolean changed) {
        if (sender.equals(target)) {
            sender.sendMessage(Lang.get(self, sender));
            return;
        }
        sender.sendMessage(Lang.get(other, sender, Placeholder.unparsed("player", target.getName())));
        if (changed) {
            target.sendMessage(Lang.get(self, target));
        }
    }

    private int list(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        List<Player> vanished = manager.vanishedPlayers();
        if (vanished.isEmpty()) {
            sender.sendMessage(Lang.get(Lang.Key.LIST_EMPTY, sender));
            return 0;
        }
        String names = vanished.stream().map(Player::getName).collect(Collectors.joining(", "));
        sender.sendMessage(Lang.get(Lang.Key.LIST, sender, Placeholder.unparsed("players", names)));
        return vanished.size();
    }

    private int reload(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        plugin.reloadAll();
        sender.sendMessage(Lang.get(Lang.Key.RELOADED, sender));
        return Command.SINGLE_SUCCESS;
    }

    private static boolean has(CommandSourceStack source, String permission) {
        return source.getSender().hasPermission(permission);
    }
}
