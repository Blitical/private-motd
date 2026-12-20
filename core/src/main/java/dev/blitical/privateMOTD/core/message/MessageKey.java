package dev.blitical.privateMOTD.core.message;

import org.jetbrains.annotations.NotNull;

/**
 * Every configurable message, with its path in messages.yml and the text used when the file leaves it out.
 */
public enum MessageKey {
    PREFIX("prefix", "<dark_gray>[<gradient:#7f5af0:#2cb67d>PrivateMOTD</gradient>]</dark_gray> "),

    COMMAND_NO_PERMISSION("command.no_permission", "<prefix><red>You don't have permission to use this command."),
    COMMAND_UNKNOWN("command.unknown",
            "<prefix><red>Unknown subcommand. Use <white>/<label> help</white> for a list."),
    COMMAND_USAGE("command.usage", "<prefix><red>Usage: <white>/<label> <usage>"),
    COMMAND_HELP_HEADER("command.help.header", "<prefix><gray>Commands:"),
    COMMAND_HELP_ENTRY("command.help.entry",
            "<dark_gray> » </dark_gray><white>/<label> <usage></white> <dark_gray>-</dark_gray> <gray><description>"),
    HELP_DESCRIPTION_HELP("command.help.descriptions.help", "Show this list"),
    HELP_DESCRIPTION_RELOAD("command.help.descriptions.reload", "Reload every config file"),
    HELP_DESCRIPTION_PROFILE("command.help.descriptions.profile", "Show or switch the active profile"),
    HELP_DESCRIPTION_PROFILES("command.help.descriptions.profiles", "List every profile"),
    HELP_DESCRIPTION_STATUS("command.help.descriptions.status", "Show what PrivateMOTD is doing"),

    RELOAD_SUCCESS("reload.success",
            "<prefix><green>Reloaded the configuration. Active profile: <white><profile></white>."),
    RELOAD_FAILED("reload.failed",
            "<prefix><red>Could not reload the configuration, so the current one stays active. "
                    + "The console has the details."),

    PROFILE_CURRENT("profile.current", "<prefix><gray>Active profile: <white><profile></white>"),
    PROFILE_SWITCHED("profile.switched", "<prefix><green>Switched to the <white><profile></white> profile."),
    PROFILE_ALREADY_ACTIVE("profile.already_active",
            "<prefix><yellow>The <white><profile></white> profile is already active."),
    PROFILE_UNKNOWN("profile.unknown", "<prefix><red>There is no profile named <white><profile></white>."),
    PROFILE_LIST("profile.list", "<prefix><gray>Profiles: <profiles>"),
    PROFILE_LIST_ENTRY("profile.list_entry", "<white><profile></white>"),
    PROFILE_LIST_ACTIVE_ENTRY("profile.list_active_entry", "<green><profile> (active)</green>"),
    PROFILE_LIST_SEPARATOR("profile.list_separator", "<dark_gray>, </dark_gray>"),

    STATUS_HEADER("status.header", "<prefix><gray>PrivateMOTD <white><version></white> on <white><platform></white>"),
    STATUS_PROFILE("status.profile", "<dark_gray> » </dark_gray><gray>Active profile: <white><profile></white>"),
    STATUS_STORAGE("status.storage", "<dark_gray> » </dark_gray><gray>Storage: <white><storage></white>");

    private final @NotNull String path;
    private final @NotNull String defaultText;

    MessageKey(@NotNull String path, @NotNull String defaultText) {
        this.path = path;
        this.defaultText = defaultText;
    }

    public @NotNull String path() {
        return path;
    }

    public @NotNull String defaultText() {
        return defaultText;
    }
}
