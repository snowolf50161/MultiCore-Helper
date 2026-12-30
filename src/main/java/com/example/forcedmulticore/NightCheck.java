package com.example.forcedmulticore;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Empty request; only a nighttime client replies. No timestamp or timezone on the wire. */
public final class NightCheck implements IMessage {
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("mch_night");
    private static final ConcurrentHashMap<UUID, Boolean> pending = new ConcurrentHashMap<>();

    static void init() {
        CHANNEL.registerMessage(Request.class, NightCheck.class, 0, Side.CLIENT);
        CHANNEL.registerMessage(Reply.class, NightCheck.class, 1, Side.SERVER);
    }

    public void fromBytes(ByteBuf buf) {}
    public void toBytes(ByteBuf buf) {}

    public static final class Request implements IMessageHandler<NightCheck, NightCheck> {
        public NightCheck onMessage(NightCheck message, MessageContext ctx) {
            return PlayClock.night(java.time.LocalTime.now().getHour()) ? new NightCheck() : null;
        }
    }

    public static final class Reply implements IMessageHandler<NightCheck, IMessage> {
        public IMessage onMessage(NightCheck message, MessageContext ctx) {
            pending.replace(ctx.getServerHandler().player.getUniqueID(), Boolean.FALSE, Boolean.TRUE);
            return null;
        }
    }

    static void tick(net.minecraft.entity.player.EntityPlayerMP player, PlayClock clock, boolean poll) {
        UUID id = player.getUniqueID();
        if (clock.notified) return;
        if (pending.remove(id, Boolean.TRUE)) {
            TntAdvancementTracker.grant(player, "no_surprises");
            clock.notified = true;
        } else if (poll || pending.putIfAbsent(id, Boolean.FALSE) == null) {
            pending.putIfAbsent(id, Boolean.FALSE);
            CHANNEL.sendTo(new NightCheck(), player);
        }
    }

    static void retain(java.util.Set<UUID> ids) {
        pending.keySet().retainAll(ids);
    }
}
