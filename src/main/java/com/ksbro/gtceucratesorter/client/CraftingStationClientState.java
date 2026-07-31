package com.ksbro.gtceucratesorter.client;

import com.ksbro.gtceucratesorter.craftingstation.CraftingStationInventoryResolver;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationInventoryFilter;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationPreferenceStatePacket;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

import tfar.craftingstation.CraftingStationMenu;
import tfar.craftingstation.client.CraftingStationScreen;

import java.util.Map;

public final class CraftingStationClientState {

    private static @Nullable BlockPos stationPosition;
    private static @Nullable Direction preferred;
    private static @Nullable Direction lastViewed;
    private static Map<Direction, CraftingStationInventoryFilter> filters = Map.of();
    private static @Nullable Direction editorDirection;

    private CraftingStationClientState() {}

    public static void beginScreen(BlockPos position) {
        stationPosition = position.immutable();
        preferred = null;
        lastViewed = null;
        filters = Map.of();
        editorDirection = null;
    }

    public static void clear() {
        stationPosition = null;
        preferred = null;
        lastViewed = null;
        filters = Map.of();
        editorDirection = null;
    }

    public static void receive(CraftingStationPreferenceStatePacket packet) {
        stationPosition = packet.stationPosition();
        preferred = packet.preferred();
        lastViewed = packet.lastViewed();
        filters = packet.filters();
        applyToCurrentScreen();
    }

    public static void noteTab(BlockPos position, Direction direction, boolean togglePreferred) {
        stationPosition = position.immutable();
        lastViewed = direction;
        if (togglePreferred) {
            preferred = preferred == direction ? null : direction;
        }
    }

    public static @Nullable Direction preferredFor(BlockPos position) {
        return position.equals(stationPosition) ? preferred : null;
    }

    public static CraftingStationInventoryFilter filterFor(BlockPos position, Direction direction) {
        return position.equals(stationPosition)
                ? filters.getOrDefault(direction, CraftingStationInventoryFilter.UNRESTRICTED)
                : CraftingStationInventoryFilter.UNRESTRICTED;
    }

    public static @Nullable Direction editorDirectionFor(BlockPos position) {
        return position.equals(stationPosition) ? editorDirection : null;
    }

    public static void toggleEditor(BlockPos position, Direction direction) {
        stationPosition = position.immutable();
        editorDirection = editorDirection == direction ? null : direction;
    }

    public static void closeEditor() {
        editorDirection = null;
    }

    public static void updateFilter(
            BlockPos position,
            Direction direction,
            CraftingStationInventoryFilter filter) {
        stationPosition = position.immutable();
        java.util.EnumMap<Direction, CraftingStationInventoryFilter> updated =
                new java.util.EnumMap<>(Direction.class);
        updated.putAll(filters);
        if (filter.isConfigured() || !filter.items().isEmpty()) {
            updated.put(direction, filter);
        } else {
            updated.remove(direction);
        }
        filters = Map.copyOf(updated);
    }

    public static void applyToCurrentScreen() {
        if (Minecraft.getInstance().screen instanceof CraftingStationScreen screen) {
            apply(screen);
        }
    }

    public static void apply(CraftingStationScreen screen) {
        CraftingStationMenu menu = screen.getMenu();
        if (stationPosition == null || !stationPosition.equals(menu.tileEntity.getBlockPos())) {
            return;
        }

        int tab = CraftingStationInventoryResolver.tabForDirection(menu, lastViewed);
        if (tab < 0) {
            tab = CraftingStationInventoryResolver.tabForDirection(menu, preferred);
        }
        if (tab >= 0) {
            screen.changeContainer(tab);
        }
    }
}
