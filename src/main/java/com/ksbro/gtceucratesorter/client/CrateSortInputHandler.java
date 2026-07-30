package com.ksbro.gtceucratesorter.client;

import com.ksbro.gtceucratesorter.GregTechCrateSorter;
import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;
import com.ksbro.gtceucratesorter.network.SortCratePacket;

import com.gregtechceu.gtceu.common.machine.storage.CrateMachine;
import com.lowdragmc.lowdraglib.gui.modular.ModularUIGuiContainer;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = GregTechCrateSorter.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CrateSortInputHandler {

    private CrateSortInputHandler() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButtonPressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_MIDDLE ||
                !(event.getScreen() instanceof ModularUIGuiContainer screen) ||
                !(screen.modularUI.holder instanceof CrateMachine crate) ||
                !screen.getMenu().getCarried().isEmpty()) {
            return;
        }

        boolean overCrateSlot = screen.modularUI.getFlatVisibleWidgetCollection().stream()
                .filter(SlotWidget.class::isInstance)
                .map(SlotWidget.class::cast)
                .anyMatch(slot -> !slot.isPlayerContainer &&
                        slot.isMouseOverElement(event.getMouseX(), event.getMouseY()));

        if (!overCrateSlot) {
            return;
        }

        int[] slotOrder = ClientItemOrder.orderedNonEmptySlots(crate.inventory.storage);
        CrateSorterNetwork.sendToServer(new SortCratePacket(
                screen.getMenu().containerId,
                crate.getPos(),
                slotOrder));
        event.setCanceled(true);
    }
}
