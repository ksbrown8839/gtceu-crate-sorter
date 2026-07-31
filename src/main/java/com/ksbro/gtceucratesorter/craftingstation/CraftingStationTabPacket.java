package com.ksbro.gtceucratesorter.craftingstation;

import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

import tfar.craftingstation.CraftingStationMenu;

import java.util.List;
import java.util.function.Supplier;

public record CraftingStationTabPacket(
        int containerId,
        BlockPos stationPosition,
        int tabIndex,
        boolean togglePreferred) {

    private static final double MAXIMUM_DISTANCE_SQUARED = 64.0;

    public static void encode(CraftingStationTabPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.containerId);
        buffer.writeBlockPos(packet.stationPosition);
        buffer.writeVarInt(packet.tabIndex);
        buffer.writeBoolean(packet.togglePreferred);
    }

    public static CraftingStationTabPacket decode(FriendlyByteBuf buffer) {
        return new CraftingStationTabPacket(
                buffer.readVarInt(),
                buffer.readBlockPos(),
                buffer.readVarInt(),
                buffer.readBoolean());
    }

    public static void handle(CraftingStationTabPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            context.enqueueWork(() -> handleOnServer(player, packet));
        }
        context.setPacketHandled(true);
    }

    private static void handleOnServer(ServerPlayer player, CraftingStationTabPacket packet) {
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

        List<BlockEntity> inventories =
                ((CraftingStationMenuView) menu).gtceuCrateSorter$getTileEntities();
        if (packet.tabIndex < 0 || packet.tabIndex >= inventories.size()) {
            return;
        }

        Direction direction = CraftingStationInventoryResolver.directionForTab(menu, packet.tabIndex);
        if (direction == null ||
                player.level().getBlockEntity(packet.stationPosition.relative(direction)) !=
                        inventories.get(packet.tabIndex)) {
            return;
        }

        CraftingStationPreferenceData data = CraftingStationPreferenceData.get(player.serverLevel());
        CraftingStationPreferenceData.Entry preference = packet.togglePreferred
                ? data.togglePreferred(packet.stationPosition, player.getUUID(), direction)
                : data.rememberLastViewed(packet.stationPosition, player.getUUID(), direction);

        if (packet.togglePreferred) {
            CraftingStationServerEvents.syncViewers(menu, data);
        } else {
            CrateSorterNetwork.sendToPlayer(
                    player,
                    new CraftingStationPreferenceStatePacket(
                            packet.stationPosition,
                            preference.preferred(),
                            preference.lastViewed(),
                            data.getFilters(packet.stationPosition)));
        }
    }
}
