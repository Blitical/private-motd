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

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.blitical.privateMOTD.adapter.netty.protocol.MalformedPacketException;
import dev.blitical.privateMOTD.adapter.netty.protocol.ProtocolBuffers;
import dev.blitical.privateMOTD.core.ping.ConnectionInfo;
import dev.blitical.privateMOTD.core.ping.PingPlanner;
import dev.blitical.privateMOTD.core.ping.PingRequest;
import dev.blitical.privateMOTD.core.ping.PingResponse;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Edits the status response the server sends, for servers whose API cannot set hover lines, version text or a
 * hidden player count. Uses the server's own Gson, which every version bundles.
 */
final class StatusRewriter {

    private static final int STATUS_RESPONSE_ID = 0x00;
    private static final int MAX_STATUS_CHARS = 32767;
    private static final int FIRST_HEX_COLOR_PROTOCOL = 735;
    private static final int INCOMPATIBLE_PROTOCOL = -1;
    private static final String HOVER_LINE_ID = "00000000-0000-0000-0000-000000000000";
    private static final Gson GSON = new Gson();

    private final @NotNull PingPlanner planner;
    private final @NotNull TextRenderer renderer;

    StatusRewriter(@NotNull PingPlanner planner, @NotNull TextRenderer renderer) {
        this.planner = Objects.requireNonNull(planner, "planner");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    /**
     * @param frame one outgoing packet, length prefix included
     * @return the rewritten packet, or {@code null} to send {@code frame} unchanged
     */
    @Nullable ByteBuf rewrite(@NotNull ByteBufAllocator allocator, @NotNull ByteBuf frame,
            @NotNull InetAddress address, @NotNull ConnectionInfo info) {
        PingResponse planned = info.response();
        if (planned != null && !planned.changesMoreThanMotd()) {
            return null;
        }

        JsonObject status;
        try {
            ByteBuf packet = ProtocolBuffers.readFrame(frame.duplicate(), Integer.MAX_VALUE);
            if (packet == null || ProtocolBuffers.readVarInt(packet) != STATUS_RESPONSE_ID) {
                return null;
            }
            JsonElement parsed = GSON.fromJson(ProtocolBuffers.readString(packet, MAX_STATUS_CHARS), JsonElement.class);
            if (parsed == null || !parsed.isJsonObject()) {
                return null;
            }
            status = parsed.getAsJsonObject();
        } catch (MalformedPacketException | JsonParseException | IllegalStateException exception) {
            return null;
        }

        JsonObject players = status.has("players") && status.get("players").isJsonObject()
                ? status.getAsJsonObject("players")
                : null;
        PingResponse response = planned == null ? plan(address, info, players) : planned;
        boolean hexColors = info.protocolVersion() >= FIRST_HEX_COLOR_PROTOCOL;
        boolean changed = applyPlayers(status, players, response, hexColors);

        Component version = response.version();
        if (version != null) {
            JsonObject versionObject = new JsonObject();
            versionObject.addProperty("name", renderer.legacy(version, hexColors));
            versionObject.addProperty("protocol", INCOMPATIBLE_PROTOCOL);
            status.add("version", versionObject);
            changed = true;
        }
        return changed ? encode(allocator, status.toString()) : null;
    }

    /**
     * Plans the response of servers that answer without firing the ping event.
     */
    private @NotNull PingResponse plan(@NotNull InetAddress address, @NotNull ConnectionInfo info,
            @Nullable JsonObject players) {
        return planner.plan(new PingRequest(address, info, intOrZero(players, "online"), intOrZero(players, "max")),
                false);
    }

    private boolean applyPlayers(@NotNull JsonObject status, @Nullable JsonObject players,
            @NotNull PingResponse response, boolean hexColors) {
        if (response.playersHidden()) {
            return status.remove("players") != null;
        }

        List<Component> hover = response.hover();
        if (hover == null || players == null) {
            return false;
        }
        JsonArray sample = new JsonArray();
        for (Component line : hover) {
            JsonObject entry = new JsonObject();
            entry.addProperty("name", renderer.legacy(line, hexColors));
            entry.addProperty("id", HOVER_LINE_ID);
            sample.add(entry);
        }
        players.add("sample", sample);
        return true;
    }

    private static int intOrZero(@Nullable JsonObject object, @NotNull String key) {
        if (object == null || !object.has(key)) {
            return 0;
        }
        try {
            return object.get(key).getAsInt();
        } catch (RuntimeException exception) {
            return 0;
        }
    }

    private static @NotNull ByteBuf encode(@NotNull ByteBufAllocator allocator, @NotNull String json) {
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        int bodyLength = ProtocolBuffers.varIntSize(STATUS_RESPONSE_ID) + ProtocolBuffers.varIntSize(text.length)
                + text.length;

        ByteBuf out = allocator.buffer(ProtocolBuffers.varIntSize(bodyLength) + bodyLength);
        ProtocolBuffers.writeVarInt(out, bodyLength);
        ProtocolBuffers.writeVarInt(out, STATUS_RESPONSE_ID);
        ProtocolBuffers.writeVarInt(out, text.length);
        out.writeBytes(text);
        return out;
    }
}
