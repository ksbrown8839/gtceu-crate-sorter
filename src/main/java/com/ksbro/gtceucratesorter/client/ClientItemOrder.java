package com.ksbro.gtceucratesorter.client;

import com.ksbro.gtceucratesorter.GregTechCrateSorter;

import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class ClientItemOrder {

    private static final String IPN_MOD_ID = "inventoryprofilesnext";
    private static final String IPN_RULE_REGISTER =
            "org.anti_ad.mc.ipnext.item.rule.file.RuleFileRegister";
    private static final String IPN_VANILLA_ACCESSORS =
            "org.anti_ad.mc.ipnext.ingame.VanillaAccessorsKt";
    private static final String IPN_ITEM_TYPE = "org.anti_ad.mc.ipnext.item.ItemType";

    private static Comparator<ItemStack> ipnComparator;
    private static boolean ipnFailureLogged;

    private ClientItemOrder() {}

    static int[] orderedNonEmptySlots(CustomItemStackHandler inventory) {
        List<SlotEntry> entries = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                entries.add(new SlotEntry(slot, stack.copy()));
            }
        }

        Comparator<ItemStack> comparator = resolveIpnComparator();
        if (comparator != null) {
            try {
                entries.sort((left, right) -> comparator.compare(left.stack(), right.stack()));
                return entries.stream().mapToInt(SlotEntry::slot).toArray();
            } catch (RuntimeException | LinkageError exception) {
                logIpnFailure(exception);
            }
        }

        Comparator<ItemStack> fallback = vanillaCreativeComparator();
        entries.sort((left, right) -> fallback.compare(left.stack(), right.stack()));
        return entries.stream().mapToInt(SlotEntry::slot).toArray();
    }

    @SuppressWarnings("unchecked")
    private static Comparator<ItemStack> resolveIpnComparator() {
        if (!ModList.get().isLoaded(IPN_MOD_ID)) {
            return null;
        }
        if (ipnComparator != null) {
            return ipnComparator;
        }

        try {
            Class<?> registerClass = Class.forName(IPN_RULE_REGISTER);
            Object register = registerClass.getField("INSTANCE").get(null);
            Object rule = registerClass
                    .getMethod("getCustomRuleOrEmpty", String.class)
                    .invoke(register, "default");
            if (!(rule instanceof Comparator<?> rawComparator) ||
                    rule.getClass().getSimpleName().contains("EmptyRule")) {
                throw new IllegalStateException("Inventory Profiles Next default rule is unavailable");
            }

            Class<?> itemTypeClass = Class.forName(IPN_ITEM_TYPE);
            Method stackConverter = null;
            for (Method method : Class.forName(IPN_VANILLA_ACCESSORS).getMethods()) {
                if (Modifier.isStatic(method.getModifiers()) &&
                        method.getParameterCount() == 1 &&
                        method.getParameterTypes()[0] == ItemStack.class &&
                        method.getReturnType() == itemTypeClass) {
                    stackConverter = method;
                    break;
                }
            }
            if (stackConverter == null) {
                throw new NoSuchMethodException("Inventory Profiles Next ItemStack converter");
            }

            Comparator<Object> ruleComparator = (Comparator<Object>) rawComparator;
            Method converter = stackConverter;
            ipnComparator = (left, right) -> {
                try {
                    Object leftType = converter.invoke(null, left);
                    Object rightType = converter.invoke(null, right);
                    return ruleComparator.compare(leftType, rightType);
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException("Inventory Profiles Next comparison failed", exception);
                }
            };
            return ipnComparator;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logIpnFailure(exception);
            return null;
        }
    }

    private static Comparator<ItemStack> vanillaCreativeComparator() {
        Map<Item, Integer> creativeOrder = new IdentityHashMap<>();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.getConnection() != null && minecraft.player != null) {
            CreativeModeTabs.tryRebuildTabContents(
                    minecraft.getConnection().enabledFeatures(),
                    minecraft.player.hasPermissions(2),
                    minecraft.level.registryAccess());
        }

        int index = 0;
        for (ItemStack stack : CreativeModeTabs.searchTab().getDisplayItems()) {
            creativeOrder.putIfAbsent(stack.getItem(), index++);
        }

        return Comparator
                .comparingInt((ItemStack stack) ->
                        creativeOrder.getOrDefault(stack.getItem(), Integer.MAX_VALUE))
                .thenComparing(ClientItemOrder::registryName)
                .thenComparing(stack -> stack.hasTag() ? stack.getTag().toString() : "");
    }

    private static String registryName(ItemStack stack) {
        var name = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return name == null ? "" : name.toString();
    }

    private static void logIpnFailure(Throwable exception) {
        if (!ipnFailureLogged) {
            ipnFailureLogged = true;
            GregTechCrateSorter.LOGGER.warn(
                    "Could not use Inventory Profiles Next ordering; falling back to creative-tab ordering",
                    exception);
        }
    }

    private record SlotEntry(int slot, ItemStack stack) {}
}
