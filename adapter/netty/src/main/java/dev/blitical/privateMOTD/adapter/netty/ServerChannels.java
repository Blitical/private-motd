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

package dev.blitical.privateMOTD.adapter.netty;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ServerChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Finds the listening channels without naming any server class, since field names differ in every version. The
 * server object holds a connection listener, which keeps what it bound in a list of {@link ChannelFuture}s
 * (Bukkit servers) or a multimap of endpoints that each hold a channel (Velocity).
 */
final class ServerChannels {

    private static final int MAX_LISTENERS = 32;

    private ServerChannels() {
    }

    /**
     * @return the listening channels, or {@code null} when none are bound yet or the layout is not recognized
     */
    static @Nullable List<Channel> find(@NotNull Object server) {
        for (Field field : instanceFields(server.getClass())) {
            if (field.getType().isPrimitive() || field.getType().getName().startsWith("java.")) {
                continue;
            }
            Object candidate = read(field, server);
            List<Channel> channels = candidate == null ? null : channelsIn(candidate);
            if (channels != null) {
                return channels;
            }
        }
        return null;
    }

    private static @Nullable List<Channel> channelsIn(@NotNull Object listener) {
        for (Field field : instanceFields(listener.getClass())) {
            Object value = read(field, listener);
            Collection<?> elements = value == null ? null : elements(value);
            if (elements == null) {
                continue;
            }

            List<Channel> channels = new ArrayList<>();
            synchronized (value) {
                int examined = 0;
                for (Object element : elements) {
                    // Velocity lists its query listener among the others, so one mismatch does not end the search.
                    Channel channel = serverChannel(element);
                    if (channel != null) {
                        channels.add(channel);
                    }
                    if (++examined == MAX_LISTENERS) {
                        break;
                    }
                }
            }
            if (!channels.isEmpty()) {
                return channels;
            }
        }
        return null;
    }

    /**
     * Reads lists, maps and multimaps alike; Velocity keeps its endpoints in a Guava multimap.
     */
    private static @Nullable Collection<?> elements(@NotNull Object container) {
        if (container instanceof Collection) {
            return (Collection<?>) container;
        }
        if (container instanceof Map) {
            return ((Map<?, ?>) container).values();
        }
        if (container.getClass().getName().startsWith("java.")) {
            return null;
        }
        try {
            Method values = container.getClass().getMethod("values");
            if (!Collection.class.isAssignableFrom(values.getReturnType())) {
                return null;
            }
            values.setAccessible(true);
            return (Collection<?>) values.invoke(container);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    private static @Nullable Channel serverChannel(@Nullable Object element) {
        if (element instanceof ChannelFuture) {
            Channel channel = ((ChannelFuture) element).channel();
            return channel instanceof ServerChannel ? channel : null;
        }
        if (element instanceof ServerChannel) {
            return (Channel) element;
        }
        if (element == null || element.getClass().getName().startsWith("java.")) {
            return null;
        }
        for (Field field : instanceFields(element.getClass())) {
            if (Channel.class.isAssignableFrom(field.getType())) {
                Object channel = read(field, element);
                return channel instanceof ServerChannel ? (Channel) channel : null;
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
