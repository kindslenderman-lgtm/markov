package com.markov.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 장비 세트 저장, 지급, 회수. 지급품에는 표시를 붙여 전리품과 구분 */
public final class Gear {
    private static final String ISSUED = "MarkovIssued";

    public static ListTag capture(ServerPlayer p) {
        ListTag list = new ListTag();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.putInt("slot", i);
            t.put("item", s.save(new CompoundTag()));
            list.add(t);
        }
        return list;
    }

    public static void give(ServerPlayer p, Loadout l, boolean issued) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < l.items.size(); i++) {
            CompoundTag t = l.items.getCompound(i);
            ItemStack s = ItemStack.of(t.getCompound("item").copy());
            if (s.isEmpty()) continue;
            if (issued) s.getOrCreateTag().putBoolean(ISSUED, true);
            else if (s.hasTag()) s.getTag().remove(ISSUED);
            int slot = t.getInt("slot");
            if (slot < inv.getContainerSize() && inv.getItem(slot).isEmpty()) inv.setItem(slot, s);
            else if (!inv.add(s)) p.drop(s, false);
        }
        p.inventoryMenu.broadcastChanges();
    }

    public static void reclaim(ServerPlayer p) {
        strip(p.getInventory());
        strip(p.inventoryMenu.getCraftSlots());
        if (isIssued(p.containerMenu.getCarried())) p.containerMenu.setCarried(ItemStack.EMPTY);
        p.inventoryMenu.broadcastChanges();
    }

    private static void strip(Container c) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (isIssued(c.getItem(i))) c.setItem(i, ItemStack.EMPTY);
        }
    }

    private static boolean isIssued(ItemStack s) {
        return s.hasTag() && s.getTag().getBoolean(ISSUED);
    }
}
