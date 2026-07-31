package com.ksbro.gtceucratesorter.craftingstation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CraftingStationPreferenceDataTest {

    @Test
    void persistsSharedPreferenceAndPerPlayerLastTabs() {
        BlockPos station = new BlockPos(12, 64, -8);
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        CraftingStationPreferenceData original = new CraftingStationPreferenceData();

        original.togglePreferred(station, firstPlayer, Direction.NORTH);
        original.rememberLastViewed(station, secondPlayer, Direction.UP);
        original.setFilter(
                station,
                Direction.SOUTH,
                new CraftingStationInventoryFilter(
                        CraftingStationInventoryFilter.Mode.WHITELIST,
                        List.of(new ResourceLocation("minecraft", "iron_ingot"))));

        CraftingStationPreferenceData restored =
                new CraftingStationPreferenceData(original.save(new CompoundTag()));

        assertEquals(Direction.NORTH, restored.getPreferred(station));
        assertEquals(Direction.NORTH, restored.get(station, firstPlayer).lastViewed());
        assertEquals(Direction.UP, restored.get(station, secondPlayer).lastViewed());
        assertEquals(
                CraftingStationInventoryFilter.Mode.WHITELIST,
                restored.getFilter(station, Direction.SOUTH).mode());
        assertEquals(
                List.of(new ResourceLocation("minecraft", "iron_ingot")),
                restored.getFilter(station, Direction.SOUTH).items());
    }

    @Test
    void togglingPreferredAgainClearsItWithoutLosingLastTab() {
        BlockPos station = BlockPos.ZERO;
        UUID player = UUID.randomUUID();
        CraftingStationPreferenceData data = new CraftingStationPreferenceData();

        data.togglePreferred(station, player, Direction.WEST);
        CraftingStationPreferenceData.Entry entry =
                data.togglePreferred(station, player, Direction.WEST);

        assertNull(entry.preferred());
        assertEquals(Direction.WEST, entry.lastViewed());
    }

    @Test
    void unrestrictedEmptyFilterIsRemovedFromSavedData() {
        BlockPos station = BlockPos.ZERO;
        CraftingStationPreferenceData data = new CraftingStationPreferenceData();

        data.setFilter(
                station,
                Direction.EAST,
                new CraftingStationInventoryFilter(
                        CraftingStationInventoryFilter.Mode.BLACKLIST,
                        List.of(new ResourceLocation("minecraft", "cobblestone"))));
        data.setFilter(station, Direction.EAST, CraftingStationInventoryFilter.UNRESTRICTED);

        CraftingStationPreferenceData restored =
                new CraftingStationPreferenceData(data.save(new CompoundTag()));
        assertEquals(
                CraftingStationInventoryFilter.UNRESTRICTED,
                restored.getFilter(station, Direction.EAST));
    }

    @Test
    void filteredItemsSurviveWhileFilteringIsDisabled() {
        BlockPos station = BlockPos.ZERO;
        ResourceLocation cobblestone = new ResourceLocation("minecraft", "cobblestone");
        CraftingStationPreferenceData data = new CraftingStationPreferenceData();

        data.setFilter(
                station,
                Direction.EAST,
                new CraftingStationInventoryFilter(
                        CraftingStationInventoryFilter.Mode.UNRESTRICTED,
                        List.of(cobblestone)));

        CraftingStationPreferenceData restored =
                new CraftingStationPreferenceData(data.save(new CompoundTag()));
        assertEquals(
                List.of(cobblestone),
                restored.getFilter(station, Direction.EAST).items());
    }
}
