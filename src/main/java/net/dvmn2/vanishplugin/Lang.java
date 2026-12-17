package net.dvmn2.vanishplugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Localised messages. Thread-safe: the tables are filled once, the language is volatile. */
public final class Lang {

    public enum Key {
        ONLY_PLAYERS,
        RELOADED,
        NO_PLAYERS_FOUND,
        VANISHED_SELF,
        VISIBLE_SELF,
        ALREADY_VANISHED_SELF,
        ALREADY_VISIBLE_SELF,
        VANISHED_OTHER,
        VISIBLE_OTHER,
        ALREADY_VANISHED_OTHER,
        ALREADY_VISIBLE_OTHER,
        PICKUP_ON_SELF,
        PICKUP_OFF_SELF,
        PICKUP_ON_OTHER,
        PICKUP_OFF_OTHER,
        LIST,
        LIST_EMPTY,
        INDICATOR,
        CHAT_BLOCKED
    }

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Map<Key, String> RU = new EnumMap<>(Key.class);
    private static final Map<Key, String> EN = new EnumMap<>(Key.class);

    private static volatile String language = "auto";

    static {
        put(Key.ONLY_PLAYERS,
                "<red>Эту команду могут использовать только игроки.",
                "<red>This command can only be used by players.");
        put(Key.RELOADED,
                "<green>Конфигурация перезагружена.",
                "<green>Configuration reloaded.");
        put(Key.NO_PLAYERS_FOUND,
                "<red>Игроки не найдены.",
                "<red>No players found.");
        put(Key.VANISHED_SELF,
                "<green>Вы в невидимом режиме.",
                "<green>You are now vanished.");
        put(Key.VISIBLE_SELF,
                "<green>Вы в видимом режиме.",
                "<green>You are now visible.");
        put(Key.ALREADY_VANISHED_SELF,
                "<gray>Вы уже в невидимом режиме.",
                "<gray>You are already vanished.");
        put(Key.ALREADY_VISIBLE_SELF,
                "<gray>Вы уже в видимом режиме.",
                "<gray>You are already visible.");
        put(Key.VANISHED_OTHER,
                "<green>Игрок <player> переведён в невидимый режим.",
                "<green><player> is now vanished.");
        put(Key.VISIBLE_OTHER,
                "<green>Игрок <player> переведён в видимый режим.",
                "<green><player> is now visible.");
        put(Key.ALREADY_VANISHED_OTHER,
                "<gray>Игрок <player> уже в невидимом режиме.",
                "<gray><player> is already vanished.");
        put(Key.ALREADY_VISIBLE_OTHER,
                "<gray>Игрок <player> уже в видимом режиме.",
                "<gray><player> is already visible.");
        put(Key.PICKUP_ON_SELF,
                "<green>Подбор предметов включён.",
                "<green>Item pickup enabled.");
        put(Key.PICKUP_OFF_SELF,
                "<green>Подбор предметов выключен.",
                "<green>Item pickup disabled.");
        put(Key.PICKUP_ON_OTHER,
                "<green>Подбор предметов для <player> включён.",
                "<green>Item pickup enabled for <player>.");
        put(Key.PICKUP_OFF_OTHER,
                "<green>Подбор предметов для <player> выключен.",
                "<green>Item pickup disabled for <player>.");
        put(Key.LIST,
                "<gold>Невидимые игроки:</gold> <players>",
                "<gold>Vanished players:</gold> <players>");
        put(Key.LIST_EMPTY,
                "<gray>Невидимых игроков в сети нет.",
                "<gray>No vanished players online.");
        put(Key.INDICATOR,
                "<gray>Вы в невидимом режиме",
                "<gray>You are vanished");
        put(Key.CHAT_BLOCKED,
                "<red>В невидимом режиме эта команда выдала бы вас.",
                "<red>This command would reveal you while vanished.");
        verify();
    }

    private Lang() {
    }

    public static void setLanguage(String value) {
        language = value == null || value.isBlank() ? "auto" : value.toLowerCase(Locale.ROOT);
    }

    public static Component get(Key key, CommandSender sender, TagResolver... resolvers) {
        return MM.deserialize(table(sender).get(key), resolvers);
    }

    private static Map<Key, String> table(CommandSender sender) {
        return switch (language) {
            case "ru" -> RU;
            case "en" -> EN;
            default -> sender instanceof Player player
                    && "ru".equalsIgnoreCase(player.locale().getLanguage()) ? RU : EN;
        };
    }

    private static void put(Key key, String ru, String en) {
        RU.put(key, ru);
        EN.put(key, en);
    }

    private static void verify() {
        for (Key key : Key.values()) {
            if (!RU.containsKey(key) || !EN.containsKey(key)) {
                throw new IllegalStateException("Missing translation for " + key);
            }
        }
    }
}
