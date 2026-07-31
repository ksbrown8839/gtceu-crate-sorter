package com.ksbro.gtceucratesorter.mixin;

import com.ksbro.gtceucratesorter.craftingstation.CraftingStationInventoryResolver;
import com.ksbro.gtceucratesorter.craftingstation.SlotFastCraftPreferenceMarker;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import tfar.craftingstation.CraftingStationMenu;
import tfar.craftingstation.slot.SlotFastCraft;

@Mixin(value = SlotFastCraft.class, remap = false)
public abstract class SlotFastCraftMixin implements SlotFastCraftPreferenceMarker {

    @Shadow
    @Final
    private CraftingStationMenu container;

    @Redirect(
            method = { "onTake", "m_142406_" },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/NonNullList;get(I)Ljava/lang/Object;"))
    private Object gtceuCrateSorter$searchPreferredInventoryFirst(NonNullList<Slot> slots, int logicalIndex) {
        int physicalIndex = CraftingStationInventoryResolver.preferredFirstSlotIndex(container, logicalIndex);
        return slots.get(physicalIndex);
    }
}
