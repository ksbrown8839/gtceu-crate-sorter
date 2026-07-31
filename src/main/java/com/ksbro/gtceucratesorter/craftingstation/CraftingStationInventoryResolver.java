package com.ksbro.gtceucratesorter.craftingstation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.ItemStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

import tfar.craftingstation.CraftingStationMenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class CraftingStationInventoryResolver {

    private CraftingStationInventoryResolver() {}

    public static @Nullable Direction directionForTab(CraftingStationMenu menu, int tabIndex) {
        List<BlockEntity> inventories = ((CraftingStationMenuView) menu).gtceuCrateSorter$getTileEntities();
        if (tabIndex < 0 || tabIndex >= inventories.size()) {
            return null;
        }

        BlockPos inventoryPosition = inventories.get(tabIndex).getBlockPos();
        BlockPos stationPosition = menu.tileEntity.getBlockPos();
        for (Direction direction : Direction.values()) {
            if (stationPosition.relative(direction).equals(inventoryPosition)) {
                return direction;
            }
        }
        return null;
    }

    public static int tabForDirection(CraftingStationMenu menu, @Nullable Direction direction) {
        if (direction == null) {
            return -1;
        }

        List<BlockEntity> inventories = ((CraftingStationMenuView) menu).gtceuCrateSorter$getTileEntities();
        BlockPos expectedPosition = menu.tileEntity.getBlockPos().relative(direction);
        for (int index = 0; index < inventories.size(); index++) {
            if (expectedPosition.equals(inventories.get(index).getBlockPos())) {
                return index;
            }
        }
        return -1;
    }

    public static @Nullable SlotRange preferredRange(CraftingStationMenu menu) {
        if (!(menu.world instanceof ServerLevel serverLevel)) {
            return null;
        }

        Direction preferred = CraftingStationPreferenceData.get(serverLevel)
                .getPreferred(menu.tileEntity.getBlockPos());
        int tab = tabForDirection(menu, preferred);
        if (tab < 0 || tab >= menu.containerStarts.size()) {
            return null;
        }

        Pair<Integer, Integer> range = menu.containerStarts.get(tab);
        return new SlotRange(range.getLeft(), range.getRight());
    }

    public static int preferredFirstSlotIndex(CraftingStationMenu menu, int logicalIndex) {
        SlotRange preferred = preferredRange(menu);
        int sideStart = 10;
        int sideEnd = sideStart + menu.subContainerSize;
        if (preferred == null || logicalIndex < sideStart || logicalIndex >= sideEnd) {
            return logicalIndex;
        }
        return PreferredSlotOrder.physicalIndex(
                logicalIndex,
                sideStart,
                sideEnd,
                preferred.startInclusive(),
                preferred.endExclusive());
    }

    public static @Nullable InsertionPlan insertionPlan(
            CraftingStationMenu menu,
            ItemStack stack) {
        if (!(menu.world instanceof ServerLevel serverLevel)) {
            return null;
        }

        BlockPos stationPosition = menu.tileEntity.getBlockPos();
        CraftingStationPreferenceData data = CraftingStationPreferenceData.get(serverLevel);
        Direction preferred = data.getPreferred(stationPosition);
        Map<Direction, CraftingStationInventoryFilter> filters =
                data.getFilters(stationPosition);
        List<CraftingStationDestinationOrder.Candidate<SlotRange>> candidates =
                new ArrayList<>();

        for (int tab = 0; tab < menu.containerStarts.size(); tab++) {
            Direction direction = directionForTab(menu, tab);
            if (direction == null) {
                continue;
            }

            Pair<Integer, Integer> rawRange = menu.containerStarts.get(tab);
            SlotRange range = new SlotRange(rawRange.getLeft(), rawRange.getRight());
            CraftingStationInventoryFilter filter =
                    filters.getOrDefault(direction, CraftingStationInventoryFilter.UNRESTRICTED);
            if (!filter.allows(stack, contents(menu, range))) {
                continue;
            }

            candidates.add(new CraftingStationDestinationOrder.Candidate<>(
                    range,
                    filter.isConfigured(),
                    direction == preferred));
        }

        boolean hasConnectedPreference = tabForDirection(menu, preferred) >= 0;
        boolean hasConnectedFilter = false;
        for (Map.Entry<Direction, CraftingStationInventoryFilter> entry : filters.entrySet()) {
            if (entry.getValue().isConfigured() &&
                    tabForDirection(menu, entry.getKey()) >= 0) {
                hasConnectedFilter = true;
                break;
            }
        }
        if (!hasConnectedPreference && !hasConnectedFilter) {
            return null;
        }

        CraftingStationDestinationOrder.Plan<SlotRange> plan =
                CraftingStationDestinationOrder.create(candidates);
        return new InsertionPlan(plan.prioritized(), plan.fallback());
    }

    private static List<ItemStack> contents(CraftingStationMenu menu, SlotRange range) {
        List<ItemStack> contents = new ArrayList<>(range.endExclusive() - range.startInclusive());
        for (int index = range.startInclusive(); index < range.endExclusive(); index++) {
            contents.add(menu.slots.get(index).getItem());
        }
        return contents;
    }

    public record SlotRange(int startInclusive, int endExclusive) {}

    public record InsertionPlan(List<SlotRange> prioritized, List<SlotRange> fallback) {}
}
