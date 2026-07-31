package com.ksbro.gtceucratesorter.craftingstation;

import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import tfar.craftingstation.CraftingStationMenu;

public final class CraftingStationServerEvents {

    private CraftingStationServerEvents() {}

    @SubscribeEvent
    public static void onContainerOpened(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) ||
                !(event.getContainer() instanceof CraftingStationMenu menu)) {
            return;
        }

        sendState(
                player,
                menu,
                CraftingStationPreferenceData.get(player.serverLevel()));
    }

    public static void sendState(
            ServerPlayer player,
            CraftingStationMenu menu,
            CraftingStationPreferenceData data) {
        CraftingStationPreferenceData.Entry preference =
                data.get(menu.tileEntity.getBlockPos(), player.getUUID());
        CrateSorterNetwork.sendToPlayer(
                player,
                new CraftingStationPreferenceStatePacket(
                        menu.tileEntity.getBlockPos(),
                        preference.preferred(),
                        preference.lastViewed(),
                        data.getFilters(menu.tileEntity.getBlockPos())));
    }

    public static void syncViewers(
            CraftingStationMenu sourceMenu,
            CraftingStationPreferenceData data) {
        MinecraftServer server = sourceMenu.world.getServer();
        if (server == null) {
            return;
        }
        server.getPlayerList().getPlayers().stream()
                .filter(viewer -> viewer.containerMenu instanceof CraftingStationMenu viewerMenu &&
                        viewerMenu.tileEntity == sourceMenu.tileEntity)
                .forEach(viewer -> sendState(viewer, sourceMenu, data));
    }
}
