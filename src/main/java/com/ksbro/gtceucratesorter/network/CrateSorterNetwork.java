package com.ksbro.gtceucratesorter.network;

import com.ksbro.gtceucratesorter.GregTechCrateSorter;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

@SuppressWarnings("removal")
public final class CrateSorterNetwork {

    private static final String PROTOCOL_VERSION = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GregTechCrateSorter.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private CrateSorterNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(
                0,
                SortCratePacket.class,
                SortCratePacket::encode,
                SortCratePacket::decode,
                SortCratePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToServer(SortCratePacket packet) {
        CHANNEL.sendToServer(packet);
    }
}
