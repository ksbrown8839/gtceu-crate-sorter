package com.ksbro.gtceucratesorter.craftingstation;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PreferredSlotOrderTest {

    @Test
    void movesPreferredRangeAheadOfEarlierInventories() {
        assertEquals(
                List.of(15, 16, 17, 10, 11, 12, 13, 14, 18, 19),
                mappedRange(10, 20, 15, 18));
    }

    @Test
    void preservesOrderAroundPreferredRange() {
        assertEquals(
                List.of(12, 13, 10, 11, 14, 15),
                mappedRange(10, 16, 12, 14));
    }

    @Test
    void leavesPlayerAndCraftingSlotsUntouched() {
        assertEquals(9, PreferredSlotOrder.physicalIndex(9, 10, 20, 15, 18));
        assertEquals(20, PreferredSlotOrder.physicalIndex(20, 10, 20, 15, 18));
        assertEquals(35, PreferredSlotOrder.physicalIndex(35, 10, 20, 15, 18));
    }

    @Test
    void producesEverySideSlotExactlyOnce() {
        List<Integer> mapped = mappedRange(10, 82, 37, 55);
        assertEquals(72, mapped.size());
        assertEquals(72, new HashSet<>(mapped).size());
        assertEquals(10, mapped.stream().mapToInt(Integer::intValue).min().orElseThrow());
        assertEquals(81, mapped.stream().mapToInt(Integer::intValue).max().orElseThrow());
    }

    private static List<Integer> mappedRange(
            int sideStart,
            int sideEnd,
            int preferredStart,
            int preferredEnd) {
        List<Integer> mapped = new ArrayList<>();
        for (int index = sideStart; index < sideEnd; index++) {
            mapped.add(PreferredSlotOrder.physicalIndex(
                    index,
                    sideStart,
                    sideEnd,
                    preferredStart,
                    preferredEnd));
        }
        return mapped;
    }
}
