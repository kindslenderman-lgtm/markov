package com.markov.raid;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import static com.markov.raid.Commands.data;
import static com.markov.raid.Commands.fail;
import static com.markov.raid.Commands.say;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** 맵, 스폰, 탈출구, 귀환 위치, 연동 커맨드 설정 */
final class MapCommands {
    private interface MapAction {
        int run(CommandContext<CommandSourceStack> c, RaidData d, CompoundTag map) throws CommandSyntaxException;
    }

    static void add(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(literal("map")
                .then(literal("add").then(argument("map", StringArgumentType.word()).executes(c -> {
                    RaidData d = data(c);
                    if (d.maps.contains(str(c, "map"))) return fail(c, "이미 있는 맵입니다");
                    CompoundTag map = new CompoundTag();
                    map.putLong("limit", 36 * GameTime.HOUR);
                    map.putInt("mx", 500);
                    map.putInt("my", 500);
                    d.maps.put(str(c, "map"), map);
                    d.setDirty();
                    return say(c, "맵 추가 (제한시간 36시간)");
                })))
                .then(literal("remove").then(mapArg().executes(c -> onMap(c, (x, d, map) -> {
                    if (d.map.equals(str(x, "map"))) return fail(x, "습격 중인 맵입니다");
                    d.maps.remove(str(x, "map"));
                    return say(x, "맵 삭제");
                }))))
                .then(literal("limit").then(mapArg().then(argument("hours", IntegerArgumentType.integer(1, 2400))
                        .executes(c -> onMap(c, (x, d, map) -> {
                            map.putLong("limit", IntegerArgumentType.getInteger(x, "hours") * GameTime.HOUR);
                            return say(x, "제한시간 변경");
                        })))))
                .then(literal("list").executes(c -> {
                    RaidData d = data(c);
                    for (String id : d.maps.getAllKeys()) {
                        CompoundTag map = d.maps.getCompound(id);
                        say(c, id + " | " + GameTime.format(map.getLong("limit"))
                                + " | 스폰 pmc " + list(map, "pmc").size() + ", scav " + list(map, "scav").size()
                                + ", 예비 " + list(map, "backup").size());
                        ListTag xs = list(map, "extracts");
                        for (int i = 0; i < xs.size(); i++) {
                            CompoundTag x = xs.getCompound(i);
                            say(c, "  탈출구 " + x.getString("name") + " (" + x.getString("side") + ")");
                        }
                    }
                    return 1;
                })));

        root.then(literal("menu").executes(c -> {
            Net.open(c.getSource().getPlayerOrException());
            return 1;
        }));

        for (String key : new String[]{"name", "info"}) {
            root.then(literal("map").then(literal(key).then(mapArg()
                    .then(argument("text", StringArgumentType.greedyString()).executes(c -> onMap(c, (x, d, map) -> {
                        map.putString(key, str(x, "text"));
                        return say(x, "변경 완료");
                    }))))));
        }
        root.then(literal("map").then(literal("pos").then(mapArg()
                .then(argument("x", IntegerArgumentType.integer(0, 1000))
                        .then(argument("y", IntegerArgumentType.integer(0, 1000)).executes(c -> onMap(c, (x, d, map) -> {
                            map.putInt("mx", IntegerArgumentType.getInteger(x, "x"));
                            map.putInt("my", IntegerArgumentType.getInteger(x, "y"));
                            return say(x, "위치 변경");
                        })))))));
        for (boolean locked : new boolean[]{true, false}) {
            root.then(literal("map").then(literal(locked ? "lock" : "unlock").then(mapArg()
                    .executes(c -> onMap(c, (x, d, map) -> {
                        map.putBoolean("locked", locked);
                        return say(x, locked ? "잠금" : "해제");
                    })))));
        }

        for (String key : new String[]{"pmc", "scav", "backup"}) {
            root.then(literal("spawn")
                    .then(literal("add").then(mapArg().then(literal(key).executes(c -> onMap(c, (x, d, map) -> {
                        ListTag spawns = list(map, key);
                        spawns.add(Places.here(x.getSource().getPlayerOrException()));
                        map.put(key, spawns);
                        return say(x, key + " 스폰 " + spawns.size() + "번 등록");
                    })))))
                    .then(literal("remove").then(mapArg().then(literal(key)
                            .then(argument("number", IntegerArgumentType.integer(1)).executes(c -> onMap(c, (x, d, map) -> {
                                ListTag spawns = list(map, key);
                                int i = IntegerArgumentType.getInteger(x, "number") - 1;
                                if (i >= spawns.size()) return fail(x, "없는 번호입니다");
                                spawns.remove(i);
                                map.put(key, spawns);
                                return say(x, "스폰 삭제");
                            })))))));
        }

        for (String side : new String[]{"both", "pmc", "scav"}) {
            // wait 단위: 인게임 분 (10분 = 현실 약 8초)
            root.then(literal("extract").then(literal("add").then(mapArg()
                    .then(argument("name", StringArgumentType.word()).then(literal(side)
                            .then(argument("radius", IntegerArgumentType.integer(1, 50))
                                    .then(argument("wait", IntegerArgumentType.integer(1, 1440))
                                            .executes(c -> onMap(c, (x, d, map) -> {
                                                CompoundTag t = Places.here(x.getSource().getPlayerOrException());
                                                t.putString("name", str(x, "name"));
                                                t.putString("side", side);
                                                t.putDouble("radius", IntegerArgumentType.getInteger(x, "radius"));
                                                t.putLong("wait", IntegerArgumentType.getInteger(x, "wait") * GameTime.HOUR / 60);
                                                t.putBoolean("enabled", true);
                                                ListTag xs = without(map, str(x, "name"));
                                                xs.add(t);
                                                map.put("extracts", xs);
                                                return say(x, "탈출구 등록");
                                            })))))))));
        }
        root.then(literal("extract")
                .then(literal("remove").then(mapArg().then(argument("name", StringArgumentType.word())
                        .executes(c -> onMap(c, (x, d, map) -> {
                            map.put("extracts", without(map, str(x, "name")));
                            return say(x, "탈출구 삭제");
                        })))))
                .then(literal("toggle").then(mapArg().then(argument("name", StringArgumentType.word())
                        .executes(c -> onMap(c, (x, d, map) -> {
                            ListTag xs = list(map, "extracts");
                            for (int i = 0; i < xs.size(); i++) {
                                CompoundTag t = xs.getCompound(i);
                                if (!t.getString("name").equals(str(x, "name"))) continue;
                                t.putBoolean("enabled", !t.getBoolean("enabled"));
                                return say(x, t.getBoolean("enabled") ? "켜짐" : "꺼짐");
                            }
                            return fail(x, "없는 탈출구입니다");
                        }))))));

        root.then(literal("lobby").then(literal("set").executes(c -> {
            RaidData d = data(c);
            d.lobby = Places.here(c.getSource().getPlayerOrException());
            d.setDirty();
            return say(c, "귀환 위치 설정");
        })));

        for (String key : new String[]{"pmc_start", "pmc_end", "scav_start", "scav_end"}) {
            root.then(literal("hook").then(literal(key)
                    .executes(c -> {
                        RaidData d = data(c);
                        d.hooks.remove(key);
                        d.setDirty();
                        return say(c, key + " 커맨드 삭제");
                    })
                    .then(argument("command", StringArgumentType.greedyString()).executes(c -> {
                        RaidData d = data(c);
                        d.hooks.putString(key, str(c, "command"));
                        d.setDirty();
                        return say(c, key + " 커맨드 등록");
                    }))));
        }
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> mapArg() {
        return argument("map", StringArgumentType.word());
    }

    private static int onMap(CommandContext<CommandSourceStack> c, MapAction action) throws CommandSyntaxException {
        RaidData d = data(c);
        if (!d.maps.contains(str(c, "map"))) return fail(c, "없는 맵입니다");
        d.setDirty();
        return action.run(c, d, d.maps.getCompound(str(c, "map")));
    }

    private static String str(CommandContext<CommandSourceStack> c, String name) {
        return StringArgumentType.getString(c, name);
    }

    private static ListTag list(CompoundTag map, String key) {
        return map.getList(key, Tag.TAG_COMPOUND);
    }

    private static ListTag without(CompoundTag map, String name) {
        ListTag xs = list(map, "extracts");
        xs.removeIf(t -> ((CompoundTag) t).getString("name").equals(name));
        return xs;
    }
}
