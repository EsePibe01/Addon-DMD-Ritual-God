package com.esepibe.dmzgodritualmastered.network;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class AddonNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DmzGodRitualMasteredMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private AddonNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(
                0,
                SyncAbsorbedGodKiS2C.class,
                SyncAbsorbedGodKiS2C::encode,
                SyncAbsorbedGodKiS2C::decode,
                SyncAbsorbedGodKiS2C::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendToPlayerAndTracking(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg);
    }
}
