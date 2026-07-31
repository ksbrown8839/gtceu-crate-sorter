package com.ksbro.gtceucratesorter.craftingstation;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftingStationInventoryFilterTest {

    private static final ResourceLocation IRON =
            new ResourceLocation("minecraft", "iron_ingot");
    private static final ResourceLocation COPPER =
            new ResourceLocation("minecraft", "copper_ingot");

    @Test
    void whitelistOnlyAllowsListedItems() {
        CraftingStationInventoryFilter filter = filter(
                CraftingStationInventoryFilter.Mode.WHITELIST,
                IRON);

        assertTrue(filter.allows(IRON, 64, Set.of()));
        assertFalse(filter.allows(COPPER, 64, Set.of()));
    }

    @Test
    void blacklistRejectsListedItems() {
        CraftingStationInventoryFilter filter = filter(
                CraftingStationInventoryFilter.Mode.BLACKLIST,
                IRON);

        assertFalse(filter.allows(IRON, 64, Set.of()));
        assertTrue(filter.allows(COPPER, 64, Set.of()));
    }

    @Test
    void matchContentsUsesCurrentTargetItemTypes() {
        CraftingStationInventoryFilter filter = filter(
                CraftingStationInventoryFilter.Mode.MATCH_CONTENTS);

        assertTrue(filter.allows(IRON, 64, Set.of(IRON)));
        assertFalse(filter.allows(IRON, 64, Set.of(COPPER)));
    }

    @Test
    void toolsAndEquipmentUsesNonStackableItems() {
        CraftingStationInventoryFilter filter = filter(
                CraftingStationInventoryFilter.Mode.TOOLS_AND_EQUIPMENT);

        assertTrue(filter.allows(IRON, 1, Set.of()));
        assertFalse(filter.allows(IRON, 64, Set.of()));
    }

    @Test
    void filteredItemsAreDeduplicatedAndCapped() {
        CraftingStationInventoryFilter filter = new CraftingStationInventoryFilter(
                CraftingStationInventoryFilter.Mode.WHITELIST,
                List.of(
                        IRON, IRON,
                        id("one"), id("two"), id("three"), id("four"), id("five"),
                        id("six"), id("seven"), id("eight"), id("nine"), id("ten")));

        assertTrue(filter.items().size() <= CraftingStationInventoryFilter.MAX_FILTERED_ITEMS);
        assertTrue(filter.items().stream().filter(IRON::equals).count() == 1);
    }

    private static CraftingStationInventoryFilter filter(
            CraftingStationInventoryFilter.Mode mode,
            ResourceLocation... items) {
        return new CraftingStationInventoryFilter(mode, List.of(items));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("test", path);
    }
}
