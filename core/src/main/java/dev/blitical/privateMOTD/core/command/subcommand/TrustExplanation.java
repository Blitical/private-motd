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

import dev.blitical.privateMOTD.core.command.Messenger;
import dev.blitical.privateMOTD.core.message.MessageKey;
import dev.blitical.privateMOTD.core.trust.PlayerTrust;
import dev.blitical.privateMOTD.core.trust.PlayerTrustReason;
import dev.blitical.privateMOTD.core.trust.TrustDecision;
import dev.blitical.privateMOTD.core.trust.TrustReason;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Turns trust decisions into the {@code <result>} and {@code <reason>} placeholders of the check messages.
 */
final class TrustExplanation {

    private static final Map<TrustReason, MessageKey> REASONS = new EnumMap<>(TrustReason.class);
    private static final Map<PlayerTrustReason, MessageKey> PLAYER_REASONS = new EnumMap<>(PlayerTrustReason.class);

    static {
        REASONS.put(TrustReason.DENIED_ADDRESS, MessageKey.CHECK_REASON_DENIED_ADDRESS);
        REASONS.put(TrustReason.BANNED_ADDRESS, MessageKey.CHECK_REASON_BANNED_ADDRESS);
        REASONS.put(TrustReason.TRUSTED_ADDRESS, MessageKey.CHECK_REASON_TRUSTED_ADDRESS);
        REASONS.put(TrustReason.TRUSTED_HOSTNAME, MessageKey.CHECK_REASON_TRUSTED_HOSTNAME);
        REASONS.put(TrustReason.UNKNOWN_ADDRESS, MessageKey.CHECK_REASON_UNKNOWN_ADDRESS);
        REASONS.put(TrustReason.SHARED_ADDRESS, MessageKey.CHECK_REASON_SHARED_ADDRESS);
        REASONS.put(TrustReason.TRUSTED_PLAYER, MessageKey.CHECK_REASON_TRUSTED_PLAYER);
        REASONS.put(TrustReason.UNTRUSTED_PLAYER, MessageKey.CHECK_REASON_UNTRUSTED_PLAYER);

        PLAYER_REASONS.put(PlayerTrustReason.DENIED_BANNED, MessageKey.PLAYER_REASON_DENIED_BANNED);
        PLAYER_REASONS.put(PlayerTrustReason.DENIED_MANUALLY, MessageKey.PLAYER_REASON_DENIED_MANUALLY);
        PLAYER_REASONS.put(PlayerTrustReason.WHITELISTED, MessageKey.PLAYER_REASON_WHITELISTED);
        PLAYER_REASONS.put(PlayerTrustReason.OPERATOR, MessageKey.PLAYER_REASON_OPERATOR);
        PLAYER_REASONS.put(PlayerTrustReason.PERMISSION, MessageKey.PLAYER_REASON_PERMISSION);
        PLAYER_REASONS.put(PlayerTrustReason.MANUALLY_TRUSTED, MessageKey.PLAYER_REASON_MANUALLY_TRUSTED);
        PLAYER_REASONS.put(PlayerTrustReason.JOINED, MessageKey.PLAYER_REASON_JOINED);
        PLAYER_REASONS.put(PlayerTrustReason.NOT_ENOUGH_PLAYTIME, MessageKey.PLAYER_REASON_NOT_ENOUGH_PLAYTIME);
        PLAYER_REASONS.put(PlayerTrustReason.NO_RULE, MessageKey.PLAYER_REASON_NO_RULE);
    }

    private TrustExplanation() {
    }

    static @NotNull TagResolver of(@NotNull Messenger messenger, @NotNull TrustDecision decision) {
        PlayerTrust player = decision.player();
        Component playerReason = player == null ? Component.empty() : playerReason(messenger, player.reason());
        Component reason = messenger.component(REASONS.get(decision.reason()),
                Placeholder.unparsed("detail", decision.detail()),
                Placeholder.component("player_reason", playerReason));
        return TagResolver.resolver(result(messenger, decision.trusted()), Placeholder.component("reason", reason));
    }

    static @NotNull TagResolver of(@NotNull Messenger messenger, @NotNull PlayerTrust player) {
        return TagResolver.resolver(result(messenger, player.trusted()),
                Placeholder.component("reason", playerReason(messenger, player.reason())));
    }

    static @NotNull String age(long millis) {
        long minutes = TimeUnit.MILLISECONDS.toMinutes(Math.max(0, millis));
        long days = minutes / (24 * 60);
        long hours = minutes / 60 % 24;
        if (days > 0) {
            return days + "d " + hours + 'h';
        }
        if (hours > 0) {
            return hours + "h " + minutes % 60 + 'm';
        }
        return minutes + "m";
    }

    private static @NotNull TagResolver result(@NotNull Messenger messenger, boolean trusted) {
        MessageKey key = trusted ? MessageKey.CHECK_TRUSTED : MessageKey.CHECK_UNTRUSTED;
        return Placeholder.component("result", messenger.component(key));
    }

    private static @NotNull Component playerReason(@NotNull Messenger messenger, @NotNull PlayerTrustReason reason) {
        return messenger.component(PLAYER_REASONS.get(reason));
    }
}
