package com.ksbro.gtceucratesorter.sorting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntUnaryOperator;

final class ConsolidatingSortPlan {

    private ConsolidatingSortPlan() {}

    static <T> List<Entry<T>> create(List<Entry<T>> input, int slotCount, IntUnaryOperator slotLimit,
                                     BiPredicate<T, T> canMerge) {
        List<Entry<T>> sorted = new ArrayList<>(input);
        sorted.sort(Comparator.comparing(Entry<T>::primaryKey).thenComparing(Entry<T>::secondaryKey));
        return pack(sorted, slotCount, slotLimit, canMerge);
    }

    static <T> List<Entry<T>> createPresorted(List<Entry<T>> input, int slotCount, IntUnaryOperator slotLimit,
                                              BiPredicate<T, T> canMerge) {
        return pack(new ArrayList<>(input), slotCount, slotLimit, canMerge);
    }

    private static <T> List<Entry<T>> pack(List<Entry<T>> sorted, int slotCount, IntUnaryOperator slotLimit,
                                           BiPredicate<T, T> canMerge) {
        List<Entry<T>> packed = new ArrayList<>();
        for (Entry<T> source : sorted) {
            if (source.count() <= 0 || source.maximumStackSize() <= 0) {
                return null;
            }
            int remaining = source.count();
            while (remaining > 0) {
                int lastIndex = packed.size() - 1;
                if (lastIndex >= 0) {
                    Entry<T> last = packed.get(lastIndex);
                    int maximum = Math.min(last.maximumStackSize(), slotLimit.applyAsInt(lastIndex));
                    if (canMerge.test(last.value(), source.value()) && last.count() < maximum) {
                        int moved = Math.min(remaining, maximum - last.count());
                        packed.set(lastIndex, last.withCount(last.count() + moved));
                        remaining -= moved;
                        continue;
                    }
                }

                int destinationSlot = packed.size();
                if (destinationSlot >= slotCount) {
                    return null;
                }
                int maximum = Math.min(source.maximumStackSize(), slotLimit.applyAsInt(destinationSlot));
                if (maximum <= 0) {
                    return null;
                }
                int moved = Math.min(remaining, maximum);
                packed.add(source.withCount(moved));
                remaining -= moved;
            }
        }
        return packed;
    }

    record Entry<T>(T value, int count, int maximumStackSize, String primaryKey, String secondaryKey) {

        Entry<T> withCount(int newCount) {
            return new Entry<>(value, newCount, maximumStackSize, primaryKey, secondaryKey);
        }
    }
}
