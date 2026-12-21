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

package dev.blitical.privateMOTD.core.ping;

import dev.blitical.privateMOTD.core.condition.ConditionContext;
import dev.blitical.privateMOTD.core.condition.ProfileSchedule;
import dev.blitical.privateMOTD.core.config.Configuration;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.profile.AudienceResponse;
import dev.blitical.privateMOTD.core.config.profile.MotdEntry;
import dev.blitical.privateMOTD.core.config.profile.PingMode;
import dev.blitical.privateMOTD.core.config.profile.PlayerCountMode;
import dev.blitical.privateMOTD.core.config.profile.Profile;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import dev.blitical.privateMOTD.core.trust.TrustDecision;
import dev.blitical.privateMOTD.core.trust.TrustEvaluator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Turns a ping into a response from the profile in effect. Safe to call from any thread, including network threads.
 */
public final class PingPlanner {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull TrustEvaluator trust;
    private final @NotNull ProfileSchedule schedule;
    private final @NotNull TextCache texts;

    public PingPlanner(@NotNull ConfigurationManager configuration, @NotNull TrustEvaluator trust,
            @NotNull ProfileSchedule schedule, @NotNull TextRenderer renderer) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.schedule = Objects.requireNonNull(schedule, "schedule");
        this.texts = new TextCache(Objects.requireNonNull(renderer, "renderer"));
    }

    /**
     * @return whether the profile in effect leaves pings from this client unanswered
     */
    public boolean ignores(@NotNull InetAddress address, @Nullable String hostname) {
        TrustDecision decision = trust.evaluate(address, hostname);
        return audienceFor(decision, schedule.context()).ping() == PingMode.IGNORE;
    }

    /**
     * @param canIgnore whether the caller can leave a ping unanswered; when it cannot, ignored pings get the
     *         audience's answer instead
     */
    public @NotNull PingResponse plan(@NotNull PingRequest request, boolean canIgnore) {
        TrustDecision decision = trust.evaluate(request.address(), request.hostname());
        ConditionContext context = schedule.context(request.onlinePlayers());
        AudienceResponse audience = audienceFor(decision, context);
        if (canIgnore && audience.ping() == PingMode.IGNORE) {
            return PingResponse.ignore(decision);
        }

        Configuration owner = configuration.configuration();
        TagResolver placeholders = PingPlaceholders.of(request);
        MotdEntry entry = pick(audience.motd(), context);
        Component motd = entry == null ? null : texts.parse(owner, entry.text(), placeholders);
        String versionText = audience.version().text();
        Component version = versionText == null ? null : texts.parse(owner, versionText, placeholders);

        return PingResponse.answer(decision, motd, audience.players().count() == PlayerCountMode.HIDDEN,
                hover(owner, audience.players().hover(), placeholders), version);
    }

    private @NotNull AudienceResponse audienceFor(@NotNull TrustDecision decision,
            @NotNull ConditionContext context) {
        Profile profile = schedule.current(context);
        return decision.trusted() ? profile.trusted() : profile.untrusted();
    }

    private @Nullable List<Component> hover(@NotNull Configuration owner, @Nullable List<String> lines,
            @NotNull TagResolver placeholders) {
        if (lines == null) {
            return null;
        }

        List<Component> hover = new ArrayList<>(lines.size());
        for (String line : lines) {
            hover.add(texts.parse(owner, line, placeholders));
        }
        return hover;
    }

    /**
     * @return a random entry among those whose conditions match, by weight, or {@code null} when none match
     */
    private static @Nullable MotdEntry pick(@Nullable List<MotdEntry> entries, @NotNull ConditionContext context) {
        if (entries == null) {
            return null;
        }

        long totalWeight = 0;
        MotdEntry onlyMatch = null;
        int matches = 0;
        for (MotdEntry entry : entries) {
            if (entry.appliesTo(context)) {
                totalWeight += entry.weight();
                onlyMatch = entry;
                matches++;
            }
        }
        if (matches <= 1) {
            return onlyMatch;
        }

        long roll = ThreadLocalRandom.current().nextLong(totalWeight);
        for (MotdEntry entry : entries) {
            if (entry.appliesTo(context)) {
                roll -= entry.weight();
                if (roll < 0) {
                    return entry;
                }
            }
        }
        return onlyMatch;
    }
}
