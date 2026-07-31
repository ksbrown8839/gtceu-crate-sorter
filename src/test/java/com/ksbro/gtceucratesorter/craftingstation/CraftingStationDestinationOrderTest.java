package com.ksbro.gtceucratesorter.craftingstation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CraftingStationDestinationOrderTest {

    @Test
    void matchingFilterOwnsReturnInsteadOfPreferredUnrestrictedInventory() {
        CraftingStationDestinationOrder.Plan<String> plan =
                CraftingStationDestinationOrder.create(List.of(
                        candidate("preferred chest", false, true),
                        candidate("tools chest", true, false),
                        candidate("other chest", false, false)));

        assertEquals(List.of("tools chest"), plan.prioritized());
        assertEquals(List.of(), plan.fallback());
    }

    @Test
    void preferredInventoryBreaksTieBetweenMatchingFilters() {
        CraftingStationDestinationOrder.Plan<String> plan =
                CraftingStationDestinationOrder.create(List.of(
                        candidate("first filtered chest", true, false),
                        candidate("preferred filtered chest", true, true)));

        assertEquals(
                List.of("preferred filtered chest", "first filtered chest"),
                plan.prioritized());
        assertEquals(List.of(), plan.fallback());
    }

    @Test
    void preferredUnrestrictedInventoryLeadsWhenNoFilterMatches() {
        CraftingStationDestinationOrder.Plan<String> plan =
                CraftingStationDestinationOrder.create(List.of(
                        candidate("first chest", false, false),
                        candidate("preferred chest", false, true),
                        candidate("second chest", false, false)));

        assertEquals(List.of("preferred chest"), plan.prioritized());
        assertEquals(List.of("first chest", "second chest"), plan.fallback());
    }

    private static CraftingStationDestinationOrder.Candidate<String> candidate(
            String name,
            boolean filtered,
            boolean preferred) {
        return new CraftingStationDestinationOrder.Candidate<>(
                name,
                filtered,
                preferred);
    }
}
