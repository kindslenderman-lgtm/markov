package com.markov.raid;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** 월드맵에서 파밍지를 고르는 화면 */
public class MapScreen extends Screen {
    private static final ResourceLocation BG = new ResourceLocation(MarkovRaid.ID, "textures/gui/worldmap.png");
    private static final int ORANGE = 0xFFE08A20;

    private final CompoundTag data;
    private final CompoundTag maps;
    private String selected = "";

    private MapScreen(CompoundTag data) {
        super(Component.literal("출격"));
        this.data = data;
        this.maps = data.getCompound("maps");
    }

    static void open(CompoundTag data) {
        Minecraft.getInstance().setScreen(new MapScreen(data));
    }

    private int panelWidth() {
        return Math.max(130, width / 3);
    }

    private int markerX(CompoundTag map) {
        return map.getInt("mx") * width / 1000;
    }

    private int markerY(CompoundTag map) {
        return map.getInt("my") * height / 1000;
    }

    @Override
    protected void init() {
        if (selected.isEmpty()) return;
        boolean locked = maps.getCompound(selected).getBoolean("locked");
        int w = (panelWidth() - 18) / 2;
        int x = width - panelWidth() + 6;
        Button pmc = Button.builder(Component.literal("PMC 출격"), b -> deploy("pmc"))
                .bounds(x, height - 28, w, 20).build();
        Button scav = Button.builder(Component.literal("SCAV 출격"), b -> deploy("scav"))
                .bounds(x + w + 6, height - 28, w, 20).build();
        pmc.active = !locked && data.getString("pmcBlock").isEmpty();
        scav.active = !locked;
        addRenderableWidget(pmc);
        addRenderableWidget(scav);
    }

    private void deploy(String type) {
        Net.sendToServer(new Net.Deploy(selected, type));
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (String id : maps.getAllKeys()) {
                CompoundTag map = maps.getCompound(id);
                double dx = mouseX - markerX(map), dy = mouseY - markerY(map);
                if (dx * dx + dy * dy <= 100) {
                    selected = id;
                    rebuildWidgets();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.blit(BG, 0, 0, width, height, 0, 0, 1024, 576, 1024, 576);
        g.drawString(font, data.getString("day"), 8, 8, 0xFFFFFFFF);

        for (String id : maps.getAllKeys()) {
            CompoundTag map = maps.getCompound(id);
            int x = markerX(map), y = markerY(map);
            boolean locked = map.getBoolean("locked");
            boolean on = id.equals(selected) || (mouseX - x) * (mouseX - x) + (mouseY - y) * (mouseY - y) <= 100;
            g.fill(x - 8, y - 8, x + 8, y + 8, on ? ORANGE : 0xFFDDDDDD);
            g.fill(x - 6, y - 6, x + 6, y + 6, 0xFF151515);
            g.drawCenteredString(font, locked ? "X" : "▶", x, y - 4, locked ? 0xFF888888 : 0xFFFFFFFF);
            g.drawString(font, name(id), x + 12, y - 4, on ? ORANGE : 0xFFFFFFFF);
        }

        if (!selected.isEmpty()) panel(g);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private String name(String id) {
        String name = maps.getCompound(id).getString("name");
        return name.isEmpty() ? id : name;
    }

    private void panel(GuiGraphics g) {
        CompoundTag map = maps.getCompound(selected);
        int w = panelWidth(), x = width - w;
        g.fill(x, 0, width, height, 0xD0101010);
        g.drawString(font, name(selected), x + 8, 10, 0xFFFFFFFF);
        g.drawString(font, "제한시간 " + GameTime.format(map.getLong("limit")), x + 8, 24, 0xFFAAAAAA);
        int y = 42;
        for (String line : map.getString("info").split("\\|")) {
            for (FormattedCharSequence part : font.split(Component.literal(line.trim()), w - 16)) {
                g.drawString(font, part, x + 8, y, ORANGE);
                y += 11;
            }
            y += 3;
        }
        String warning = map.getBoolean("locked") ? "아직 갈 수 없는 지역" : data.getString("pmcBlock");
        if (!warning.isEmpty()) g.drawString(font, warning, x + 8, height - 42, 0xFFFF5555);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
