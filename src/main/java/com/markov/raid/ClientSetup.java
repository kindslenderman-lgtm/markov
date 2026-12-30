package com.markov.raid;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** M 키로 선택 화면 열기 */
@Mod.EventBusSubscriber(modid = MarkovRaid.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private static final KeyMapping MAP_KEY = new KeyMapping("key.markovraid.map",
            InputConstants.KEY_M, "key.categories.markovraid");

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(MAP_KEY);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent t) -> {
            if (t.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
            while (MAP_KEY.consumeClick()) Net.sendToServer(new Net.Request());
        });
    }
}
