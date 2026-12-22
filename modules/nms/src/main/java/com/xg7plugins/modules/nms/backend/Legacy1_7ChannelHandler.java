package com.xg7plugins.modules.nms.backend;

import com.xg7plugins.modules.nms.packet.NMSManagerHandle;
import lombok.AllArgsConstructor;
import net.minecraft.util.io.netty.channel.ChannelDuplexHandler;
import net.minecraft.util.io.netty.channel.ChannelHandlerContext;
import net.minecraft.util.io.netty.channel.ChannelPromise;
import org.jetbrains.annotations.NotNull;

/**
 * Netty duplex handler installed on 1.7 player channels.
 * <p>
 * This class directly references {@code net.minecraft.util.io.netty} types and
 * is therefore only classloaded via {@code Class.forName} from
 * {@link Legacy1_7Backend} after 1.7 has been detected — never from
 * {@code NMSManager}.
 */
@AllArgsConstructor
final class Legacy1_7ChannelHandler extends ChannelDuplexHandler {

    @NotNull private final NMSManagerHandle manager;

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        boolean allow = manager.dispatchReceive(null, msg != null ? msg.getClass().getSimpleName() : "unknown", msg);
        if (!allow) return;
        super.channelRead(ctx, msg);
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        boolean allow = manager.dispatchSend(null, msg != null ? msg.getClass().getSimpleName() : "unknown", msg);
        if (!allow) {
            promise.setSuccess();
            return;
        }
        super.write(ctx, msg, promise);
    }
}
