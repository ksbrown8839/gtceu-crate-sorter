package com.ksbro.gtceucratesorter.sorting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotOrderValidatorTest {

    @Test
    void acceptsEveryOccupiedSlotExactlyOnceInAnyOrder() {
        assertTrue(SlotOrderValidator.isCompletePermutation(
                new int[] { 4, 0, 2 },
                new boolean[] { true, false, true, false, true }));
    }

    @Test
    void rejectsMissingDuplicateEmptyAndOutOfRangeSlots() {
        boolean[] occupied = { true, false, true };

        assertFalse(SlotOrderValidator.isCompletePermutation(new int[] { 0 }, occupied));
        assertFalse(SlotOrderValidator.isCompletePermutation(new int[] { 0, 0 }, occupied));
        assertFalse(SlotOrderValidator.isCompletePermutation(new int[] { 0, 1 }, occupied));
        assertFalse(SlotOrderValidator.isCompletePermutation(new int[] { 0, 3 }, occupied));
        assertFalse(SlotOrderValidator.isCompletePermutation(new int[] { -1, 2 }, occupied));
    }
}
