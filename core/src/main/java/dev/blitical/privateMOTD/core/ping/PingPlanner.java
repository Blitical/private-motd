package dev.blitical.privateMOTD.core.ping;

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
 * Turns a ping into a response from the active profile. Safe to call from any thread, including network threads.
 */
public final class PingPlanner {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull TrustEvaluator trust;
    private final @NotNull TextCache texts;

    public PingPlanner(@NotNull ConfigurationManager configuration, @NotNull TrustEvaluator trust,
            @NotNull TextRenderer renderer) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.texts = new TextCache(Objects.requireNonNull(renderer, "renderer"));
    }

    /**
     * @return whether the active profile leaves pings from this client unanswered
     */
    public boolean ignores(@NotNull InetAddress address, @Nullable String hostname) {
        return audienceFor(trust.evaluate(address, hostname)).ping() == PingMode.IGNORE;
    }

    /**
     * @param canIgnore whether the caller can leave a ping unanswered; when it cannot, ignored pings get the
     *         audience's answer instead
     */
    public @NotNull PingResponse plan(@NotNull PingRequest request, boolean canIgnore) {
        TrustDecision decision = trust.evaluate(request.address(), request.hostname());
        AudienceResponse audience = audienceFor(decision);
        if (canIgnore && audience.ping() == PingMode.IGNORE) {
            return PingResponse.ignore(decision);
        }

        Configuration owner = configuration.configuration();
        TagResolver placeholders = PingPlaceholders.of(request);
        MotdEntry entry = pick(audience.motd());
        Component motd = entry == null ? null : texts.parse(owner, entry.text(), placeholders);
        String versionText = audience.version().text();
        Component version = versionText == null ? null : texts.parse(owner, versionText, placeholders);

        return PingResponse.answer(decision, motd, audience.players().count() == PlayerCountMode.HIDDEN,
                hover(owner, audience.players().hover(), placeholders), version);
    }

    private @NotNull AudienceResponse audienceFor(@NotNull TrustDecision decision) {
        Profile profile = configuration.activeProfile();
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

    private static @Nullable MotdEntry pick(@Nullable List<MotdEntry> entries) {
        if (entries == null) {
            return null;
        }
        if (entries.size() == 1) {
            return entries.get(0);
        }

        long totalWeight = 0;
        for (MotdEntry entry : entries) {
            totalWeight += entry.weight();
        }
        long roll = ThreadLocalRandom.current().nextLong(totalWeight);
        for (MotdEntry entry : entries) {
            roll -= entry.weight();
            if (roll < 0) {
                return entry;
            }
        }
        return entries.get(entries.size() - 1);
    }
}
