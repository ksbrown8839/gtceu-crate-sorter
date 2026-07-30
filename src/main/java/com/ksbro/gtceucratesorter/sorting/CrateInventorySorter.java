package com.ksbro.gtceucratesorter.sorting;

import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

public final class CrateInventorySorter {

    private CrateInventorySorter() {}

    public static boolean sort(CustomItemStackHandler inventory) {
        List<ConsolidatingSortPlan.Entry<ItemStack>> input = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                ItemStack copy = stack.copy();
                input.add(new ConsolidatingSortPlan.Entry<>(
                        copy,
                        copy.getCount(),
                        copy.getMaxStackSize(),
                        registryName(copy),
                        tagValue(copy)));
            }
        }

        List<ConsolidatingSortPlan.Entry<ItemStack>> packed = ConsolidatingSortPlan.create(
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

    private static String registryName(ItemStack stack) {
        ResourceLocation name = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return name == null ? "" : name.toString();
    }

    private static String tagValue(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().toString() : "";
    }
}
