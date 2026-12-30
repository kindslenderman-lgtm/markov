package com.markov.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** 서버와 선택 화면 사이의 통신 */
public final class Net {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MarkovRaid.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Open(CompoundTag data) {}
    public record Request() {}
    public record Deploy(String map, String type) {}

    static void register() {
        CHANNEL.registerMessage(0, Open.class,
                (m, b) -> b.writeNbt(m.data()),
                b -> new Open(b.readNbt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() ->
                            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MapScreen.open(m.data())));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(1, Request.class,
                (m, b) -> {},
                b -> new Request(),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> open(ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(2, Deploy.class,
                (Deploy m, FriendlyByteBuf b) -> {
                    b.writeUtf(m.map());
                    b.writeUtf(m.type());
                },
                b -> new Deploy(b.readUtf(64), b.readUtf(8)),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        ServerPlayer p = ctx.get().getSender();
                        if (p == null || !(m.type().equals("pmc") || m.type().equals("scav"))) return;
                        String error = Raids.start(p, m.type(), m.map());
                        if (error != null) p.displayClientMessage(Component.literal(error), false);
                    });
                    ctx.get().setPacketHandled(true);
                });
    }

    static void open(ServerPlayer p) {
        if (p == null) return;
        RaidData d = RaidData.get(p.server);
        long now = GameTime.now(p.server);
        CompoundTag data = new CompoundTag();
        data.put("maps", d.maps.copy());
        String pmc = d.pmcLocked ? "PMC 원정 불가"
                : now < d.pmcReadyAt ? "재출격까지 " + GameTime.format(d.pmcReadyAt - now) : "";
        data.putString("pmcBlock", pmc);
        data.putString("day", "DAY " + ((now - d.loopStart) / GameTime.DAY + 1) + " / 100");
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Open(data));
    }

    static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }
}
