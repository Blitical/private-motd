/*
 * Copyright (c) 2026 Blitical
 * Licensed under the MIT License
 *
 * This file is part of PrivateMOTD:
 * https://github.com/Blitical/private-motd
 *
 * License details can be found at:
 * https://github.com/Blitical/private-motd/blob/HEAD/LICENSE
 */

package dev.blitical.privateMOTD.core.message;

import org.jetbrains.annotations.NotNull;

/**
 * Every configurable message, with its path in messages.yml and the text used when the file leaves it out.
 */
public enum MessageKey {
    PREFIX("prefix", "<dark_gray>[<gradient:#7f5af0:#2cb67d>PrivateMOTD</gradient>]</dark_gray> "),

    COMMAND_CREDITS("command.credits", "\n"
            + "<bold><gradient:#7f5af0:#2cb67d>PrivateMOTD</gradient></bold>\n"
            + "<gray>Customize your Minecraft MOTD and hide it from strangers\n"
            + "\n"
            + "<yellow>⭐</yellow> <white>GitHub: <#2cb67d><click:open_url:'https://github.com/Blitical/private-motd'>"
            + "https://github.com/Blitical/private-motd</click>\n"),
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
    HELP_DESCRIPTION_TRUST("command.help.descriptions.trust", "Trust a player who has joined before"),
    HELP_DESCRIPTION_UNTRUST("command.help.descriptions.untrust", "Stop trusting a player manually"),
    HELP_DESCRIPTION_DENY("command.help.descriptions.deny", "Never trust a player or their addresses"),
    HELP_DESCRIPTION_UNDENY("command.help.descriptions.undeny", "Remove a player's manual denial"),
    HELP_DESCRIPTION_CHECK("command.help.descriptions.check", "Explain whether a player or address is trusted"),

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
    PROFILE_SCHEDULED("profile.scheduled",
            "<prefix><yellow>The <white><scheduled></white> profile is scheduled right now, so it is in effect until "
                    + "its schedule ends."),
    PROFILE_LIST("profile.list", "<prefix><gray>Profiles: <profiles>"),
    PROFILE_LIST_ENTRY("profile.list_entry", "<white><profile></white>"),
    PROFILE_LIST_ACTIVE_ENTRY("profile.list_active_entry", "<green><profile> (active)</green>"),
    PROFILE_LIST_SEPARATOR("profile.list_separator", "<dark_gray>, </dark_gray>"),

    STATUS_HEADER("status.header", "<prefix><gray>PrivateMOTD <white><version></white> on <white><platform></white>"),
    STATUS_PROFILE("status.profile", "<dark_gray> » </dark_gray><gray>Active profile: <white><profile></white>"),
    STATUS_SCHEDULED_PROFILE("status.scheduled_profile",
            "<dark_gray> » </dark_gray><gray>Scheduled profile in effect: <white><scheduled></white>"),
    STATUS_STORAGE("status.storage", "<dark_gray> » </dark_gray><gray>Storage: <white><storage></white>"),
    STATUS_RECORDS("status.records", "<dark_gray> » </dark_gray><gray>Known players: <white><players></white>, "
            + "known addresses: <white><addresses></white>"),

    TRUST_UNKNOWN_PLAYER("trust.unknown_player",
            "<prefix><red><white><player></white> has never joined, so there is no record of them."),
    TRUST_TRUSTED("trust.trusted", "<prefix><green><white><player></white> is now trusted manually."),
    TRUST_UNTRUSTED("trust.untrusted", "<prefix><green><white><player></white> is no longer trusted manually."),
    TRUST_DENIED("trust.denied", "<prefix><green><white><player></white> is now denied, along with their addresses."),
    TRUST_UNDENIED("trust.undenied", "<prefix><green><white><player></white> is no longer denied."),
    TRUST_SETTING_DISABLED("trust.setting_disabled",
            "<prefix><yellow>Note: <white><setting></white> is off in config.yml, so this has no effect until it is "
                    + "turned on."),

    CHECK_ADDRESS("check.address", "<prefix><gray><white><address></white> is <result> <dark_gray>(<reason>)"),
    CHECK_INVALID_ADDRESS("check.invalid_address", "<prefix><red><white><input></white> is not an IP address."),
    CHECK_PLAYER("check.player", "<prefix><gray><white><player></white> is <result> <dark_gray>(<reason>)"),
    CHECK_PLAYER_ADDRESS("check.player_address",
            "<dark_gray> » </dark_gray><white><address></white> <gray>last joined from <white><age></white> ago"),
    CHECK_NO_ADDRESSES("check.no_addresses", "<dark_gray> » </dark_gray><gray>No known addresses."),
    CHECK_TRUSTED("check.trusted", "<green>trusted</green>"),
    CHECK_UNTRUSTED("check.untrusted", "<red>not trusted</red>"),
    CHECK_REASON_DENIED_ADDRESS("check.reasons.denied_address", "listed in deny.addresses as <detail>"),
    CHECK_REASON_BANNED_ADDRESS("check.reasons.banned_address", "the address is banned"),
    CHECK_REASON_TRUSTED_ADDRESS("check.reasons.trusted_address", "listed in trust.addresses as <detail>"),
    CHECK_REASON_TRUSTED_HOSTNAME("check.reasons.trusted_hostname", "connected through <detail>"),
    CHECK_REASON_UNKNOWN_ADDRESS("check.reasons.unknown_address", "no player has joined from it recently"),
    CHECK_REASON_SHARED_ADDRESS("check.reasons.shared_address", "<detail> players share it"),
    CHECK_REASON_TRUSTED_PLAYER("check.reasons.trusted_player", "<detail> joined from it: <player_reason>"),
    CHECK_REASON_UNTRUSTED_PLAYER("check.reasons.untrusted_player", "<detail> joined from it: <player_reason>"),
    PLAYER_REASON_DENIED_BANNED("check.player_reasons.denied_banned", "banned"),
    PLAYER_REASON_DENIED_MANUALLY("check.player_reasons.denied_manually", "denied manually"),
    PLAYER_REASON_WHITELISTED("check.player_reasons.whitelisted", "whitelisted"),
    PLAYER_REASON_OPERATOR("check.player_reasons.operator", "an operator"),
    PLAYER_REASON_PERMISSION("check.player_reasons.permission", "has the privatemotd.trusted permission"),
    PLAYER_REASON_MANUALLY_TRUSTED("check.player_reasons.manually_trusted", "trusted manually"),
    PLAYER_REASON_JOINED("check.player_reasons.joined", "has joined before"),
    PLAYER_REASON_NOT_ENOUGH_PLAYTIME("check.player_reasons.not_enough_playtime", "not enough playtime yet"),
    PLAYER_REASON_NO_RULE("check.player_reasons.no_rule", "no trust rule matches");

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
