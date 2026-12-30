package com.markov.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class Raids {
    /** 성공하면 null, 실패하면 이유 */
    public static String start(ServerPlayer p, String type, String mapId) {
        RaidData d = RaidData.get(p.server);
        long now = GameTime.now(p.server);
        boolean isPmc = type.equals("pmc");
        if (d.expired) return "100일이 지났습니다";
        if (!d.raid.isEmpty()) return "이미 습격 중입니다";
        if (isPmc && d.pmcLocked) return "PMC 원정은 더 이상 할 수 없습니다";
        if (isPmc && now < d.pmcReadyAt) return "재출격까지 인게임 " + GameTime.format(d.pmcReadyAt - now);
        if (!d.maps.contains(mapId)) return "없는 맵입니다";
        if (d.maps.getCompound(mapId).getBoolean("locked")) return "아직 갈 수 없는 지역입니다";
        if (d.lobby.isEmpty()) return "귀환 위치가 없습니다. /markov lobby set";

        List<Map.Entry<String, Loadout>> pool = d.sets(type).entrySet().stream()
                .filter(e -> e.getValue().enabled && e.getValue().weight > 0)
                .filter(e -> !isPmc || d.pmcRaids >= e.getValue().requiredRaids)
                .toList();
        if (pool.isEmpty()) return "지급할 수 있는 " + type + " 장비 세트가 없습니다";

        CompoundTag map = d.maps.getCompound(mapId);
        CompoundTag spawn = pickSpawn(p, map, type);
        if (spawn == null) spawn = pickSpawn(p, map, "backup");
        if (spawn == null) return "사용할 수 있는 스폰 지점이 없습니다";

        int roll = p.getRandom().nextInt(pool.stream().mapToInt(e -> e.getValue().weight).sum());
        Loadout picked = pool.get(0).getValue();
        for (Map.Entry<String, Loadout> e : pool) {
            roll -= e.getValue().weight;
            if (roll < 0) {
                picked = e.getValue();
                break;
            }
        }
        d.raid = type;
        d.map = mapId;
        d.raidEndsAt = now + map.getLong("limit");
        d.raidCooldown = picked.cooldown;
        d.setDirty();
        Places.teleport(p, spawn);
        Gear.give(p, picked, isPmc);
        hook(p, type + "_start");
        return null;
    }

    private static CompoundTag pickSpawn(ServerPlayer p, CompoundTag map, String key) {
        ListTag list = map.getList(key, Tag.TAG_COMPOUND);
        List<CompoundTag> spawns = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) spawns.add(list.getCompound(i));
        Collections.shuffle(spawns);
        for (CompoundTag s : spawns) if (Places.usable(p, s)) return s;
        return null;
    }

    /** 탈출, 시간 초과, 사망 후, 강제 종료 */
    public static void end(ServerPlayer p, String reason) {
        RaidData d = RaidData.get(p.server);
        if (d.raid.isEmpty()) return;
        String type = d.raid;
        if (type.equals("pmc")) {
            Gear.reclaim(p);
            d.pmcRaids++;
            d.pmcReadyAt = GameTime.now(p.server) + d.raidCooldown;
        }
        d.clearRaid();
        Places.teleport(p, d.lobby);
        hook(p, type + "_end");
        p.displayClientMessage(Component.literal("습격 종료: " + reason), false);
    }

    private static void hook(ServerPlayer p, String key) {
        String command = RaidData.get(p.server).hooks.getString(key);
        if (command.isEmpty()) return;
        p.server.getCommands().performPrefixedCommand(
                p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
    }

    /** 매 틱: 100일, 종료 대기, 제한시간, 탈출 판정, 화면 표시 */
    public static void tick(ServerPlayer p) {
        RaidData d = RaidData.get(p.server);
        long now = GameTime.now(p.server);
        if (!d.expired && now - d.loopStart >= GameTime.LIMIT) {
            d.expired = true;
            d.setDirty();
            p.displayClientMessage(Component.literal("100일이 지났습니다. 배드 엔딩."), false);
        }
        if (d.raid.isEmpty() || !p.isAlive()) return;
        if (d.ending > 0) {
            d.setDirty();
            if (--d.ending == 0) end(p, "사망 또는 중도 종료");
            return;
        }
        if (now >= d.raidEndsAt) {
            p.displayClientMessage(Component.literal("제한시간 초과"), false);
            p.kill(); // 사망과 동일하게 처리 (아이템 손실, 하루 추가 커맨드 포함)
            return;
        }

        CompoundTag found = null;
        ListTag extracts = d.maps.getCompound(d.map).getList("extracts", Tag.TAG_COMPOUND);
        for (int i = 0; i < extracts.size() && found == null; i++) {
            CompoundTag x = extracts.getCompound(i);
            String side = x.getString("side");
            double r = x.getDouble("radius");
            if (x.getBoolean("enabled") && (side.equals("both") || side.equals(d.raid))
                    && x.getString("dim").equals(p.level().dimension().location().toString())
                    && p.distanceToSqr(x.getDouble("x"), x.getDouble("y"), x.getDouble("z")) <= r * r) {
                found = x;
            }
        }
        String name = found == null ? "" : found.getString("name");
        if (!name.equals(d.extract)) {
            d.extract = name;
            d.extractTicks = 0;
        }
        String text = "남은 시간 " + GameTime.format(d.raidEndsAt - now);
        if (found != null) {
            long left = found.getLong("wait") - (++d.extractTicks);
            if (left <= 0) {
                end(p, "탈출 성공 (" + name + ")");
                return;
            }
            text += " | " + name + " 탈출까지 " + GameTime.format(left);
        }
        if (p.tickCount % 10 == 0) p.displayClientMessage(Component.literal(text), true);
    }
}
