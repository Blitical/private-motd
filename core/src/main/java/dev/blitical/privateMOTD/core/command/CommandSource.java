package dev.blitical.privateMOTD.core.command;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * Whoever runs a command, on any platform.
 */
public interface CommandSource {

    boolean hasPermission(@NotNull String permission);

    /**
     * @param message the message, which may span several lines
     */
    void sendMessage(@NotNull Component message);
}
