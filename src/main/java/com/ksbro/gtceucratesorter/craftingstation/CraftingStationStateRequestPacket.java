package com.ksbro.gtceucratesorter.craftingstation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

import tfar.craftingstation.CraftingStationMenu;

import java.util.function.Supplier;

public record CraftingStationStateRequestPacket(
        int containerId,
        BlockPos stationPosition) {

    private static final double MAXIMUM_DISTANCE_SQUARED = 64.0;

    public static void encode(
            CraftingStationStateRequestPacket packet,
            FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.containerId);
        buffer.writeBlockPos(packet.stationPosition);
    }

    public static CraftingStationStateRequestPacket decode(FriendlyByteBuf buffer) {
        return new CraftingStationStateRequestPacket(
                buffer.readVarInt(),
                buffer.readBlockPos());
    }

    public static void handle(
            CraftingStationStateRequestPacket packet,
            Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            context.enqueueWork(() -> handleOnServer(player, packet));
        }
        context.setPacketHandled(true);
    }

    private static void handleOnServer(
            ServerPlayer player,
            CraftingStationStateRequestPacket packet) {
        if (player.containerMenu.containerId != packet.containerId ||
                !(player.containerMenu instanceof CraftingStationMenu menu) ||
                !menu.tileEntity.getBlockPos().equals(packet.stationPosition) ||
                player.distanceToSqr(
                        packet.stationPosition.getX() + 0.5,
                        packet.stationPosition.getY() + 0.5,
                        packet.stationPosition.getZ() + 0.5) > MAXIMUM_DISTANCE_SQUARED) {
            return;
        }

        BlockEntity currentStation = player.level().getBlockEntity(packet.stationPosition);
        if (currentStation != menu.tileEntity) {
            return;
        }

        CraftingStationServerEvents.sendState(
                player,
                menu,
                CraftingStationPreferenceData.get(player.serverLevel()));
    }
}
