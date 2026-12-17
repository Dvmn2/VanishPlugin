package net.dvmn2.vanishplugin;

import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/** Immutable snapshot of config.yml. */
public record VanishSettings(
        String language,
        boolean fakeMessagesEnabled,
        boolean indicatorEnabled,
        boolean muteCommandFeedback,
        boolean vanishedChatCommandsEnabled,
        Set<String> guardedCommands
) {

    private static final String ROOT = "settings.";
    private static final Set<String> LANGUAGES = Set.of("ru", "en", "auto");

    public static VanishSettings parse(ConfigurationSection config, Logger log) {
        String language = config.getString(ROOT + "language", "auto").toLowerCase(Locale.ROOT);
        if (!LANGUAGES.contains(language)) {
            log.warning("settings.language must be ru, en or auto, got " + language + "; using auto");
            language = "auto";
        }
        List<String> commands = config.getStringList(ROOT + "guarded-commands");
        return new VanishSettings(
                language,
                config.getBoolean(ROOT + "fake-messages-enabled", true),
                config.getBoolean(ROOT + "indicator-enabled", true),
                config.getBoolean(ROOT + "mute-command-feedback", true),
                config.getBoolean(ROOT + "vanished-chat-commands-enabled", false),
                commands.stream()
                        .map(command -> command.toLowerCase(Locale.ROOT))
                        .collect(Collectors.toUnmodifiableSet()));
    }
}
