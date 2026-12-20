package dev.blitical.privateMOTD.core.trust;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds the latest {@link AccessLists}, published by the adapter and read from any thread.
 */
public final class ServerAccess {

    private final @NotNull AtomicReference<AccessLists> current = new AtomicReference<>(AccessLists.EMPTY);

    public @NotNull AccessLists current() {
        return current.get();
    }

    public void update(@NotNull AccessLists accessLists) {
        current.set(Objects.requireNonNull(accessLists, "accessLists"));
    }
}
