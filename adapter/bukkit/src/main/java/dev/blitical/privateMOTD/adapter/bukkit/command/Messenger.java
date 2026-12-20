package dev.blitical.privateMOTD.adapter.bukkit.command;

import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.message.MessageKey;
import dev.blitical.privateMOTD.core.message.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Sends messages from messages.yml as {@code §} strings, which every server version accepts.
 */
public final class Messenger {

    private final @NotNull PrivateMotdServices services;

    public Messenger(@NotNull PrivateMotdServices services) {
        this.services = Objects.requireNonNull(services, "services");
    }

    public void send(@NotNull CommandSender receiver, @NotNull MessageKey key, @NotNull TagResolver... placeholders) {
        for (String line : services.messages().format(messages(), key, placeholders)) {
            receiver.sendMessage(line);
        }
    }

    public @NotNull Component component(@NotNull MessageKey key, @NotNull TagResolver... placeholders) {
        return services.messages().component(messages(), key, placeholders);
    }

    public @NotNull TagResolver joined(@NotNull String name, @NotNull List<Component> parts,
            @NotNull MessageKey separator) {
        return services.messages().joined(name, parts, component(separator));
    }

    private @NotNull Messages messages() {
        return services.configuration().configuration().messages();
    }
}
