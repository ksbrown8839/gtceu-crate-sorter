package com.ksbro.gtceucratesorter.network;

import com.ksbro.gtceucratesorter.sorting.ServerCrateSorter;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SortCratePacket(int containerId, BlockPos cratePos, int[] slotOrder) {

    public static void encode(SortCratePacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.containerId);
        buffer.writeBlockPos(packet.cratePos);
        buffer.writeVarIntArray(packet.slotOrder);
    }

    public static SortCratePacket decode(FriendlyByteBuf buffer) {
        return new SortCratePacket(buffer.readVarInt(), buffer.readBlockPos(), buffer.readVarIntArray(1024));
    }

    public static void handle(SortCratePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer sender = context.getSender();
        if (sender != null) {
            context.enqueueWork(() ->
                    ServerCrateSorter.handle(sender, packet.containerId, packet.cratePos, packet.slotOrder));
        }
        context.setPacketHandled(true);
    }
}
