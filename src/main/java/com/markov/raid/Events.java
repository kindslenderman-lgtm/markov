package com.markov.raid;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MarkovRaid.ID)
public final class Events {
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) Raids.tick(p);
    }

    // 지급품은 드롭 전에 바로 회수하고, 쿨타임은 부활 2초 뒤에 시작
    // (기존 "사망 시 하루 추가" 커맨드가 먼저 적용되도록)
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        RaidData d = RaidData.get(p.server);
        if (d.raid.isEmpty()) return;
        if (d.raid.equals("pmc")) Gear.reclaim(p);
        d.ending = 40;
        d.setDirty();
    }

    // 습격 중 종료했다가 다시 접속하면 종료 처리
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        RaidData d = RaidData.get(p.server);
        if (!d.raid.isEmpty() && d.ending == 0) {
            d.ending = 20;
            d.setDirty();
        }
    }
}
