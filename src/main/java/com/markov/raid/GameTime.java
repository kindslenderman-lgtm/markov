package com.markov.raid;

import net.minecraft.server.MinecraftServer;

/** 월드의 인게임 시간(dayTime). 1시간 = 1000틱, 1일 = 24000틱. /time add 로 늘린 시간도 반영 */
public final class GameTime {
    public static final long HOUR = 1000L;
    public static final long DAY = 24000L;
    public static final long LIMIT = 100 * DAY;

    public static long now(MinecraftServer server) {
        return server.overworld().getDayTime();
    }

    public static String format(long ticks) {
        long minutes = (Math.max(0, ticks) * 60 + HOUR - 1) / HOUR;
        long d = minutes / 1440, h = minutes % 1440 / 60, m = minutes % 60;
        return (d > 0 ? d + "일 " : "") + (h > 0 ? h + "시간 " : "") + m + "분";
    }
}
