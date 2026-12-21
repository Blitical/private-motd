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
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Sits on the server's listening channels and puts a {@link ConnectionHandler} in front of every new connection,
 * before the server adds its own handlers behind it.
 */
@ChannelHandler.Sharable
final class AcceptHandler extends ChannelInboundHandlerAdapter {

    private final @NotNull NetworkLayer layer;

    AcceptHandler(@NotNull NetworkLayer layer) {
        this.layer = Objects.requireNonNull(layer, "layer");
    }

    @Override
    public void channelRead(@NotNull ChannelHandlerContext context, @NotNull Object message) {
        if (message instanceof Channel && layer.active()) {
            try {
                ((Channel) message).pipeline().addFirst(NetworkLayer.CONNECTION_HANDLER, new ConnectionHandler(layer));
            } catch (RuntimeException exception) {
                // Never stop the server from accepting connections; this one is just not filtered.
            }
        }
        context.fireChannelRead(message);
    }
}
