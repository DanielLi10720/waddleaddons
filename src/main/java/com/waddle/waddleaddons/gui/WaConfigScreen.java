package com.waddle.waddleaddons.gui;

import com.waddle.waddleaddons.config.WaConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * NoammAddons-style click GUI, three levels deep:
 *
 *   CATEGORIES (left)  ->  click a category to select it
 *   FEATURES (right)   ->  each feature is a row with a name + ON/OFF switch.
 *                          LEFT-CLICK the switch (or row) toggles the feature.
 *                          RIGHT-CLICK the row expands an inline dropdown of
 *                          that feature's sub-settings.
 *
 * Sub-settings come in two kinds: boolean toggles (switch) and number fields
 * (click to focus a text box, type digits, Enter/click-away to commit).
 *
 * Rendering and hit-testing are manual (no widgets). All state is in memory;
 * config saves on every change.
 */
public class WaConfigScreen extends Screen {

    // ---- layout constants ----
    private static final int CAT_W = 140;
    private static final int FEAT_W = 260;
    private static final int GAP = 8;
    private static final int ROW_H = 26;
    private static final int SUB_H = 22;
    private static final int PAD = 10;
    private static final int HEADER_H = 26;
    private static final int SWITCH_W = 40;
    private static final int SWITCH_H = 16;
    private static final int NUMBOX_W = 70;

    // ---- colors (ARGB) ----
    private static final int COL_PANEL  = 0xE6181820;
    private static final int COL_HEADER = 0xFF2BB3FF;
    private static final int COL_ROW    = 0x33FFFFFF;
    private static final int COL_ROW_HL = 0x55FFFFFF;
    private static final int COL_SUB    = 0x22FFFFFF;
    private static final int COL_BOX    = 0xFF26262E;
    private static final int COL_BOX_HL = 0xFF3A3A45;
    private static final int COL_ON     = 0xFF35C759;
    private static final int COL_OFF    = 0xFF666673;
    private static final int COL_KNOB   = 0xFFFFFFFF;
    private static final int COL_TEXT   = 0xFFE8E8EC;
    private static final int COL_DIM    = 0xFF9A9AA6;
    private static final int COL_TITLE  = 0xFFFFFFFF;

    private final Screen parent;
    private final List<Category> categories = new ArrayList<>();
    private int activeCat = 0;

    // text-box editing state for number settings
    private NumberSetting editing = null;
    private String editBuffer = "";

    public WaConfigScreen(Screen parent) {
        super(Text.literal("WaddleAddons"));
        this.parent = parent;
    }

    // ---- model ----
    private record Setting(String name, BooleanSupplier getter, Consumer<Boolean> setter) {}

    private record NumberSetting(String name, IntSupplier getter, IntConsumer setter, int min, int max) {}

    private static final class Feature {
        final String name;
        final BooleanSupplier getter;
        final Consumer<Boolean> setter;
        final List<Setting> subs = new ArrayList<>();
        final List<NumberSetting> numberSubs = new ArrayList<>();
        boolean expanded = false;
        Feature(String name, BooleanSupplier g, Consumer<Boolean> s) {
            this.name = name; this.getter = g; this.setter = s;
        }
        Feature sub(String n, BooleanSupplier g, Consumer<Boolean> s) {
            subs.add(new Setting(n, g, s));
            return this;
        }
        Feature number(String n, IntSupplier g, IntConsumer s, int min, int max) {
            numberSubs.add(new NumberSetting(n, g, s, min, max));
            return this;
        }
        boolean hasSubs() { return !subs.isEmpty() || !numberSubs.isEmpty(); }
        int subRowCount() { return subs.size() + numberSubs.size(); }
    }

    private static final class Category {
        final String name;
        final List<Feature> features = new ArrayList<>();
        Category(String name) { this.name = name; }
        Feature feature(String n, BooleanSupplier g, Consumer<Boolean> s) {
            Feature f = new Feature(n, g, s);
            features.add(f);
            return f;
        }
    }

    private void buildCategories() {
        categories.clear();
        WaConfig c = WaConfig.get();

        Category render = new Category("Render");
        render.feature("Hide stuck arrows", () -> c.hideStuckArrows, v -> c.hideStuckArrows = v);
        render.feature("Hide entity fire", () -> c.hideEntityFire, v -> c.hideEntityFire = v);
        render.feature("Hide block break particles",
                () -> c.hideBlockBreakParticles, v -> c.hideBlockBreakParticles = v);
        categories.add(render);

        Category floor7 = new Category("Floor 7");
        floor7.feature("Wither Dragons", () -> c.arrowCounter, v -> c.arrowCounter = v)
                .sub("Arrow count in chat",
                        () -> c.arrowCounterChatMessage, v -> c.arrowCounterChatMessage = v);
        categories.add(floor7);

        Category skyblock = new Category("Skyblock");
        skyblock.feature("Chat limit bypass", () -> c.chatLimitBypass, v -> c.chatLimitBypass = v)
                .number("Limit", () -> c.chatLengthLimit, v -> c.chatLengthLimit = v, 100, 10000);
        categories.add(skyblock);

        categories.add(new Category("Dungeon"));

        if (activeCat >= categories.size()) activeCat = 0;
    }

    @Override
    protected void init() {
        buildCategories();
    }

    // ---- geometry ----
    private int totalW() { return CAT_W + GAP + FEAT_W; }
    private int originX() { return (width - totalW()) / 2; }

    private int panelH() {
        int featRows = 0;
        if (!categories.isEmpty()) {
            for (Feature f : categories.get(activeCat).features) {
                featRows++;
                if (f.expanded) featRows += f.subRowCount();
            }
        }
        int featH = HEADER_H + Math.max(featRows, 1) * ROW_H + PAD;
        int catH = HEADER_H + categories.size() * ROW_H + PAD;
        return Math.max(featH, catH) + PAD;
    }

    private int originY() { return (height - panelH()) / 2; }

    // ---- rendering ----
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int ox = originX();
        int oy = originY();
        int ph = panelH();

        ctx.fill(ox, oy, ox + CAT_W, oy + ph, COL_PANEL);
        ctx.fill(ox, oy, ox + CAT_W, oy + HEADER_H, COL_HEADER);
        ctx.drawTextWithShadow(textRenderer, "WaddleAddons", ox + PAD, oy + 9, COL_TITLE);

        int cy = oy + HEADER_H + 4;
        for (int i = 0; i < categories.size(); i++) {
            boolean sel = (i == activeCat);
            boolean hover = inRect(mouseX, mouseY, ox + 4, cy, CAT_W - 8, ROW_H - 4);
            if (sel || hover) ctx.fill(ox + 4, cy, ox + CAT_W - 4, cy + ROW_H - 4, sel ? COL_ROW_HL : COL_ROW);
            ctx.drawTextWithShadow(textRenderer, categories.get(i).name,
                    ox + PAD, cy + 6, sel ? COL_TEXT : COL_DIM);
            cy += ROW_H;
        }

        int fx = ox + CAT_W + GAP;
        ctx.fill(fx, oy, fx + FEAT_W, oy + ph, COL_PANEL);
        ctx.fill(fx, oy, fx + FEAT_W, oy + HEADER_H, COL_HEADER);
        Category cat = categories.get(activeCat);
        ctx.drawTextWithShadow(textRenderer, cat.name, fx + PAD, oy + 9, COL_TITLE);

        int fy = oy + HEADER_H + 4;
        if (cat.features.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "No features yet", fx + PAD, fy + 6, COL_DIM);
        }
        for (Feature f : cat.features) {
            boolean hover = inRect(mouseX, mouseY, fx + 4, fy, FEAT_W - 8, ROW_H - 4);
            ctx.fill(fx + 4, fy, fx + FEAT_W - 4, fy + ROW_H - 4, hover ? COL_ROW_HL : COL_ROW);
            ctx.drawTextWithShadow(textRenderer, f.name, fx + PAD, fy + 6, COL_TEXT);
            if (f.hasSubs()) {
                ctx.drawTextWithShadow(textRenderer, f.expanded ? "v" : ">",
                        fx + FEAT_W - SWITCH_W - PAD - 14, fy + 6, COL_DIM);
            }
            drawSwitch(ctx, fx + FEAT_W - SWITCH_W - PAD, fy + (ROW_H - 4 - SWITCH_H) / 2, f.getter.getAsBoolean());
            fy += ROW_H;

            if (f.expanded) {
                for (Setting s : f.subs) {
                    ctx.fill(fx + 14, fy, fx + FEAT_W - 4, fy + SUB_H - 3, COL_SUB);
                    ctx.drawTextWithShadow(textRenderer, s.name, fx + PAD + 12, fy + 5, COL_DIM);
                    drawSwitch(ctx, fx + FEAT_W - SWITCH_W - PAD, fy + (SUB_H - 3 - SWITCH_H) / 2, s.getter.getAsBoolean());
                    fy += SUB_H;
                }
                for (NumberSetting ns : f.numberSubs) {
                    ctx.fill(fx + 14, fy, fx + FEAT_W - 4, fy + SUB_H - 3, COL_SUB);
                    ctx.drawTextWithShadow(textRenderer, ns.name, fx + PAD + 12, fy + 5, COL_DIM);

                    int boxX = fx + FEAT_W - PAD - NUMBOX_W;
                    int boxY = fy + 2;
                    int boxH = SUB_H - 7;
                    boolean focused = (editing == ns);
                    ctx.fill(boxX, boxY, boxX + NUMBOX_W, boxY + boxH, focused ? COL_BOX_HL : COL_BOX);
                    String shown = focused ? editBuffer + "_" : String.valueOf(ns.getter.getAsInt());
                    ctx.drawTextWithShadow(textRenderer, shown, boxX + 5, fy + 5, COL_TEXT);
                    fy += SUB_H;
                }
            }
        }

        ctx.drawTextWithShadow(textRenderer, "right-click a feature for settings",
                ox, oy + ph + 4, COL_DIM);
    }

    private void drawSwitch(DrawContext ctx, int x, int y, boolean on) {
        ctx.fill(x, y, x + SWITCH_W, y + SWITCH_H, on ? COL_ON : COL_OFF);
        int knob = on ? x + SWITCH_W - SWITCH_H : x;
        ctx.fill(knob + 1, y + 1, knob + SWITCH_H - 1, y + SWITCH_H - 1, COL_KNOB);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
    }

    // ---- input ----
    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        NumberSetting wasEditing = editing;
        if (editing != null) commitEdit();

        int ox = originX();
        int oy = originY();

        int cy = oy + HEADER_H + 4;
        for (int i = 0; i < categories.size(); i++) {
            if (inRect((int) mouseX, (int) mouseY, ox + 4, cy, CAT_W - 8, ROW_H - 4)) {
                activeCat = i;
                return true;
            }
            cy += ROW_H;
        }

        int fx = ox + CAT_W + GAP;
        int fy = oy + HEADER_H + 4;
        Category cat = categories.get(activeCat);
        for (Feature f : cat.features) {
            boolean onRow = inRect((int) mouseX, (int) mouseY, fx + 4, fy, FEAT_W - 8, ROW_H - 4);
            if (onRow) {
                if (button == 1 && f.hasSubs()) {
                    f.expanded = !f.expanded;
                    return true;
                }
                if (button == 0) {
                    f.setter.accept(!f.getter.getAsBoolean());
                    WaConfig.get().save();
                    return true;
                }
            }
            fy += ROW_H;

            if (f.expanded) {
                for (Setting s : f.subs) {
                    if (button == 0 && inRect((int) mouseX, (int) mouseY, fx + 14, fy, FEAT_W - 18, SUB_H - 3)) {
                        s.setter.accept(!s.getter.getAsBoolean());
                        WaConfig.get().save();
                        return true;
                    }
                    fy += SUB_H;
                }
                for (NumberSetting ns : f.numberSubs) {
                    int boxX = fx + FEAT_W - PAD - NUMBOX_W;
                    if (button == 0 && inRect((int) mouseX, (int) mouseY, boxX, fy + 2, NUMBOX_W, SUB_H - 7)) {
                        editing = ns;
                        editBuffer = String.valueOf(ns.getter.getAsInt());
                        return true;
                    }
                    fy += SUB_H;
                }
            }
        }

        if (wasEditing != null) return true;
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharInput input) {
        if (editing != null) {
            char chr = (char) input.codepoint();
            if (Character.isDigit(chr)) {
                if (editBuffer.length() < 6) editBuffer += chr;
                return true;
            }
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        if (editing != null) {
            int keyCode = input.key();
            if (keyCode == 259) { // backspace
                if (!editBuffer.isEmpty()) editBuffer = editBuffer.substring(0, editBuffer.length() - 1);
                return true;
            }
            if (keyCode == 257 || keyCode == 335 || keyCode == 256) { // enter / numpad enter / escape
                commitEdit();
                return true;
            }
        }
        return super.keyPressed(input);
    }

    private void commitEdit() {
        if (editing == null) return;
        int v;
        try {
            v = editBuffer.isEmpty() ? editing.min() : Integer.parseInt(editBuffer);
        } catch (NumberFormatException e) {
            v = editing.getter().getAsInt();
        }
        v = Math.max(editing.min(), Math.min(editing.max(), v));
        editing.setter().accept(v);
        WaConfig.get().save();
        editing = null;
        editBuffer = "";
    }

    private boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void close() {
        commitEdit();
        WaConfig.get().save();
        if (client != null) client.setScreen(parent);
    }
}