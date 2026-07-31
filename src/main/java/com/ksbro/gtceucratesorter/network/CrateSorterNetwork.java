package com.ksbro.gtceucratesorter.network;

import com.ksbro.gtceucratesorter.GregTechCrateSorter;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationPreferenceStatePacket;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationFilterPacket;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationStateRequestPacket;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationTabPacket;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

@SuppressWarnings("removal")
public final class CrateSorterNetwork {

    private static final String PROTOCOL_VERSION = "5";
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

    public static void registerCraftingStation() {
        CHANNEL.registerMessage(
                1,
                CraftingStationTabPacket.class,
                CraftingStationTabPacket::encode,
                CraftingStationTabPacket::decode,
                CraftingStationTabPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                2,
                CraftingStationPreferenceStatePacket.class,
                CraftingStationPreferenceStatePacket::encode,
                CraftingStationPreferenceStatePacket::decode,
                CraftingStationPreferenceStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                3,
                CraftingStationFilterPacket.class,
                CraftingStationFilterPacket::encode,
                CraftingStationFilterPacket::decode,
                CraftingStationFilterPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(
                4,
                CraftingStationStateRequestPacket.class,
                CraftingStationStateRequestPacket::encode,
                CraftingStationStateRequestPacket::decode,
                CraftingStationStateRequestPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToServer(SortCratePacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToServer(CraftingStationTabPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToServer(CraftingStationFilterPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToServer(CraftingStationStateRequestPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, CraftingStationPreferenceStatePacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
