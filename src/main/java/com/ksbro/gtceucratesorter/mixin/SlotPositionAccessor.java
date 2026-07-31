package com.ksbro.gtceucratesorter.mixin;

import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Slot.class)
public interface SlotPositionAccessor {

    @Accessor(value = "f_40220_", remap = false)
    void gtceuCrateSorter$setX(int x);

    @Accessor(value = "f_40221_", remap = false)
    void gtceuCrateSorter$setY(int y);
}
