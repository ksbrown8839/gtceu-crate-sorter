package com.ksbro.gtceucratesorter;

import com.ksbro.gtceucratesorter.client.CraftingStationClientEvents;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationCompatibility;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationServerEvents;
import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import org.slf4j.Logger;

@Mod(GregTechCrateSorter.MOD_ID)
public final class GregTechCrateSorter {

    public static final String MOD_ID = "gtceu_crate_sorter";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GregTechCrateSorter() {
        CrateSorterNetwork.register();
        if (ModList.get().isLoaded("craftingstation")) {
            CraftingStationCompatibility.verifyMixins();
            CrateSorterNetwork.registerCraftingStation();
            MinecraftForge.EVENT_BUS.register(CraftingStationServerEvents.class);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> CraftingStationClientEvents::register);
        }
    }
}
