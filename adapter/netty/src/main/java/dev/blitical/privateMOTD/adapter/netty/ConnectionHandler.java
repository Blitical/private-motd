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

import dev.blitical.privateMOTD.adapter.netty.protocol.Handshake;
import dev.blitical.privateMOTD.adapter.netty.protocol.LoginStart;
import dev.blitical.privateMOTD.adapter.netty.protocol.MalformedPacketException;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.config.settings.IgnoredConnectionSettings;
import dev.blitical.privateMOTD.core.login.LoginFilter;
import dev.blitical.privateMOTD.core.login.LoginRequest;
import dev.blitical.privateMOTD.core.login.LoginVerdict;
import dev.blitical.privateMOTD.core.login.UsernameLookup;
import dev.blitical.privateMOTD.core.ping.ConnectionInfo;
import dev.blitical.privateMOTD.core.ping.Hostnames;
import dev.blitical.privateMOTD.core.ping.PingDecision;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.util.ReferenceCountUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Objects;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Reads the start of one connection before the server does and decides what happens to it. Every method runs on
 * the connection's event loop, so no state here needs synchronization.
 */
final class ConnectionHandler extends ChannelDuplexHandler {

    private static final int LEGACY_PING = 0xFE;
    private static final int LEGACY_PING_PAYLOAD = 0x01;
    private static final int HANDSHAKE_PACKET_ID = 0x00;
    private static final int MAX_BUFFERED_BYTES = 128 * 1024;

    private enum State {
        HANDSHAKE,
        STATUS,
        USERNAME_LOOKUP,
        IGNORED
    }

    private final @NotNull NetworkLayer layer;
    private @NotNull State state = State.HANDSHAKE;
    private @Nullable ByteBuf buffered;
    private @Nullable InetAddress address;
    private @Nullable ConnectionInfo info;
    private @Nullable IgnoredConnections.Slot slot;

    ConnectionHandler(@NotNull NetworkLayer layer) {
        this.layer = Objects.requireNonNull(layer, "layer");
    }

    @Override
    public void channelRead(@NotNull ChannelHandlerContext context, @NotNull Object message) {
        if (state == State.IGNORED) {
            ReferenceCountUtil.release(message);
            return;
        }
        ConnectionInfo currentInfo = info;
        if (state == State.STATUS && currentInfo != null) {
            layer.services().connections().run(currentInfo, () -> context.fireChannelRead(message));
            return;
        }
        if (!(message instanceof ByteBuf) || !layer.active()) {
            passThrough(context, message);
            return;
        }

        ByteBuf incoming = (ByteBuf) message;
        ByteBuf buffer = buffered;
        if (buffer == null) {
            buffer = context.alloc().buffer(incoming.readableBytes());
            buffered = buffer;
        }
        buffer.writeBytes(incoming);
        incoming.release();
        if (state == State.HANDSHAKE) {
            inspect(context, buffer);
        }
    }

    @Override
    public void write(@NotNull ChannelHandlerContext context, @NotNull Object message,
            @NotNull ChannelPromise promise) {
        if (state == State.IGNORED) {
            ReferenceCountUtil.release(message);
            promise.setSuccess();
            return;
        }

        StatusRewriter rewriter = layer.statusRewriter();
        InetAddress currentAddress = address;
        ConnectionInfo currentInfo = info;
        if (state == State.STATUS && rewriter != null && currentAddress != null && currentInfo != null
                && message instanceof ByteBuf) {
            ByteBuf rewritten = rewriter.rewrite(context.alloc(), (ByteBuf) message, currentAddress, currentInfo);
            if (rewritten != null) {
                ReferenceCountUtil.release(message);
                context.write(rewritten, promise);
                return;
            }
        }
        context.write(message, promise);
    }

    @Override
    public void channelInactive(@NotNull ChannelHandlerContext context) throws Exception {
        releaseBuffer();
        releaseSlot();
        super.channelInactive(context);
    }

    @Override
    public void handlerRemoved(@NotNull ChannelHandlerContext context) {
        releaseBuffer();
        releaseSlot();
    }

    private void inspect(@NotNull ChannelHandlerContext context, @NotNull ByteBuf buffer) {
        InetAddress remoteAddress = remoteAddress(context);
        if (remoteAddress == null) {
            passThroughBuffered(context);
            return;
        }
        address = remoteAddress;

        if (!buffer.isReadable()) {
            return;
        }
        if (isLegacyPing(buffer)) {
            if (layer.services().pings().decide(remoteAddress, null).ignored()) {
                ignore(context, remoteAddress);
            } else {
                passThroughBuffered(context);
            }
            return;
        }

        Handshake handshake;
        try {
            handshake = Handshake.peek(buffer);
        } catch (MalformedPacketException exception) {
            handleUnreadable(context, remoteAddress);
            return;
        }
        if (handshake == null) {
            if (buffer.readableBytes() > MAX_BUFFERED_BYTES) {
                handleUnreadable(context, remoteAddress);
            }
            return;
        }

        String hostname = Hostnames.normalize(handshake.hostname());
        if (handshake.nextState() == Handshake.LOGIN || handshake.nextState() == Handshake.TRANSFER) {
            inspectLogin(context, buffer, handshake, remoteAddress, hostname);
            return;
        }
        if (handshake.nextState() != Handshake.STATUS) {
            handleUnreadable(context, remoteAddress);
            return;
        }
        PingDecision decision = layer.services().pings().decide(remoteAddress, hostname);
        if (decision.ignored()) {
            ignore(context, remoteAddress);
            return;
        }

        ConnectionInfo handshakeInfo = new ConnectionInfo(hostname, handshake.protocolVersion(), decision);
        info = handshakeInfo;
        state = State.STATUS;
        ByteBuf handshakeBytes = buffered;
        buffered = null;
        layer.services().connections().run(handshakeInfo, () -> context.fireChannelRead(handshakeBytes));
    }

    private void inspectLogin(@NotNull ChannelHandlerContext context, @NotNull ByteBuf buffer,
            @NotNull Handshake handshake, @NotNull InetAddress remoteAddress, @Nullable String hostname) {
        LoginFilter logins = layer.services().logins();
        if (!logins.active()) {
            passThroughBuffered(context);
            return;
        }

        LoginStart login;
        try {
            login = LoginStart.peek(buffer, handshake.length(), handshake.protocolVersion());
        } catch (MalformedPacketException exception) {
            ignore(context, remoteAddress);
            return;
        }
        if (login == null) {
            if (buffer.readableBytes() > MAX_BUFFERED_BYTES) {
                ignore(context, remoteAddress);
            }
            return;
        }

        LoginRequest request = new LoginRequest(remoteAddress, hostname, login.name(), login.playerId());
        switch (logins.decide(request)) {
            case ALLOW:
                passThroughBuffered(context);
                break;
            case LOOKUP:
                awaitUsernameLookup(context, logins, remoteAddress, login.name());
                break;
            default:
                ignore(context, remoteAddress);
                break;
        }
    }

    /**
     * Handles data that is not a handshake. Servers may still make sense of it, such as by skipping an empty packet
     * before a valid handshake, or answer with an error that gives them away, so only trusted addresses get through.
     */
    private void handleUnreadable(@NotNull ChannelHandlerContext context, @NotNull InetAddress remoteAddress) {
        PrivateMotdServices services = layer.services();
        boolean ignored = services.pings().decide(remoteAddress, null).ignored()
                || (services.logins().active() && !services.trust().evaluate(remoteAddress, null).trusted());
        if (ignored) {
            ignore(context, remoteAddress);
        } else {
            passThroughBuffered(context);
        }
    }

    /**
     * Pauses the connection while the owner of the username is looked up, then lets it through or ignores it. It
     * counts as ignored meanwhile, so strangers cannot pile up connections that wait.
     */
    private void awaitUsernameLookup(@NotNull ChannelHandlerContext context, @NotNull LoginFilter logins,
            @NotNull InetAddress remoteAddress, @NotNull String name) {
        if (!acquireSlot(context, remoteAddress)) {
            return;
        }
        state = State.USERNAME_LOOKUP;
        context.channel().config().setAutoRead(false);
        Future<?> deadline = context.executor().schedule(() -> {
            if (state == State.USERNAME_LOOKUP) {
                ignore(context, remoteAddress);
            }
        }, UsernameLookup.DEADLINE_SECONDS, TimeUnit.SECONDS);
        logins.usernameLookup().lookup(name).thenAccept(playerId -> context.executor().execute(() -> {
            deadline.cancel(false);
            if (state != State.USERNAME_LOOKUP || !context.channel().isActive()) {
                return;
            }
            if (logins.decideAfterLookup(playerId) == LoginVerdict.ALLOW) {
                state = State.HANDSHAKE;
                context.channel().config().setAutoRead(true);
                passThroughBuffered(context);
            } else {
                ignore(context, remoteAddress);
            }
        }));
    }

    /**
     * Holds the connection open without ever replying, so it looks like nothing is listening, within the limits of
     * {@code network.ignored_connections}.
     */
    private void ignore(@NotNull ChannelHandlerContext context, @NotNull InetAddress remoteAddress) {
        releaseBuffer();
        state = State.IGNORED;
        if (slot == null && !acquireSlot(context, remoteAddress)) {
            return;
        }
        IgnoredConnections.Slot currentSlot = slot;
        if (currentSlot != null) {
            currentSlot.hold(context, ignoredConnectionLimits().timeoutSeconds());
        }
    }

    /**
     * @return whether the limits allow another silent connection; when not, it is closed
     */
    private boolean acquireSlot(@NotNull ChannelHandlerContext context, @NotNull InetAddress remoteAddress) {
        slot = layer.ignoredConnections().acquire(remoteAddress, ignoredConnectionLimits());
        if (slot != null) {
            return true;
        }
        releaseBuffer();
        state = State.IGNORED;
        context.close();
        return false;
    }

    private @NotNull IgnoredConnectionSettings ignoredConnectionLimits() {
        return layer.services().configuration().settings().network().ignoredConnections();
    }

    private void passThroughBuffered(@NotNull ChannelHandlerContext context) {
        ByteBuf buffer = buffered;
        buffered = null;
        passThrough(context, buffer);
    }

    private void passThrough(@NotNull ChannelHandlerContext context, @Nullable Object message) {
        context.pipeline().remove(this);
        if (message != null) {
            context.fireChannelRead(message);
        }
    }

    private void releaseSlot() {
        IgnoredConnections.Slot currentSlot = slot;
        slot = null;
        if (currentSlot != null) {
            currentSlot.release();
        }
    }

    private void releaseBuffer() {
        ByteBuf buffer = buffered;
        buffered = null;
        if (buffer != null) {
            buffer.release();
        }
    }

    /**
     * Tells pings from before 1.7, which are FE, FE 01 or FE 01 FA, apart from handshakes whose length happens to
     * start with the same byte, such as FE 01 00 for one of 254 bytes.
     */
    private static boolean isLegacyPing(@NotNull ByteBuf buffer) {
        int start = buffer.readerIndex();
        int available = buffer.readableBytes();
        return buffer.getUnsignedByte(start) == LEGACY_PING
                && (available < 2 || buffer.getUnsignedByte(start + 1) == LEGACY_PING_PAYLOAD)
                && (available < 3 || buffer.getUnsignedByte(start + 2) != HANDSHAKE_PACKET_ID);
    }

    private static @Nullable InetAddress remoteAddress(@NotNull ChannelHandlerContext context) {
        SocketAddress remote = context.channel().remoteAddress();
        return remote instanceof InetSocketAddress ? ((InetSocketAddress) remote).getAddress() : null;
    }
}
