package com.ksbro.gtceucratesorter;

import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;

import net.minecraftforge.fml.common.Mod;

@Mod(GregTechCrateSorter.MOD_ID)
public final class GregTechCrateSorter {

    public static final String MOD_ID = "gtceu_crate_sorter";

    public GregTechCrateSorter() {
        CrateSorterNetwork.register();
    }
}
