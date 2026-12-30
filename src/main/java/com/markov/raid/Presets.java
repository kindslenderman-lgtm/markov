package com.markov.raid;

import net.minecraft.nbt.CompoundTag;

/** 처음 한 번 넣는 기본 맵. 게임 안에서 수정 가능. 좌표는 화면의 0~1000 */
final class Presets {
    static void add(CompoundTag maps) {
        map(maps, "pripyat", "프리피얏", 90, 340, 35, "전쟁 폐허 도시|마트, 학교, 문화센터|PMC, 약탈자 활동");
        map(maps, "frontline", "Frontline", 300, 220, 30, "개활지 전쟁터|군용 무기 파밍|NATO와 소련군 교전");
        map(maps, "lab", "Lab", 520, 220, 18, "최상위 파밍 지역|지하 연구시설|키카드 필요");
        map(maps, "factory", "Factory", 400, 640, 36, "메인 지역|여러 팩션 활동|지하에 Lab, Cube 진입 구역");
        map(maps, "oiltanker", "오일탱크", 310, 905, 36, "초대형 유조선|고가 아이템, 루블");
    }

    private static void map(CompoundTag maps, String id, String name, int x, int y, int hours, String info) {
        if (maps.contains(id)) return;
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putInt("mx", x);
        t.putInt("my", y);
        t.putLong("limit", hours * GameTime.HOUR);
        t.putString("info", info);
        maps.put(id, t);
    }
}
