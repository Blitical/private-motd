package dev.blitical.privateMOTD.adapter.netty;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds the server's listening channels without naming any server class: the server object holds a connection
 * listener, which holds a list of the {@link ChannelFuture}s it bound. Field names differ in every version.
 */
final class ServerChannels {

    private ServerChannels() {
    }

    /**
     * @return the listening channels, or {@code null} when none are bound yet or the layout is not recognized
     */
    static @Nullable List<Channel> find(@NotNull Object minecraftServer) {
        for (Field field : instanceFields(minecraftServer.getClass())) {
            if (field.getType().isPrimitive() || field.getType().getName().startsWith("java.")) {
                continue;
            }
            Object candidate = read(field, minecraftServer);
            List<Channel> channels = candidate == null ? null : channelsIn(candidate);
            if (channels != null) {
                return channels;
            }
        }
        return null;
    }

    private static @Nullable List<Channel> channelsIn(@NotNull Object listener) {
        for (Field field : instanceFields(listener.getClass())) {
            if (!List.class.isAssignableFrom(field.getType())) {
                continue;
            }
            Object value = read(field, listener);
            if (!(value instanceof List)) {
                continue;
            }

            List<?> list = (List<?>) value;
            List<Channel> channels = new ArrayList<>();
            synchronized (list) {
                for (Object element : list) {
                    if (!(element instanceof ChannelFuture)) {
                        break;
                    }
                    channels.add(((ChannelFuture) element).channel());
                }
            }
            if (!channels.isEmpty()) {
                return channels;
            }
        }
        return null;
    }

    private static @NotNull List<Field> instanceFields(@NotNull Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    fields.add(field);
                }
            }
        }
        return fields;
    }

    private static @Nullable Object read(@NotNull Field field, @NotNull Object owner) {
        try {
            field.setAccessible(true);
            return field.get(owner);
        } catch (IllegalAccessException | RuntimeException exception) {
            return null;
        }
    }
}
