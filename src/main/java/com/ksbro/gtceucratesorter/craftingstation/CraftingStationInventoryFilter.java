package com.ksbro.gtceucratesorter.craftingstation;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record CraftingStationInventoryFilter(Mode mode, List<ResourceLocation> items) {

    public static final int MAX_FILTERED_ITEMS = 9;
    public static final CraftingStationInventoryFilter UNRESTRICTED =
            new CraftingStationInventoryFilter(Mode.UNRESTRICTED, List.of());

    public CraftingStationInventoryFilter {
        mode = mode == null ? Mode.UNRESTRICTED : mode;
        LinkedHashSet<ResourceLocation> normalized = new LinkedHashSet<>();
        if (items != null) {
            items.stream()
                    .filter(java.util.Objects::nonNull)
                    .limit(MAX_FILTERED_ITEMS)
                    .forEach(normalized::add);
        }
        items = List.copyOf(normalized);
    }

    public boolean isConfigured() {
        return mode != Mode.UNRESTRICTED;
    }

    public boolean allows(ItemStack stack, Collection<ItemStack> targetContents) {
        if (stack.isEmpty()) {
            return false;
        }

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Set<ResourceLocation> contentIds = new LinkedHashSet<>();
        for (ItemStack content : targetContents) {
            if (!content.isEmpty()) {
                contentIds.add(BuiltInRegistries.ITEM.getKey(content.getItem()));
            }
        }
        return allows(itemId, stack.getMaxStackSize(), contentIds);
    }

    boolean allows(ResourceLocation itemId, int maximumStackSize, Set<ResourceLocation> targetContents) {
        return switch (mode) {
            case UNRESTRICTED -> true;
            case WHITELIST -> items.contains(itemId);
            case BLACKLIST -> !items.contains(itemId);
            case MATCH_CONTENTS -> targetContents.contains(itemId);
            case TOOLS_AND_EQUIPMENT -> maximumStackSize == 1;
        };
    }

    public enum Mode {
        UNRESTRICTED,
        WHITELIST,
        BLACKLIST,
        MATCH_CONTENTS,
        TOOLS_AND_EQUIPMENT;

        public Mode next() {
            Mode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        public Mode previous() {
            Mode[] values = values();
            return values[(ordinal() + values.length - 1) % values.length];
        }
    }
}
