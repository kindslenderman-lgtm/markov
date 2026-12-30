package com.markov.raid;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.ObjIntConsumer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

@Mod.EventBusSubscriber(modid = MarkovRaid.ID)
public final class Commands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> root = literal("markov").requires(s -> s.hasPermission(2));

        root.then(literal("status").executes(c -> {
            RaidData d = data(c);
            long now = GameTime.now(c.getSource().getServer());
            String pmc = d.pmcLocked ? "원정 불가"
                    : now >= d.pmcReadyAt ? "출격 가능"
                    : "재출격까지 " + GameTime.format(d.pmcReadyAt - now);
            return say(c, "경과 " + GameTime.format(now - d.loopStart) + " / 100일 | PMC: " + pmc
                    + " | 습격: " + (d.raid.isEmpty() ? "없음" : d.raid + " " + d.map));
        }));

        root.then(literal("pmc")
                .then(literal("lock").executes(c -> lock(c, true)))
                .then(literal("unlock").executes(c -> lock(c, false))));

        root.then(literal("reset").executes(c -> {
            data(c).reset(GameTime.now(c.getSource().getServer()));
            return say(c, "회차 데이터를 초기화했습니다 (설정은 유지)");
        }));

        MapCommands.add(root);

        for (String type : new String[]{"pmc", "scav"}) {
            root.then(literal("raid").then(literal(type)
                    .then(argument("map", StringArgumentType.word()).executes(c -> {
                        String error = Raids.start(c.getSource().getPlayerOrException(), type,
                                StringArgumentType.getString(c, "map"));
                        return error == null ? say(c, type + " 습격 시작") : fail(c, error);
                    }))));

            root.then(literal("set").then(literal(type)
                    .then(literal("list").executes(c -> {
                        data(c).sets(type).forEach((n, l) -> say(c, n + " | 확률가중치 " + l.weight
                                + " | 해금 " + l.requiredRaids + "회 | 쿨타임 " + GameTime.format(l.cooldown)
                                + (l.enabled ? "" : " | 꺼짐")));
                        return 1;
                    }))
                    .then(literal("save").then(argument("name", StringArgumentType.word()).executes(c -> {
                        RaidData d = data(c);
                        Loadout l = d.sets(type).computeIfAbsent(name(c), k -> new Loadout());
                        l.items = Gear.capture(c.getSource().getPlayerOrException());
                        d.setDirty();
                        return say(c, name(c) + " 저장 (" + l.items.size() + "칸)");
                    })))
                    .then(literal("give").then(argument("name", StringArgumentType.word()).executes(c -> {
                        Loadout l = data(c).sets(type).get(name(c));
                        if (l == null) return fail(c, "없는 세트입니다");
                        Gear.give(c.getSource().getPlayerOrException(), l, false);
                        return say(c, name(c) + " 불러옴");
                    })))
                    .then(literal("remove").then(argument("name", StringArgumentType.word()).executes(c -> {
                        RaidData d = data(c);
                        if (d.sets(type).remove(name(c)) == null) return fail(c, "없는 세트입니다");
                        d.setDirty();
                        return say(c, name(c) + " 삭제");
                    })))
                    .then(number(type, "weight", (l, v) -> l.weight = v))
                    .then(number(type, "unlock", (l, v) -> l.requiredRaids = v))
                    .then(number(type, "cooldown", (l, v) -> l.cooldown = v * GameTime.HOUR))
                    .then(number(type, "enabled", (l, v) -> l.enabled = v != 0))));
        }

        root.then(literal("raid").then(literal("end").executes(c -> {
            Raids.end(c.getSource().getPlayerOrException(), "강제 종료");
            return say(c, "습격 종료");
        })));

        e.getDispatcher().register(root);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> number(String type, String field, ObjIntConsumer<Loadout> apply) {
        return literal(field).then(argument("name", StringArgumentType.word())
                .then(argument("value", IntegerArgumentType.integer(0, 100000)).executes(c -> {
                    RaidData d = data(c);
                    Loadout l = d.sets(type).get(name(c));
                    if (l == null) return fail(c, "없는 세트입니다");
                    apply.accept(l, IntegerArgumentType.getInteger(c, "value"));
                    d.setDirty();
                    return say(c, name(c) + " 변경 완료");
                })));
    }

    private static int lock(CommandContext<CommandSourceStack> c, boolean locked) throws CommandSyntaxException {
        RaidData d = data(c);
        d.pmcLocked = locked;
        d.setDirty();
        return say(c, locked ? "PMC 원정이 잠겼습니다" : "PMC 원정이 열렸습니다");
    }

    static RaidData data(CommandContext<CommandSourceStack> c) {
        return RaidData.get(c.getSource().getServer());
    }

    static String name(CommandContext<CommandSourceStack> c) {
        return StringArgumentType.getString(c, "name");
    }

    static int say(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    static int fail(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendFailure(Component.literal(text));
        return 0;
    }
}
