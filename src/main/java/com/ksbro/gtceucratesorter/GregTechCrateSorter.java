package com.ksbro.gtceucratesorter;

import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;

import org.slf4j.Logger;

@Mod(GregTechCrateSorter.MOD_ID)
public final class GregTechCrateSorter {

    public static final String MOD_ID = "gtceu_crate_sorter";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GregTechCrateSorter() {
        CrateSorterNetwork.register();
    }
}
