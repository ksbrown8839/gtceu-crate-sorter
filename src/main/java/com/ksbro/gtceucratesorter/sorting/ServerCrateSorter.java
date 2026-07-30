package com.ksbro.gtceucratesorter.sorting;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.machine.storage.CrateMachine;
import com.lowdragmc.lowdraglib.gui.modular.ModularUIContainer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ServerCrateSorter {

    private static final double MAXIMUM_DISTANCE_SQUARED = 64.0;

    private ServerCrateSorter() {}

    public static void handle(ServerPlayer player, int containerId, BlockPos expectedPos, int[] slotOrder) {
        if (player.containerMenu.containerId != containerId ||
                !player.containerMenu.stillValid(player) ||
                !player.containerMenu.getCarried().isEmpty() ||
                !(player.containerMenu instanceof ModularUIContainer menu) ||
                !(menu.getModularUI().holder instanceof CrateMachine crate) ||
                !crate.getPos().equals(expectedPos) ||
                player.distanceToSqr(
                        expectedPos.getX() + 0.5,
                        expectedPos.getY() + 0.5,
                        expectedPos.getZ() + 0.5) > MAXIMUM_DISTANCE_SQUARED) {
            return;
        }

        BlockEntity blockEntity = player.level().getBlockEntity(expectedPos);
        if (!(blockEntity instanceof IMachineBlockEntity machineBlockEntity) ||
                machineBlockEntity.getMetaMachine() != crate) {
            return;
        }

        CrateInventorySorter.sort(crate.inventory.storage, slotOrder);
    }
}
