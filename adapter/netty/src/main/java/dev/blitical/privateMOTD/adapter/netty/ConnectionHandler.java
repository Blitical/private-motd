package dev.blitical.privateMOTD.adapter.netty;

import dev.blitical.privateMOTD.adapter.netty.protocol.Handshake;
import dev.blitical.privateMOTD.adapter.netty.protocol.MalformedPacketException;
import dev.blitical.privateMOTD.core.config.settings.IgnoredConnectionSettings;
import dev.blitical.privateMOTD.core.ping.ConnectionInfo;
import dev.blitical.privateMOTD.core.ping.Hostnames;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import io.netty.util.ReferenceCountUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Reads the start of one connection before the server does and decides what happens to it. Every method runs on
 * the connection's event loop, so no state here needs synchronization.
 */
final class ConnectionHandler extends ChannelDuplexHandler {

    private static final int LEGACY_PING = 0xFE;
    private static final int MAX_BUFFERED_BYTES = 128 * 1024;
    private static final String SERVER_TIMEOUT_HANDLER = "timeout";

    private enum State {
        HANDSHAKE,
        STATUS,
        IGNORED
    }

    private final @NotNull NetworkLayer layer;
    private @NotNull State state = State.HANDSHAKE;
    private @Nullable ByteBuf buffered;
    private @Nullable InetAddress address;
    private @Nullable ConnectionInfo info;
    private boolean holdingIgnoredSlot;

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
        inspect(context, buffer);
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
        InetAddress currentAddress = address;
        if (holdingIgnoredSlot && currentAddress != null) {
            holdingIgnoredSlot = false;
            layer.ignoredConnections().release(currentAddress);
        }
        super.channelInactive(context);
    }

    @Override
    public void handlerRemoved(@NotNull ChannelHandlerContext context) {
        releaseBuffer();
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
        if (buffer.getUnsignedByte(buffer.readerIndex()) == LEGACY_PING) {
            if (layer.services().pings().ignores(remoteAddress, null)) {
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
            passThroughBuffered(context);
            return;
        }
        if (handshake == null) {
            if (buffer.readableBytes() > MAX_BUFFERED_BYTES) {
                passThroughBuffered(context);
            }
            return;
        }

        ConnectionInfo handshakeInfo = new ConnectionInfo(Hostnames.normalize(handshake.hostname()),
                handshake.protocolVersion());
        info = handshakeInfo;
        if (handshake.nextState() != Handshake.STATUS) {
            passThroughBuffered(context);
            return;
        }
        if (layer.services().pings().ignores(remoteAddress, handshakeInfo.hostname())) {
            ignore(context, remoteAddress);
            return;
        }

        state = State.STATUS;
        ByteBuf handshakeBytes = buffered;
        buffered = null;
        layer.services().connections().run(handshakeInfo, () -> context.fireChannelRead(handshakeBytes));
    }

    /**
     * Holds the connection open without ever replying, so it looks like nothing is listening, within the limits of
     * {@code network.ignored_connections}.
     */
    private void ignore(@NotNull ChannelHandlerContext context, @NotNull InetAddress remoteAddress) {
        releaseBuffer();
        state = State.IGNORED;

        IgnoredConnectionSettings limits = layer.services().configuration().settings().network()
                .ignoredConnections();
        if (!layer.ignoredConnections().tryAcquire(remoteAddress, limits.maxPerAddress(), limits.maxTotal())) {
            context.close();
            return;
        }
        holdingIgnoredSlot = true;

        context.channel().config().setAutoRead(false);
        removeServerTimeout(context.pipeline());
        context.executor().schedule(() -> {
            context.close();
        }, limits.timeoutSeconds(), TimeUnit.SECONDS);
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

    private void releaseBuffer() {
        ByteBuf buffer = buffered;
        buffered = null;
        if (buffer != null) {
            buffer.release();
        }
    }

    private static void removeServerTimeout(@NotNull ChannelPipeline pipeline) {
        // The server's read timeout would otherwise close ignored connections before our own timeout.
        if (pipeline.get(SERVER_TIMEOUT_HANDLER) != null) {
            pipeline.remove(SERVER_TIMEOUT_HANDLER);
        }
    }

    private static @Nullable InetAddress remoteAddress(@NotNull ChannelHandlerContext context) {
        SocketAddress remote = context.channel().remoteAddress();
        return remote instanceof InetSocketAddress ? ((InetSocketAddress) remote).getAddress() : null;
    }
}
