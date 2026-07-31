package com.ksbro.gtceucratesorter.craftingstation;

import com.ksbro.gtceucratesorter.GregTechCrateSorter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CraftingStationPreferenceData extends SavedData {

    private static final String DATA_NAME = GregTechCrateSorter.MOD_ID + "_crafting_station_preferences";
    private static final String ENTRIES_TAG = "entries";
    private static final String POSITION_TAG = "position";
    private static final String PREFERRED_TAG = "preferred";
    private static final String LAST_VIEWED_TAG = "last_viewed";
    private static final String PLAYER_TAG = "player";
    private static final String DIRECTION_TAG = "direction";
    private static final String FILTERS_TAG = "filters";
    private static final String MODE_TAG = "mode";
    private static final String ITEMS_TAG = "items";

    private final Map<Long, Direction> preferredInventories = new HashMap<>();
    private final Map<Long, Map<UUID, Direction>> lastViewedInventories = new HashMap<>();
    private final Map<Long, EnumMap<Direction, CraftingStationInventoryFilter>> inventoryFilters =
            new HashMap<>();

    public CraftingStationPreferenceData() {}

    CraftingStationPreferenceData(CompoundTag tag) {
        ListTag serializedEntries = tag.getList(ENTRIES_TAG, Tag.TAG_COMPOUND);
        for (int index = 0; index < serializedEntries.size(); index++) {
            CompoundTag serializedEntry = serializedEntries.getCompound(index);
            long position = serializedEntry.getLong(POSITION_TAG);
            Direction preferred = readDirection(serializedEntry, PREFERRED_TAG);
            if (preferred != null) {
                preferredInventories.put(position, preferred);
            }

            ListTag lastViewed = serializedEntry.getList(LAST_VIEWED_TAG, Tag.TAG_COMPOUND);
            for (int lastIndex = 0; lastIndex < lastViewed.size(); lastIndex++) {
                CompoundTag serializedLastViewed = lastViewed.getCompound(lastIndex);
                if (!serializedLastViewed.hasUUID(PLAYER_TAG)) {
                    continue;
                }
                Direction direction = readDirection(serializedLastViewed, DIRECTION_TAG);
                if (direction != null) {
                    lastViewedInventories
                            .computeIfAbsent(position, ignored -> new HashMap<>())
                            .put(serializedLastViewed.getUUID(PLAYER_TAG), direction);
                }
            }

            ListTag serializedFilters = serializedEntry.getList(FILTERS_TAG, Tag.TAG_COMPOUND);
            for (int filterIndex = 0; filterIndex < serializedFilters.size(); filterIndex++) {
                CompoundTag serializedFilter = serializedFilters.getCompound(filterIndex);
                Direction direction = readDirection(serializedFilter, DIRECTION_TAG);
                CraftingStationInventoryFilter.Mode mode = readMode(serializedFilter);
                if (direction == null) {
                    continue;
                }

                List<ResourceLocation> items = serializedFilter.getList(ITEMS_TAG, Tag.TAG_STRING)
                        .stream()
                        .map(Tag::getAsString)
                        .map(ResourceLocation::tryParse)
                        .filter(java.util.Objects::nonNull)
                        .limit(CraftingStationInventoryFilter.MAX_FILTERED_ITEMS)
                        .toList();
                CraftingStationInventoryFilter filter =
                        new CraftingStationInventoryFilter(mode, items);
                if (filter.isConfigured() || !filter.items().isEmpty()) {
                    inventoryFilters
                            .computeIfAbsent(position, ignored -> new EnumMap<>(Direction.class))
                            .put(direction, filter);
                }
            }
        }
    }

    public static CraftingStationPreferenceData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                CraftingStationPreferenceData::new,
                CraftingStationPreferenceData::new,
                DATA_NAME);
    }

    public Entry get(BlockPos stationPosition, UUID playerId) {
        long position = stationPosition.asLong();
        Direction lastViewed = lastViewedInventories
                .getOrDefault(position, Map.of())
                .get(playerId);
        return new Entry(preferredInventories.get(position), lastViewed);
    }

    public @Nullable Direction getPreferred(BlockPos stationPosition) {
        return preferredInventories.get(stationPosition.asLong());
    }

    public CraftingStationInventoryFilter getFilter(BlockPos stationPosition, Direction direction) {
        Map<Direction, CraftingStationInventoryFilter> filters =
                inventoryFilters.get(stationPosition.asLong());
        return filters == null
                ? CraftingStationInventoryFilter.UNRESTRICTED
                : filters.getOrDefault(direction, CraftingStationInventoryFilter.UNRESTRICTED);
    }

    public Map<Direction, CraftingStationInventoryFilter> getFilters(BlockPos stationPosition) {
        EnumMap<Direction, CraftingStationInventoryFilter> filters =
                inventoryFilters.get(stationPosition.asLong());
        return filters == null ? Map.of() : Map.copyOf(filters);
    }

    public Entry rememberLastViewed(BlockPos stationPosition, UUID playerId, Direction direction) {
        long position = stationPosition.asLong();
        lastViewedInventories
                .computeIfAbsent(position, ignored -> new HashMap<>())
                .put(playerId, direction);
        setDirty();
        return get(stationPosition, playerId);
    }

    public Entry togglePreferred(BlockPos stationPosition, UUID playerId, Direction direction) {
        long position = stationPosition.asLong();
        if (preferredInventories.get(position) == direction) {
            preferredInventories.remove(position);
        } else {
            preferredInventories.put(position, direction);
        }
        lastViewedInventories
                .computeIfAbsent(position, ignored -> new HashMap<>())
                .put(playerId, direction);
        setDirty();
        return get(stationPosition, playerId);
    }

    public void setFilter(
            BlockPos stationPosition,
            Direction direction,
            CraftingStationInventoryFilter filter) {
        long position = stationPosition.asLong();
        if (filter == null || !filter.isConfigured() && filter.items().isEmpty()) {
            EnumMap<Direction, CraftingStationInventoryFilter> filters = inventoryFilters.get(position);
            if (filters != null) {
                filters.remove(direction);
                if (filters.isEmpty()) {
                    inventoryFilters.remove(position);
                }
            }
        } else {
            inventoryFilters
                    .computeIfAbsent(position, ignored -> new EnumMap<>(Direction.class))
                    .put(direction, filter);
        }
        setDirty();
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        ListTag serializedEntries = new ListTag();
        java.util.Set<Long> positions = new java.util.HashSet<>(preferredInventories.keySet());
        positions.addAll(lastViewedInventories.keySet());
        positions.addAll(inventoryFilters.keySet());
        positions.forEach(position -> {
            CompoundTag serializedEntry = new CompoundTag();
            serializedEntry.putLong(POSITION_TAG, position);
            writeDirection(serializedEntry, PREFERRED_TAG, preferredInventories.get(position));

            ListTag serializedLastViewed = new ListTag();
            lastViewedInventories.getOrDefault(position, Map.of()).forEach((playerId, direction) -> {
                CompoundTag playerEntry = new CompoundTag();
                playerEntry.putUUID(PLAYER_TAG, playerId);
                writeDirection(playerEntry, DIRECTION_TAG, direction);
                serializedLastViewed.add(playerEntry);
            });
            serializedEntry.put(LAST_VIEWED_TAG, serializedLastViewed);

            ListTag serializedFilters = new ListTag();
            inventoryFilters.getOrDefault(position, new EnumMap<>(Direction.class))
                    .forEach((direction, filter) -> {
                        CompoundTag filterEntry = new CompoundTag();
                        writeDirection(filterEntry, DIRECTION_TAG, direction);
                        filterEntry.putString(MODE_TAG, filter.mode().name());
                        ListTag serializedItems = new ListTag();
                        filter.items().forEach(item ->
                                serializedItems.add(StringTag.valueOf(item.toString())));
                        filterEntry.put(ITEMS_TAG, serializedItems);
                        serializedFilters.add(filterEntry);
                    });
            serializedEntry.put(FILTERS_TAG, serializedFilters);
            serializedEntries.add(serializedEntry);
        });
        tag.put(ENTRIES_TAG, serializedEntries);
        return tag;
    }

    private static void writeDirection(CompoundTag tag, String key, @Nullable Direction direction) {
        if (direction != null) {
            tag.putByte(key, (byte) direction.get3DDataValue());
        }
    }

    private static @Nullable Direction readDirection(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_BYTE)) {
            return null;
        }
        int value = tag.getByte(key);
        return value >= 0 && value < Direction.values().length ? Direction.from3DDataValue(value) : null;
    }

    private static CraftingStationInventoryFilter.Mode readMode(CompoundTag tag) {
        if (!tag.contains(MODE_TAG, Tag.TAG_STRING)) {
            return CraftingStationInventoryFilter.Mode.UNRESTRICTED;
        }
        try {
            return CraftingStationInventoryFilter.Mode.valueOf(tag.getString(MODE_TAG));
        } catch (IllegalArgumentException ignored) {
            return CraftingStationInventoryFilter.Mode.UNRESTRICTED;
        }
    }

    public record Entry(@Nullable Direction preferred, @Nullable Direction lastViewed) {
    }
}
