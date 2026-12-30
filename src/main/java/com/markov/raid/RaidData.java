package com.markov.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.TreeMap;

/** 월드에 저장되는 데이터 (싱글플레이 기준) */
public class RaidData extends SavedData {
    // 설정: 시간선이 회귀해도 유지
    public final Map<String, Loadout> pmc = new TreeMap<>();
    public final Map<String, Loadout> scav = new TreeMap<>();
    public CompoundTag maps = new CompoundTag();   // id -> 맵 설정
    private boolean presets;
    public CompoundTag lobby = new CompoundTag();  // 귀환 위치
    public CompoundTag hooks = new CompoundTag();  // pmc_start 등 -> 커맨드
    // 회차 데이터: reset()에서 초기화
    public long loopStart = -1;
    public long pmcReadyAt;
    public int pmcRaids;
    public boolean pmcLocked;
    public boolean expired;
    // 진행 중인 습격
    public String raid = "";   // "", "pmc", "scav"
    public String map = "";
    public long raidEndsAt;
    public long raidCooldown;
    public int ending;         // 0보다 크면 종료 처리 대기 틱
    public String extract = "";
    public int extractTicks;

    public static RaidData get(MinecraftServer server) {
        RaidData d = server.overworld().getDataStorage().computeIfAbsent(RaidData::load, RaidData::new, "markovraid");
        if (!d.presets) {
            Presets.add(d.maps);
            d.presets = true;
            d.setDirty();
        }
        if (d.loopStart < 0) {
            d.loopStart = GameTime.now(server);
            d.setDirty();
        }
        return d;
    }

    public Map<String, Loadout> sets(String type) {
        return type.equals("pmc") ? pmc : scav;
    }

    public void clearRaid() {
        raid = "";
        map = "";
        ending = 0;
        extract = "";
        extractTicks = 0;
        setDirty();
    }

    public void reset(long now) {
        loopStart = now;
        pmcReadyAt = 0;
        pmcRaids = 0;
        pmcLocked = false;
        expired = false;
        clearRaid();
    }

    private static RaidData load(CompoundTag t) {
        RaidData d = new RaidData();
        for (String type : new String[]{"pmc", "scav"}) {
            CompoundTag sets = t.getCompound(type);
            for (String name : sets.getAllKeys()) d.sets(type).put(name, Loadout.load(sets.getCompound(name)));
        }
        d.maps = t.getCompound("maps");
        d.presets = t.getBoolean("presets");
        d.lobby = t.getCompound("lobby");
        d.hooks = t.getCompound("hooks");
        d.loopStart = t.getLong("loopStart");
        d.pmcReadyAt = t.getLong("pmcReadyAt");
        d.pmcRaids = t.getInt("pmcRaids");
        d.pmcLocked = t.getBoolean("pmcLocked");
        d.expired = t.getBoolean("expired");
        d.raid = t.getString("raid");
        d.map = t.getString("map");
        d.raidEndsAt = t.getLong("raidEndsAt");
        d.raidCooldown = t.getLong("raidCooldown");
        d.ending = t.getInt("ending");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        for (String type : new String[]{"pmc", "scav"}) {
            CompoundTag sets = new CompoundTag();
            sets(type).forEach((name, l) -> sets.put(name, l.save()));
            t.put(type, sets);
        }
        t.put("maps", maps);
        t.putBoolean("presets", presets);
        t.put("lobby", lobby);
        t.put("hooks", hooks);
        t.putLong("loopStart", loopStart);
        t.putLong("pmcReadyAt", pmcReadyAt);
        t.putInt("pmcRaids", pmcRaids);
        t.putBoolean("pmcLocked", pmcLocked);
        t.putBoolean("expired", expired);
        t.putString("raid", raid);
        t.putString("map", map);
        t.putLong("raidEndsAt", raidEndsAt);
        t.putLong("raidCooldown", raidCooldown);
        t.putInt("ending", ending);
        return t;
    }
}
