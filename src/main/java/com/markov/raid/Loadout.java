package com.markov.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public class Loadout {
    public ListTag items = new ListTag();
    public int weight = 1;
    public int requiredRaids = 0;
    public long cooldown = GameTime.DAY;
    public boolean enabled = true;

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.put("items", items);
        t.putInt("weight", weight);
        t.putInt("requiredRaids", requiredRaids);
        t.putLong("cooldown", cooldown);
        t.putBoolean("enabled", enabled);
        return t;
    }

    static Loadout load(CompoundTag t) {
        Loadout l = new Loadout();
        l.items = t.getList("items", Tag.TAG_COMPOUND);
        l.weight = t.getInt("weight");
        l.requiredRaids = t.getInt("requiredRaids");
        l.cooldown = t.getLong("cooldown");
        l.enabled = t.getBoolean("enabled");
        return l;
    }
}
