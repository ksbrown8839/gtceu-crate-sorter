package com.ksbro.gtceucratesorter.craftingstation;

import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

import tfar.craftingstation.CraftingStationMenu;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record CraftingStationFilterPacket(
        int containerId,
        BlockPos stationPosition,
        int tabIndex,
        CraftingStationInventoryFilter filter) {

    private static final double MAXIMUM_DISTANCE_SQUARED = 64.0;

    public static void encode(CraftingStationFilterPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.containerId);
        buffer.writeBlockPos(packet.stationPosition);
        buffer.writeVarInt(packet.tabIndex);
        writeFilter(buffer, packet.filter);
    }

    public static CraftingStationFilterPacket decode(FriendlyByteBuf buffer) {
        return new CraftingStationFilterPacket(
                buffer.readVarInt(),
                buffer.readBlockPos(),
                buffer.readVarInt(),
                readFilter(buffer));
    }

    public static void handle(
            CraftingStationFilterPacket packet,
            Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            context.enqueueWork(() -> handleOnServer(player, packet));
        }
        context.setPacketHandled(true);
    }

    private static void handleOnServer(ServerPlayer player, CraftingStationFilterPacket packet) {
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

        Direction direction = CraftingStationInventoryResolver.directionForTab(menu, packet.tabIndex);
        if (direction == null ||
                player.level().getBlockEntity(packet.stationPosition.relative(direction)) !=
                        ((CraftingStationMenuView) menu).gtceuCrateSorter$getTileEntities()
                                .get(packet.tabIndex)) {
            return;
        }

        CraftingStationPreferenceData data = CraftingStationPreferenceData.get(player.serverLevel());
        data.setFilter(packet.stationPosition, direction, packet.filter);
        CraftingStationServerEvents.syncViewers(menu, data);
    }

    static void writeFilter(FriendlyByteBuf buffer, CraftingStationInventoryFilter filter) {
        buffer.writeEnum(filter.mode());
        buffer.writeVarInt(filter.items().size());
        filter.items().forEach(buffer::writeResourceLocation);
    }

    static CraftingStationInventoryFilter readFilter(FriendlyByteBuf buffer) {
        CraftingStationInventoryFilter.Mode mode =
                buffer.readEnum(CraftingStationInventoryFilter.Mode.class);
        int size = buffer.readVarInt();
        if (size < 0 || size > CraftingStationInventoryFilter.MAX_FILTERED_ITEMS) {
            throw new IllegalArgumentException("Invalid Crafting Station filter size: " + size);
        }
        List<ResourceLocation> items = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            items.add(buffer.readResourceLocation());
        }
        return new CraftingStationInventoryFilter(mode, items);
    }
}
