package com.ksbro.gtceucratesorter.craftingstation;

public final class PreferredSlotOrder {

    private PreferredSlotOrder() {}

    public static int physicalIndex(
            int logicalIndex,
            int sideStart,
            int sideEnd,
            int preferredStart,
            int preferredEnd) {
        if (logicalIndex < sideStart || logicalIndex >= sideEnd ||
                preferredStart < sideStart ||
                preferredEnd > sideEnd ||
                preferredStart >= preferredEnd) {
            return logicalIndex;
        }

        int preferredSize = preferredEnd - preferredStart;
        int preferredLogicalEnd = sideStart + preferredSize;
        if (logicalIndex < preferredLogicalEnd) {
            return preferredStart + logicalIndex - sideStart;
        }

        int remainderIndex = logicalIndex - preferredLogicalEnd;
        int beforePreferredSize = preferredStart - sideStart;
        if (remainderIndex < beforePreferredSize) {
            return sideStart + remainderIndex;
        }
        return preferredEnd + remainderIndex - beforePreferredSize;
    }
}
