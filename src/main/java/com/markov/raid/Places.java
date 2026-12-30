package com.markov.raid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;

public final class Places {
    public static CompoundTag here(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot());
        t.putFloat("pitch", p.getXRot());
        return t;
    }

    private static ServerLevel level(MinecraftServer server, CompoundTag t) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("dim"))));
    }

    /** 차원이 있고 블록에 끼지 않는 위치인지 */
    public static boolean usable(ServerPlayer p, CompoundTag t) {
        ServerLevel level = level(p.server, t);
        if (level == null) return false;
        double x = t.getDouble("x"), y = t.getDouble("y"), z = t.getDouble("z");
        level.getChunk(BlockPos.containing(x, y, z));
        return level.noCollision(p.getDimensions(Pose.STANDING).makeBoundingBox(x, y, z));
    }

    public static void teleport(ServerPlayer p, CompoundTag t) {
        ServerLevel level = level(p.server, t);
        if (level == null) return;
        p.teleportTo(level, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"),
                t.getFloat("yaw"), t.getFloat("pitch"));
    }
}
