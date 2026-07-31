package com.ksbro.gtceucratesorter.craftingstation;

import com.ksbro.gtceucratesorter.GregTechCrateSorter;

public final class CraftingStationCompatibility {

    private static final String MENU_CLASS = "tfar.craftingstation.CraftingStationMenu";
    private static final String RESULT_SLOT_CLASS = "tfar.craftingstation.slot.SlotFastCraft";

    private CraftingStationCompatibility() {}

    public static void verifyMixins() {
        try {
            ClassLoader classLoader = CraftingStationCompatibility.class.getClassLoader();
            Class<?> menuClass = Class.forName(MENU_CLASS, false, classLoader);
            Class<?> resultSlotClass = Class.forName(RESULT_SLOT_CLASS, false, classLoader);
            if (!CraftingStationMenuView.class.isAssignableFrom(menuClass)) {
                throw new IllegalStateException("Crafting Station menu mixin was not applied");
            }
            if (!SlotFastCraftPreferenceMarker.class.isAssignableFrom(resultSlotClass)) {
                throw new IllegalStateException("Crafting Station result-slot preference mixin was not applied");
            }
            GregTechCrateSorter.LOGGER.info(
                    "Enabled Crafting Station inventory-routing integration for Crafting Station Improved 1.3.2");
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException(
                    "Crafting Station Improved was reported as loaded but its supported classes were unavailable",
                    exception);
        }
    }
}
