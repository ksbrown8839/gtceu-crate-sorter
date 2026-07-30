package com.ksbro.gtceucratesorter.sorting;

final class SlotOrderValidator {

    private SlotOrderValidator() {}

    static boolean isCompletePermutation(int[] requestedOrder, boolean[] occupiedSlots) {
        int occupiedCount = 0;
        for (boolean occupied : occupiedSlots) {
            if (occupied) {
                occupiedCount++;
            }
        }
        if (requestedOrder.length != occupiedCount) {
            return false;
        }

        boolean[] seen = new boolean[occupiedSlots.length];
        for (int slot : requestedOrder) {
            if (slot < 0 || slot >= occupiedSlots.length || seen[slot] || !occupiedSlots[slot]) {
                return false;
            }
            seen[slot] = true;
        }
        return true;
    }
}
