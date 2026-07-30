package com.ksbro.gtceucratesorter.sorting;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ConsolidatingSortPlanTest {

    @Test
    void sortsAndConsolidatesCompatibleEntries() {
        List<EntryValue> input = List.of(
                new EntryValue("minecraft:stone", "", 32),
                new EntryValue("minecraft:dirt", "", 10),
                new EntryValue("minecraft:stone", "", 40));

        List<ConsolidatingSortPlan.Entry<EntryValue>> result = plan(input, 5);

        assertEquals(3, result.size());
        assertEntry(result.get(0), "minecraft:dirt", "", 10);
        assertEntry(result.get(1), "minecraft:stone", "", 64);
        assertEntry(result.get(2), "minecraft:stone", "", 8);
        assertEquals(82, result.stream().mapToInt(ConsolidatingSortPlan.Entry::count).sum());
    }

    @Test
    void keepsDifferentSecondaryKeysSeparate() {
        List<EntryValue> input = List.of(
                new EntryValue("minecraft:stone", "variant=b", 20),
                new EntryValue("minecraft:stone", "variant=a", 10));

        List<ConsolidatingSortPlan.Entry<EntryValue>> result = plan(input, 3);

        assertEquals(2, result.size());
        assertEntry(result.get(0), "minecraft:stone", "variant=a", 10);
        assertEntry(result.get(1), "minecraft:stone", "variant=b", 20);
    }

    @Test
    void respectsPerSlotAndPerItemLimits() {
        List<EntryValue> input = List.of(
                new EntryValue("test:item", "", 9),
                new EntryValue("test:item", "", 8));

        List<ConsolidatingSortPlan.Entry<EntryValue>> result = ConsolidatingSortPlan.create(
                entries(input, 16),
                3,
                slot -> 10,
                EntryValue::sameKind);

        assertEquals(List.of(10, 7), result.stream().map(ConsolidatingSortPlan.Entry::count).toList());
    }

    @Test
    void returnsNoPlanWhenMalformedOverstacksWouldExceedCapacity() {
        List<EntryValue> input = List.of(
                new EntryValue("minecraft:stone", "", 100),
                new EntryValue("minecraft:dirt", "", 100));

        assertNull(plan(input, 2));
    }

    @Test
    void returnsNoPlanForAnUnusableDestinationSlot() {
        List<EntryValue> input = List.of(new EntryValue("minecraft:stone", "", 1));

        assertNull(ConsolidatingSortPlan.create(
                entries(input, 64),
                1,
                slot -> 0,
                EntryValue::sameKind));
    }

    @Test
    void preservesCallerSuppliedOrderWhileConsolidating() {
        List<EntryValue> input = List.of(
                new EntryValue("test:third", "", 20),
                new EntryValue("test:first", "", 32),
                new EntryValue("test:first", "", 40),
                new EntryValue("test:second", "", 10));

        List<ConsolidatingSortPlan.Entry<EntryValue>> result = ConsolidatingSortPlan.createPresorted(
                entries(input, 64),
                5,
                slot -> 64,
                EntryValue::sameKind);

        assertEntry(result.get(0), "test:third", "", 20);
        assertEntry(result.get(1), "test:first", "", 64);
        assertEntry(result.get(2), "test:first", "", 8);
        assertEntry(result.get(3), "test:second", "", 10);
    }

    private static List<ConsolidatingSortPlan.Entry<EntryValue>> plan(List<EntryValue> input, int slots) {
        return ConsolidatingSortPlan.create(entries(input, 64), slots, slot -> 64, EntryValue::sameKind);
    }

    private static List<ConsolidatingSortPlan.Entry<EntryValue>> entries(List<EntryValue> input, int maximum) {
        return input.stream()
                .map(value -> new ConsolidatingSortPlan.Entry<>(
                        value, value.count(), maximum, value.primaryKey(), value.secondaryKey()))
                .toList();
    }

    private static void assertEntry(ConsolidatingSortPlan.Entry<EntryValue> entry, String primary, String secondary,
                                    int count) {
        assertEquals(primary, entry.primaryKey());
        assertEquals(secondary, entry.secondaryKey());
        assertEquals(count, entry.count());
    }

    private record EntryValue(String primaryKey, String secondaryKey, int count) {

        boolean sameKind(EntryValue other) {
            return primaryKey.equals(other.primaryKey) && secondaryKey.equals(other.secondaryKey);
        }
    }
}
