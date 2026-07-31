package com.ksbro.gtceucratesorter.client;

import com.ksbro.gtceucratesorter.GregTechCrateSorter;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationInventoryResolver;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationFilterPacket;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationInventoryFilter;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationStateRequestPacket;
import com.ksbro.gtceucratesorter.craftingstation.CraftingStationTabPacket;
import com.ksbro.gtceucratesorter.mixin.SlotPositionAccessor;
import com.ksbro.gtceucratesorter.network.CrateSorterNetwork;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import tfar.craftingstation.CraftingStationMenu;
import tfar.craftingstation.client.CraftingStationScreen;

import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;

public final class CraftingStationClientEvents {

    private static final int TAB_WIDTH = 22;
    private static final int TAB_HEIGHT = 28;
    private static final int TAB_SPACING = 21;
    private static final int PANEL_WIDTH = 124;
    private static final int PANEL_COMPACT_HEIGHT = 49;
    private static final int PANEL_FILTERED_ITEMS_HEIGHT = 122;
    private static final int FILTERED_ITEM_SLOT_SIZE = 18;
    private static final ResourceLocation SLOT_TEXTURE =
            new ResourceLocation(GregTechCrateSorter.MOD_ID, "textures/gui/slot.png");

    private CraftingStationClientEvents() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(CraftingStationClientEvents.class);
    }

    @SubscribeEvent
    public static void onScreenInitialized(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof CraftingStationScreen screen) {
            CraftingStationMenu menu = screen.getMenu();
            BlockPos stationPosition = menu.tileEntity.getBlockPos();
            CraftingStationClientState.beginScreen(stationPosition);
            CrateSorterNetwork.sendToServer(new CraftingStationStateRequestPacket(
                    menu.containerId,
                    stationPosition));
        }
    }

    @SubscribeEvent
    public static void onScreenClosed(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof CraftingStationScreen) {
            CraftingStationClientState.clear();
        }
    }

    @SubscribeEvent
    public static void onMouseButtonPressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof CraftingStationScreen screen) ||
                event.getButton() != 0 && event.getButton() != 1) {
            return;
        }

        if (handleFilterEditorClick(screen, event)) {
            event.setCanceled(true);
            return;
        }

        int tab = tabAt(screen, event.getMouseX(), event.getMouseY());
        if (tab < 0) {
            return;
        }

        CraftingStationMenu menu = screen.getMenu();
        Direction direction = CraftingStationInventoryResolver.directionForTab(menu, tab);
        if (direction == null) {
            return;
        }

        boolean configureFilter = event.getButton() == 1 && Screen.hasShiftDown();
        boolean togglePreferred = event.getButton() == 1 && !configureFilter;
        BlockPos stationPosition = menu.tileEntity.getBlockPos();
        CraftingStationClientState.noteTab(stationPosition, direction, togglePreferred);
        if (configureFilter) {
            CraftingStationClientState.toggleEditor(stationPosition, direction);
        } else {
            closeFilterEditor(screen);
        }
        CrateSorterNetwork.sendToServer(new CraftingStationTabPacket(
                menu.containerId,
                stationPosition,
                tab,
                togglePreferred));

        if (togglePreferred || configureFilter) {
            screen.changeContainer(tab);
            if (configureFilter &&
                    CraftingStationClientState.editorDirectionFor(stationPosition) != null) {
                hideFilteredInventorySlots(screen, direction);
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof CraftingStationScreen screen) {
            Direction editorDirection = CraftingStationClientState.editorDirectionFor(
                    screen.getMenu().tileEntity.getBlockPos());
            if (editorDirection != null) {
                hideFilteredInventorySlots(screen, editorDirection);
            }
        }
    }

    @SubscribeEvent
    public static void onScreenRendered(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof CraftingStationScreen screen)) {
            return;
        }

        CraftingStationMenu menu = screen.getMenu();
        Direction preferred =
                CraftingStationClientState.preferredFor(menu.tileEntity.getBlockPos());
        int preferredTab = CraftingStationInventoryResolver.tabForDirection(menu, preferred);
        if (preferredTab >= 0) {
            drawPreferredBookmark(event.getGuiGraphics(), screen, preferredTab);
        }
        for (int tab = 0; tab < menu.containerStarts.size(); tab++) {
            Direction direction = CraftingStationInventoryResolver.directionForTab(menu, tab);
            if (direction != null && CraftingStationClientState
                    .filterFor(menu.tileEntity.getBlockPos(), direction)
                    .isConfigured()) {
                drawFilterBadge(event.getGuiGraphics(), screen, tab);
            }
        }

        int hoveredTab = tabAt(screen, event.getMouseX(), event.getMouseY());
        if (hoveredTab >= 0) {
            boolean hoveringPreferred = hoveredTab == preferredTab;
            Component tooltip = Component.translatable(hoveringPreferred
                    ? "tooltip.gtceu_crate_sorter.crafting_station.clear_preferred"
                    : "tooltip.gtceu_crate_sorter.crafting_station.set_preferred");
            Direction hoveredDirection =
                    CraftingStationInventoryResolver.directionForTab(menu, hoveredTab);
            CraftingStationInventoryFilter hoveredFilter = hoveredDirection == null
                    ? CraftingStationInventoryFilter.UNRESTRICTED
                    : CraftingStationClientState.filterFor(
                            menu.tileEntity.getBlockPos(),
                            hoveredDirection);
            if (hoveredFilter.isConfigured()) {
                tooltip = tooltip.copy()
                        .append(Component.literal(" | "))
                        .append(Component.translatable(
                                "tooltip.gtceu_crate_sorter.crafting_station.filtered_tab",
                                Component.translatable(modeTranslation(hoveredFilter.mode()))));
            }
            event.getGuiGraphics().renderTooltip(
                    Minecraft.getInstance().font,
                    tooltip,
                    event.getMouseX(),
                    event.getMouseY());
        }

        Direction editorDirection =
                CraftingStationClientState.editorDirectionFor(menu.tileEntity.getBlockPos());
        if (editorDirection != null) {
            drawFilterEditor(
                    event.getGuiGraphics(),
                    screen,
                    editorDirection,
                    event.getMouseX(),
                    event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof CraftingStationScreen screen &&
                event.getKeyCode() == 256 &&
                CraftingStationClientState.editorDirectionFor(
                        screen.getMenu().tileEntity.getBlockPos()) != null) {
            closeFilterEditor(screen);
            event.setCanceled(true);
        }
    }

    private static int tabAt(CraftingStationScreen screen, double mouseX, double mouseY) {
        int tabCount = screen.getMenu().containerStarts.size();
        int tabY = screen.getGuiTop() - 22;
        for (int tab = 0; tab < tabCount; tab++) {
            int tabX = screen.getGuiLeft() - 128 + TAB_SPACING * tab;
            if (mouseX >= tabX && mouseX < tabX + TAB_WIDTH &&
                    mouseY >= tabY && mouseY < tabY + TAB_HEIGHT) {
                return tab;
            }
        }
        return -1;
    }

    private static void drawPreferredBookmark(GuiGraphics graphics, CraftingStationScreen screen, int tab) {
        int x = screen.getGuiLeft() - 128 + TAB_SPACING * tab;
        int y = screen.getGuiTop() - 22;
        int left = x + 14;
        int top = y + 1;
        graphics.fill(left, top, left + 7, top + 9, 0xFF4A1515);
        graphics.fill(left + 1, top, left + 6, top + 7, 0xFFB02E26);
        graphics.fill(left + 2, top + 1, left + 3, top + 6, 0xFFE05A47);
        graphics.fill(left + 1, top + 7, left + 3, top + 9, 0xFFB02E26);
        graphics.fill(left + 4, top + 7, left + 6, top + 9, 0xFFB02E26);
    }

    private static void drawFilterBadge(GuiGraphics graphics, CraftingStationScreen screen, int tab) {
        int x = screen.getGuiLeft() - 128 + TAB_SPACING * tab + 2;
        int y = screen.getGuiTop() - 20;
        graphics.fill(x, y, x + 6, y + 6, 0xFF30383A);
        graphics.fill(x + 1, y + 1, x + 5, y + 5, 0xFF6F8C8D);
        graphics.fill(x + 2, y + 2, x + 4, y + 4, 0xFFB4CDCE);
    }

    private static boolean handleFilterEditorClick(
            CraftingStationScreen screen,
            ScreenEvent.MouseButtonPressed.Pre event) {
        CraftingStationMenu menu = screen.getMenu();
        BlockPos stationPosition = menu.tileEntity.getBlockPos();
        Direction direction = CraftingStationClientState.editorDirectionFor(stationPosition);
        if (direction == null) {
            return false;
        }

        int panelX = screen.getGuiLeft() - 128;
        int panelY = screen.getGuiTop() + 10;
        int mouseX = (int) event.getMouseX();
        int mouseY = (int) event.getMouseY();
        if (inside(mouseX, mouseY, panelX + PANEL_WIDTH - 16, panelY + 5, 11, 11)) {
            closeFilterEditor(screen);
            return true;
        }

        CraftingStationInventoryFilter filter =
                CraftingStationClientState.filterFor(stationPosition, direction);
        int panelHeight = panelHeight(filter);
        if (inside(mouseX, mouseY, panelX + 8, panelY + 25, PANEL_WIDTH - 16, 18)) {
            CraftingStationInventoryFilter.Mode mode = event.getButton() == 1
                    ? filter.mode().previous()
                    : filter.mode().next();
            sendFilter(screen, direction, new CraftingStationInventoryFilter(mode, filter.items()));
            return true;
        }

        if (usesFilteredItems(filter.mode())) {
            int filteredItemsX = panelX + 35;
            int filteredItemsY = panelY + 61;
            for (int index = 0; index < CraftingStationInventoryFilter.MAX_FILTERED_ITEMS; index++) {
                int slotX = filteredItemsX + index % 3 * FILTERED_ITEM_SLOT_SIZE;
                int slotY = filteredItemsY + index / 3 * FILTERED_ITEM_SLOT_SIZE;
                if (!inside(
                        mouseX,
                        mouseY,
                        slotX,
                        slotY,
                        FILTERED_ITEM_SLOT_SIZE,
                        FILTERED_ITEM_SLOT_SIZE)) {
                    continue;
                }

                List<ResourceLocation> items = new ArrayList<>(filter.items());
                if (event.getButton() == 1) {
                    if (index < items.size()) {
                        items.remove(index);
                    }
                } else {
                    ItemStack carried = menu.getCarried();
                    if (!carried.isEmpty()) {
                        ResourceLocation item = BuiltInRegistries.ITEM.getKey(carried.getItem());
                        items.remove(item);
                        if (index < items.size()) {
                            items.set(index, item);
                        } else if (items.size() < CraftingStationInventoryFilter.MAX_FILTERED_ITEMS) {
                            items.add(item);
                        }
                    }
                }
                sendFilter(screen, direction, new CraftingStationInventoryFilter(filter.mode(), items));
                return true;
            }
        }

        return inside(mouseX, mouseY, panelX, panelY, PANEL_WIDTH, panelHeight);
    }

    private static void sendFilter(
            CraftingStationScreen screen,
            Direction direction,
            CraftingStationInventoryFilter filter) {
        CraftingStationMenu menu = screen.getMenu();
        BlockPos stationPosition = menu.tileEntity.getBlockPos();
        int tab = CraftingStationInventoryResolver.tabForDirection(menu, direction);
        if (tab < 0) {
            CraftingStationClientState.closeEditor();
            return;
        }
        CraftingStationClientState.updateFilter(stationPosition, direction, filter);
        CrateSorterNetwork.sendToServer(new CraftingStationFilterPacket(
                menu.containerId,
                stationPosition,
                tab,
                filter));
    }

    private static void drawFilterEditor(
            GuiGraphics graphics,
            CraftingStationScreen screen,
            Direction direction,
            int mouseX,
            int mouseY) {
        BlockPos stationPosition = screen.getMenu().tileEntity.getBlockPos();
        CraftingStationInventoryFilter filter =
                CraftingStationClientState.filterFor(stationPosition, direction);
        int x = screen.getGuiLeft() - 128;
        int y = screen.getGuiTop() + 10;
        int panelHeight = panelHeight(filter);

        graphics.fill(x, y, x + PANEL_WIDTH, y + panelHeight, 0xFF1E1E1E);
        graphics.fill(x + 2, y + 2, x + PANEL_WIDTH - 2, y + panelHeight - 2, 0xFFC6C6C6);
        graphics.fill(x + 4, y + 4, x + PANEL_WIDTH - 4, y + panelHeight - 4, 0xFF8B8B8B);
        graphics.fill(x + 5, y + 5, x + PANEL_WIDTH - 5, y + panelHeight - 5, 0xFFC6C6C6);

        graphics.drawString(
                Minecraft.getInstance().font,
                Component.translatable("gui.gtceu_crate_sorter.crafting_station.filter_title"),
                x + 8,
                y + 8,
                0xFF404040,
                false);
        graphics.drawString(Minecraft.getInstance().font, "x", x + PANEL_WIDTH - 14, y + 7, 0xFF404040, false);

        int buttonX = x + 8;
        int buttonY = y + 25;
        graphics.fill(buttonX, buttonY, buttonX + PANEL_WIDTH - 16, buttonY + 18, 0xFF373737);
        graphics.fill(buttonX + 1, buttonY + 1, buttonX + PANEL_WIDTH - 17, buttonY + 17, 0xFF8B8B8B);
        graphics.drawCenteredString(
                Minecraft.getInstance().font,
                Component.translatable(modeTranslation(filter.mode())),
                x + PANEL_WIDTH / 2,
                buttonY + 5,
                0xFFFFFFFF);

        if (usesFilteredItems(filter.mode())) {
            graphics.drawCenteredString(
                    Minecraft.getInstance().font,
                    Component.translatable(
                            "gui.gtceu_crate_sorter.crafting_station.filtered_items"),
                    x + PANEL_WIDTH / 2,
                    y + 49,
                    0xFF404040);

            int filteredItemsX = x + 35;
            int filteredItemsY = y + 61;
            for (int index = 0; index < CraftingStationInventoryFilter.MAX_FILTERED_ITEMS; index++) {
                int slotX = filteredItemsX + index % 3 * FILTERED_ITEM_SLOT_SIZE;
                int slotY = filteredItemsY + index / 3 * FILTERED_ITEM_SLOT_SIZE;
                graphics.blit(SLOT_TEXTURE, slotX, slotY, 0, 0, 18, 18, 18, 18);
                if (index < filter.items().size()) {
                    ItemStack filteredItem =
                            BuiltInRegistries.ITEM.get(filter.items().get(index)).getDefaultInstance();
                    graphics.renderItem(filteredItem, slotX + 1, slotY + 1);
                    graphics.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, 0x35FFFFFF);
                    if (inside(mouseX, mouseY, slotX, slotY, 18, 18)) {
                        graphics.renderTooltip(
                                Minecraft.getInstance().font,
                                filteredItem,
                                mouseX,
                                mouseY);
                    }
                } else if (inside(mouseX, mouseY, slotX, slotY, 18, 18)) {
                    graphics.renderTooltip(
                            Minecraft.getInstance().font,
                            Component.translatable(
                                    "tooltip.gtceu_crate_sorter.crafting_station.filter.filtered_item"),
                            mouseX,
                            mouseY);
                }
            }
        }

        if (inside(mouseX, mouseY, buttonX, buttonY, PANEL_WIDTH - 16, 18)) {
            graphics.renderTooltip(
                    Minecraft.getInstance().font,
                    Component.translatable(modeTooltipTranslation(filter.mode())),
                    mouseX,
                    mouseY);
        }
    }

    private static String modeTranslation(CraftingStationInventoryFilter.Mode mode) {
        return "gui.gtceu_crate_sorter.crafting_station.filter." +
                mode.name().toLowerCase(java.util.Locale.ROOT);
    }

    private static String modeTooltipTranslation(CraftingStationInventoryFilter.Mode mode) {
        return "tooltip.gtceu_crate_sorter.crafting_station.filter." +
                mode.name().toLowerCase(java.util.Locale.ROOT);
    }

    private static boolean usesFilteredItems(CraftingStationInventoryFilter.Mode mode) {
        return mode == CraftingStationInventoryFilter.Mode.WHITELIST ||
                mode == CraftingStationInventoryFilter.Mode.BLACKLIST;
    }

    private static int panelHeight(CraftingStationInventoryFilter filter) {
        return usesFilteredItems(filter.mode())
                ? PANEL_FILTERED_ITEMS_HEIGHT
                : PANEL_COMPACT_HEIGHT;
    }

    private static boolean inside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static void hideFilteredInventorySlots(
            CraftingStationScreen screen,
            Direction direction) {
        CraftingStationMenu menu = screen.getMenu();
        int tab = CraftingStationInventoryResolver.tabForDirection(menu, direction);
        if (tab < 0 || tab >= menu.containerStarts.size()) {
            closeFilterEditor(screen);
            return;
        }

        Pair<Integer, Integer> range = menu.containerStarts.get(tab);
        for (int index = range.getLeft(); index < range.getRight(); index++) {
            SlotPositionAccessor slot = (SlotPositionAccessor) menu.slots.get(index);
            slot.gtceuCrateSorter$setX(-10000);
            slot.gtceuCrateSorter$setY(-10000);
        }
    }

    private static void closeFilterEditor(CraftingStationScreen screen) {
        CraftingStationClientState.closeEditor();
        CraftingStationMenu menu = screen.getMenu();
        if (!menu.containerStarts.isEmpty()) {
            screen.changeContainer(menu.getCurrentContainer());
        }
    }
}
