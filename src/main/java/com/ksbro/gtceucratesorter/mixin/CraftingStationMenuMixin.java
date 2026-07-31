package com.ksbro.gtceucratesorter.mixin;

import com.ksbro.gtceucratesorter.craftingstation.CraftingStationInventoryResolver;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationMenuView;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import tfar.craftingstation.CraftingStationMenu;

import java.util.List;

@Mixin(value = CraftingStationMenu.class, remap = false)
public abstract class CraftingStationMenuMixin implements CraftingStationMenuView {

    @Unique
    private boolean gtceuCrateSorter$returningCraftingGridItems;

    @Shadow
    private List<BlockEntity> tileEntities;

    @Shadow
    protected abstract boolean mergeItemStackRefill(ItemStack stack, int startIndex, int endIndex);

    @Shadow
    protected abstract boolean mergeItemStackMove(ItemStack stack, int startIndex, int endIndex);

    @Override
    public List<BlockEntity> gtceuCrateSorter$getTileEntities() {
        return tileEntities;
    }

    @Inject(method = "clearInputSlot", at = @At("HEAD"))
    private void gtceuCrateSorter$beginClearRouting(
            net.minecraft.world.entity.player.Player player,
            int index,
            boolean toSideInventories,
            CallbackInfo callback) {
        gtceuCrateSorter$returningCraftingGridItems =
                toSideInventories && index > 0 && index < 10;
    }

    @Inject(method = "clearInputSlot", at = @At("RETURN"))
    private void gtceuCrateSorter$endClearRouting(
            net.minecraft.world.entity.player.Player player,
            int index,
            boolean toSideInventories,
            CallbackInfo callback) {
        gtceuCrateSorter$returningCraftingGridItems = false;
    }

    @Redirect(
            method = "handleTransferWithSides",
            at = @At(
                    value = "INVOKE",
                    target = "Ltfar/craftingstation/CraftingStationMenu;refillSideInventory(Lnet/minecraft/world/item/ItemStack;)Z",
                    ordinal = 1))
    private boolean gtceuCrateSorter$sendCraftingGridShiftClickToPlayerFirst(
            CraftingStationMenu menu,
            ItemStack stack) {
        return false;
    }

    @Inject(method = "refillSideInventory", at = @At("HEAD"), cancellable = true)
    private void gtceuCrateSorter$preferInventoryForRefill(
            ItemStack stack,
            CallbackInfoReturnable<Boolean> callback) {
        if (!gtceuCrateSorter$returningCraftingGridItems) {
            return;
        }

        CraftingStationMenu menu = (CraftingStationMenu) (Object) this;
        CraftingStationInventoryResolver.InsertionPlan plan =
                CraftingStationInventoryResolver.insertionPlan(menu, stack);
        if (plan == null) {
            return;
        }

        boolean changed = false;
        for (CraftingStationInventoryResolver.SlotRange range : plan.prioritized()) {
            if (stack.isEmpty()) {
                break;
            }
            changed |= mergeItemStackRefill(stack, range.startInclusive(), range.endExclusive());
            if (!stack.isEmpty()) {
                changed |= mergeItemStackMove(stack, range.startInclusive(), range.endExclusive());
            }
        }
        for (CraftingStationInventoryResolver.SlotRange range : plan.fallback()) {
            if (stack.isEmpty()) {
                break;
            }
            changed |= mergeItemStackRefill(stack, range.startInclusive(), range.endExclusive());
        }
        callback.setReturnValue(changed);
    }

    @Inject(method = "moveToSideInventory", at = @At("HEAD"), cancellable = true)
    private void gtceuCrateSorter$preferInventoryForEmptySlots(
            ItemStack stack,
            CallbackInfoReturnable<Boolean> callback) {
        if (!gtceuCrateSorter$returningCraftingGridItems) {
            return;
        }

        CraftingStationMenu menu = (CraftingStationMenu) (Object) this;
        CraftingStationInventoryResolver.InsertionPlan plan =
                CraftingStationInventoryResolver.insertionPlan(menu, stack);
        if (plan == null) {
            return;
        }

        boolean changed = false;
        for (CraftingStationInventoryResolver.SlotRange range :
                java.util.stream.Stream.concat(
                                plan.prioritized().stream(),
                                plan.fallback().stream())
                        .toList()) {
            if (stack.isEmpty()) {
                break;
            }
            changed |= mergeItemStackRefill(stack, range.startInclusive(), range.endExclusive());
            if (!stack.isEmpty()) {
                changed |= mergeItemStackMove(stack, range.startInclusive(), range.endExclusive());
            }
        }
        callback.setReturnValue(changed);
    }

}
