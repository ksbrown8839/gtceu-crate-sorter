package com.ksbro.gtceucratesorter.craftingstation;

import com.ksbro.gtceucratesorter.client.CraftingStationClientState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;
import java.util.EnumMap;
import java.util.Map;

public record CraftingStationPreferenceStatePacket(
        BlockPos stationPosition,
        @Nullable Direction preferred,
        @Nullable Direction lastViewed,
        Map<Direction, CraftingStationInventoryFilter> filters) {

    public CraftingStationPreferenceStatePacket {
        filters = Map.copyOf(filters);
    }

    public static void encode(CraftingStationPreferenceStatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.stationPosition);
        buffer.writeByte(directionValue(packet.preferred));
        buffer.writeByte(directionValue(packet.lastViewed));
        buffer.writeVarInt(packet.filters.size());
        packet.filters.forEach((direction, filter) -> {
            buffer.writeByte(direction.get3DDataValue());
            CraftingStationFilterPacket.writeFilter(buffer, filter);
        });
    }

    public static CraftingStationPreferenceStatePacket decode(FriendlyByteBuf buffer) {
        BlockPos stationPosition = buffer.readBlockPos();
        Direction preferred = readDirection(buffer.readByte());
        Direction lastViewed = readDirection(buffer.readByte());
        int size = buffer.readVarInt();
        if (size < 0 || size > Direction.values().length) {
            throw new IllegalArgumentException("Invalid Crafting Station filter map size: " + size);
        }
        EnumMap<Direction, CraftingStationInventoryFilter> filters =
                new EnumMap<>(Direction.class);
        for (int index = 0; index < size; index++) {
            Direction direction = readDirection(buffer.readByte());
            CraftingStationInventoryFilter filter = CraftingStationFilterPacket.readFilter(buffer);
            if (direction != null && (filter.isConfigured() || !filter.items().isEmpty())) {
                filters.put(direction, filter);
            }
        }
        return new CraftingStationPreferenceStatePacket(
                stationPosition,
                preferred,
                lastViewed,
                filters);
    }

    public static void handle(
            CraftingStationPreferenceStatePacket packet,
            Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT,
                () -> () -> CraftingStationClientState.receive(packet)));
        context.setPacketHandled(true);
    }

    private static int directionValue(@Nullable Direction direction) {
        return direction == null ? -1 : direction.get3DDataValue();
    }

    private static @Nullable Direction readDirection(int value) {
        return value >= 0 && value < Direction.values().length ? Direction.from3DDataValue(value) : null;
    }
}
