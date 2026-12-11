package com.esepibe.dmzgodritualmastered.network;

import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class SyncAbsorbedGodKiS2C {
    private final UUID playerId;
    private final Map<String, Double> multipliers;

    public SyncAbsorbedGodKiS2C(UUID playerId, Map<String, Double> multipliers) {
        this.playerId = playerId;
        this.multipliers = multipliers;
    }

    public static void encode(SyncAbsorbedGodKiS2C msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerId);
        buf.writeVarInt(msg.multipliers.size());
        for (Map.Entry<String, Double> entry : msg.multipliers.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeDouble(entry.getValue());
        }
    }

    public static SyncAbsorbedGodKiS2C decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        int size = buf.readVarInt();
        Map<String, Double> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            map.put(buf.readUtf(), buf.readDouble());
        }
        return new SyncAbsorbedGodKiS2C(id, map);
    }

    public static void handle(SyncAbsorbedGodKiS2C msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> GodKiRetentionTracker.setClientState(msg.playerId, msg.multipliers));
        ctx.setPacketHandled(true);
    }
}
