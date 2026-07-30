package com.ksbro.gtceucratesorter.sorting;

import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class CrateInventorySorter {

    private CrateInventorySorter() {}

    public static boolean sort(CustomItemStackHandler inventory, int[] requestedOrder) {
        boolean[] occupiedSlots = new boolean[inventory.getSlots()];
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            occupiedSlots[slot] = !inventory.getStackInSlot(slot).isEmpty();
        }
        if (!SlotOrderValidator.isCompletePermutation(requestedOrder, occupiedSlots)) {
            return false;
        }

        List<ConsolidatingSortPlan.Entry<ItemStack>> input = new ArrayList<>();
        for (int slot : requestedOrder) {
            ItemStack stack = inventory.getStackInSlot(slot);
            ItemStack copy = stack.copy();
            input.add(new ConsolidatingSortPlan.Entry<>(
                    copy,
                    copy.getCount(),
                    copy.getMaxStackSize(),
                    "",
                    ""));
        }

        List<ConsolidatingSortPlan.Entry<ItemStack>> packed = ConsolidatingSortPlan.createPresorted(
                input,
                inventory.getSlots(),
                inventory::getSlotLimit,
                ItemStack::isSameItemSameTags);
        if (packed == null || alreadyMatches(inventory, packed)) {
            return false;
        }

        Runnable contentsChanged = inventory.getOnContentsChanged();
        inventory.setOnContentsChanged(() -> {});
        try {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack replacement = slot < packed.size() ?
                        packed.get(slot).value().copyWithCount(packed.get(slot).count()) : ItemStack.EMPTY;
                inventory.setStackInSlot(slot, replacement);
            }
        } finally {
            inventory.setOnContentsChanged(contentsChanged);
        }
        contentsChanged.run();
        return true;
    }

    private static boolean alreadyMatches(CustomItemStackHandler inventory,
                                          List<ConsolidatingSortPlan.Entry<ItemStack>> packed) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack current = inventory.getStackInSlot(slot);
            if (slot >= packed.size()) {
                if (!current.isEmpty()) {
                    return false;
                }
                continue;
            }
            ConsolidatingSortPlan.Entry<ItemStack> expected = packed.get(slot);
            if (current.getCount() != expected.count() ||
                    !ItemStack.isSameItemSameTags(current, expected.value())) {
                return false;
            }
        }
        return true;
    }
}
