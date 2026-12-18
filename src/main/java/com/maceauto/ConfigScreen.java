package com.maceauto;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ConfigScreen extends Screen {
    private static final int[] DELAYS = {1, 2, 3, 5, 10, 20};
    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Mace Auto — настройки"));
        this.parent = parent;
    }

    private static String onOff(boolean b) { return b ? "§aВКЛ" : "§cВЫКЛ"; }

    @Override
    protected void init() {
        Config cfg = Config.INSTANCE;
        int x = width / 2 - 110, y = height / 4 - 10, w = 220, step = 24;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Автооткрытие: " + onOff(cfg.enabled)), b -> {
                    cfg.enabled = !cfg.enabled;
                    b.setMessage(Text.literal("Автооткрытие: " + onOff(cfg.enabled)));
                }).dimensions(x, y, w, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Что нажимать: " + modeName(cfg.clickMode)), b -> {
                    Config.ClickMode[] v = Config.ClickMode.values();
                    cfg.clickMode = v[(cfg.clickMode.ordinal() + 1) % v.length];
                    b.setMessage(Text.literal("Что нажимать: " + modeName(cfg.clickMode)));
                }).dimensions(x, y + step, w, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Задержка: " + cfg.delayTicks + " тиков"), b -> {
                    int idx = 0;
                    for (int i = 0; i < DELAYS.length; i++) if (DELAYS[i] == cfg.delayTicks) idx = i;
                    cfg.delayTicks = DELAYS[(idx + 1) % DELAYS.length];
                    b.setMessage(Text.literal("Задержка: " + cfg.delayTicks + " тиков"));
                }).dimensions(x, y + step * 2, w, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Брать ключ из хотбара сам: " + onOff(cfg.autoSwitchToKey)), b -> {
                    cfg.autoSwitchToKey = !cfg.autoSwitchToKey;
                    b.setMessage(Text.literal("Брать ключ из хотбара сам: " + onOff(cfg.autoSwitchToKey)));
                }).dimensions(x, y + step * 3, w, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Auto water clutch: " + onOff(cfg.clutchEnabled)), b -> {
                    cfg.clutchEnabled = !cfg.clutchEnabled;
                    b.setMessage(Text.literal("Auto water clutch: " + onOff(cfg.clutchEnabled)));
                }).dimensions(x, y + step * 4, w, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(x, y + step * 5 + 8, w, 20).build());
    }

    private static String modeName(Config.ClickMode m) {
        return m == Config.ClickMode.RIGHT_CLICK ? "ПКМ (использовать)" : "ЛКМ (атака)";
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20, 0xFFFFFF);
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }
}
