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

package dev.blitical.privateMOTD.core.command.subcommand;

import dev.blitical.privateMOTD.core.config.settings.trust.TrustSettings;
import dev.blitical.privateMOTD.core.message.MessageKey;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public enum ManualTrustAction {
    TRUST("trust", MessageKey.HELP_DESCRIPTION_TRUST, MessageKey.TRUST_TRUSTED, "trust.players.manual") {
        @Override
        boolean apply(@NotNull PlayerDirectory players, @NotNull UUID playerId) {
            return players.setManuallyTrusted(playerId, true);
        }

        @Override
        boolean settingEnabled(@NotNull TrustSettings trust) {
            return trust.players().manual();
        }
    },
    UNTRUST("untrust", MessageKey.HELP_DESCRIPTION_UNTRUST, MessageKey.TRUST_UNTRUSTED, "trust.players.manual") {
        @Override
        boolean apply(@NotNull PlayerDirectory players, @NotNull UUID playerId) {
            return players.setManuallyTrusted(playerId, false);
        }

        @Override
        boolean settingEnabled(@NotNull TrustSettings trust) {
            return true;
        }
    },
    DENY("deny", MessageKey.HELP_DESCRIPTION_DENY, MessageKey.TRUST_DENIED, "trust.deny.manual") {
        @Override
        boolean apply(@NotNull PlayerDirectory players, @NotNull UUID playerId) {
            return players.setManuallyDenied(playerId, true);
        }

        @Override
        boolean settingEnabled(@NotNull TrustSettings trust) {
            return trust.deny().manual();
        }
    },
    UNDENY("undeny", MessageKey.HELP_DESCRIPTION_UNDENY, MessageKey.TRUST_UNDENIED, "trust.deny.manual") {
        @Override
        boolean apply(@NotNull PlayerDirectory players, @NotNull UUID playerId) {
            return players.setManuallyDenied(playerId, false);
        }

        @Override
        boolean settingEnabled(@NotNull TrustSettings trust) {
            return true;
        }
    };

    private final @NotNull String command;
    private final @NotNull MessageKey description;
    private final @NotNull MessageKey success;
    private final @NotNull String setting;

    ManualTrustAction(@NotNull String command, @NotNull MessageKey description, @NotNull MessageKey success,
            @NotNull String setting) {
        this.command = command;
        this.description = description;
        this.success = success;
        this.setting = setting;
    }

    /**
     * @return whether the player is known and the change applied
     */
    abstract boolean apply(@NotNull PlayerDirectory players, @NotNull UUID playerId);

    /**
     * @return whether the change has any effect with the current config
     */
    abstract boolean settingEnabled(@NotNull TrustSettings trust);

    @NotNull String command() {
        return command;
    }

    @NotNull MessageKey description() {
        return description;
    }

    @NotNull MessageKey success() {
        return success;
    }

    @NotNull String setting() {
        return setting;
    }
}
