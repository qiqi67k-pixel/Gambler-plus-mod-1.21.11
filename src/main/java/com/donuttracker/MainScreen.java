package com.donuttracker;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** The settings GUI: Overlay (text/colour/position), Tracker (balance + session control) and Sessions (history). */
public class MainScreen extends Screen {
    private static final int PW = 400;
    private static final int PH = 232;
    private static final int ROWS = 5;
    private static final int[] SWATCHES = {
            0xFFFFFF, 0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55,
            0x00AA00, 0x55FFFF, 0x5555FF, 0xFF55FF, 0xAAAAAA};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.ENGLISH);

    private static final int GRAY = 0xFFAAAAAA;
    private static final int LABEL = 0xFFDDDDDD;

    private final Screen parent;
    private int tab = 0;
    private int selected = 0;
    private int page = 0;
    private int px, py;
    private String statusMsg = "";
    private long statusUntil = 0;

    private final Map<TextFieldWidget, String> hints = new LinkedHashMap<>();
    private TextFieldWidget hexField, manualField, balanceField, nameField, profitField;

    public MainScreen(Screen parent) {
        super(Text.literal("Donut Tracker"));
        this.parent = parent;
    }

    // ---------------------------------------------------------------- setup

    private Config cfg() {
        return Config.INSTANCE;
    }

    private Config.HudText cur() {
        List<Config.HudText> l = cfg().texts;
        if (l.isEmpty()) return null;
        clampSelected();
        return l.get(selected);
    }

    private void clampSelected() {
        int n = cfg().texts.size();
        if (n == 0) selected = 0;
        else selected = Math.max(0, Math.min(selected, n - 1));
    }

    private void rebuild() {
        clearChildren();
        init();
    }

    private void flash(String msg) {
        statusMsg = msg;
        statusUntil = System.currentTimeMillis() + 3500;
    }

    @Override
    protected void init() {
        px = (width - PW) / 2;
        py = (height - PH) / 2;
        hints.clear();
        hexField = manualField = balanceField = nameField = profitField = null;

        String[] names = {"Overlay", "Tracker", "Sessions"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            ButtonWidget b = addBtn(names[i], px + 10 + i * 130, py + 8, 120, btn -> {
                tab = idx;
                rebuild();
            });
            b.active = tab != i; // the current tab is greyed out
        }
        addBtn("Done", px + PW - 90, py + PH - 26, 80, btn -> close());

        switch (tab) {
            case 0 -> initOverlay();
            case 1 -> initTracker();
            default -> initSessions();
        }
    }

    // --------------------------------------------------------- widget helpers

    private ButtonWidget addBtn(String label, int x, int y, int w, ButtonWidget.PressAction action) {
        return addBtnH(label, x, y, w, 20, action);
    }

    private ButtonWidget addBtnH(String label, int x, int y, int w, int h, ButtonWidget.PressAction action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, h).build());
    }

    private ButtonWidget toggle(int x, int y, int w, String label, BooleanSupplier get, Consumer<Boolean> set) {
        return addBtn(label + ": " + (get.getAsBoolean() ? "ON" : "OFF"), x, y, w, btn -> {
            set.accept(!get.getAsBoolean());
            btn.setMessage(Text.literal(label + ": " + (get.getAsBoolean() ? "ON" : "OFF")));
        });
    }

    private TextFieldWidget field(int x, int y, int w, int h, String value, int max, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, h, Text.empty());
        f.setMaxLength(max);
        f.setText(value);
        if (onChange != null) f.setChangedListener(onChange);
        return addDrawableChild(f);
    }

    private static String hex(int color) {
        return String.format(Locale.ROOT, "%06X", color & 0xFFFFFF);
    }

    private static Integer parseHex(String s) {
        String h = s.trim();
        if (h.startsWith("#")) h = h.substring(1);
        if (h.length() != 6) return null;
        try {
            return Integer.parseInt(h, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ------------------------------------------------------------ Overlay tab

    private void initOverlay() {
        List<Config.HudText> list = cfg().texts;
        int y = py + 36;

        addBtn("<", px + 10, y, 20, b -> {
            if (!list.isEmpty()) selected = (selected - 1 + list.size()) % list.size();
            rebuild();
        });
        addBtn(">", px + 110, y, 20, b -> {
            if (!list.isEmpty()) selected = (selected + 1) % list.size();
            rebuild();
        });
        addBtn("+ Add", px + 140, y, 60, b -> {
            Config.HudText n = new Config.HudText();
            n.text = "New text";
            n.x = 10;
            n.y = 10 + list.size() * 12;
            list.add(n);
            selected = list.size() - 1;
            rebuild();
        });
        ButtonWidget del = addBtn("Delete", px + 204, y, 60, b -> {
            if (list.size() > 1) list.remove(selected);
            clampSelected();
            rebuild();
        });
        del.active = list.size() > 1;
        toggle(px + 270, y, 120, "Overlay", () -> cfg().hudEnabled, v -> cfg().hudEnabled = v);

        final Config.HudText t = cur();
        if (t == null) return;

        field(px + 50, py + 60, 340, 18, t.text, 120, s -> t.text = s);

        hexField = field(px + 60, py + 98, 60, 18, hex(t.color), 7, s -> {
            Integer c = parseHex(s);
            if (c != null) t.color = c;
        });

        toggle(px + 10, py + 124, 90, "Visible", () -> t.visible, v -> t.visible = v);
        toggle(px + 104, py + 124, 90, "Shadow", () -> t.shadow, v -> t.shadow = v);
        toggle(px + 198, py + 124, 110, "Background", () -> t.background, v -> t.background = v);
        toggle(px + 312, py + 124, 78, "Rainbow", () -> t.rainbow, v -> t.rainbow = v);

        toggle(px + 10, py + 148, 140, "Green/red by profit", () -> t.profitColor, v -> t.profitColor = v);
        addBtn("-", px + 160, py + 148, 20, b -> t.scale = Math.max(0.5f, Math.round((t.scale - 0.1f) * 10f) / 10f));
        addBtn("+", px + 254, py + 148, 20, b -> t.scale = Math.min(5.0f, Math.round((t.scale + 0.1f) * 10f) / 10f));
        addBtn("Move on screen", px + 284, py + 148, 106, b -> client.setScreen(new EditHudScreen(this, selected)));
    }

    private void drawOverlay(DrawContext ctx) {
        List<Config.HudText> list = cfg().texts;
        Config.HudText t = cur();
        ctx.drawText(textRenderer, "Text " + (selected + 1) + "/" + list.size(), px + 36, py + 42, LABEL, false);
        if (t == null) return;

        ctx.drawText(textRenderer, "Text:", px + 10, py + 65, LABEL, false);
        ctx.drawText(textRenderer, "Placeholders: {profit}  {balance}  {total}  {session}", px + 10, py + 82, GRAY, false);

        ctx.drawText(textRenderer, "Colour:", px + 10, py + 103, LABEL, false);
        for (int i = 0; i < SWATCHES.length; i++) {
            int x = px + 130 + i * 18, y = py + 100;
            ctx.fill(x - 1, y - 1, x + 15, y + 15, SWATCHES[i] == t.color && !t.rainbow ? 0xFFFFFFFF : 0xFF000000);
            ctx.fill(x, y, x + 14, y + 14, 0xFF000000 | SWATCHES[i]);
        }
        int preview = t.rainbow ? HudRenderer.colorOf(t) : t.color;
        ctx.fill(px + 322 - 1, py + 99, px + 390 + 1, py + 115, 0xFF000000);
        ctx.fill(px + 322, py + 100, px + 390, py + 114, 0xFF000000 | preview);

        ctx.drawText(textRenderer, "Scale " + String.format(Locale.ROOT, "%.1f", t.scale), px + 184, py + 154, LABEL, false);
        ctx.drawText(textRenderer, "Position: " + t.x + ", " + t.y + "   (use 'Move on screen' to drag it)",
                px + 10, py + 176, GRAY, false);
    }

    // ------------------------------------------------------------ Tracker tab

    private void initTracker() {
        boolean running = cfg().active != null;
        int y = py + 100;
        addBtn(running ? "Stop session" : "Start session", px + 10, y, 120, b -> {
            if (cfg().active != null) Tracker.stopSession();
            else Tracker.startSession();
            rebuild();
        });
        addBtn("Reset session", px + 134, y, 120, b -> {
            Tracker.resetSession();
            flash("Session reset - profit is back to $0");
        });
        toggle(px + 258, y, 132, "Auto session", () -> cfg().autoSession, v -> cfg().autoSession = v);

        y = py + 126;
        toggle(px + 10, y, 180, "Only on DonutSMP", () -> cfg().onlyOnDonut, v -> cfg().onlyOnDonut = v);
        field(px + 296, y + 1, 94, 18, cfg().keyword, 20, s -> cfg().keyword = s);

        y = py + 152;
        manualField = field(px + 110, y + 1, 100, 18, "", 16, null);
        hints.put(manualField, "-500k or +2.5M");
        addBtn("Add", px + 214, y, 50, b -> {
            Long v = Money.parse(manualField.getText());
            if (v == null) {
                flash("Couldn't read that amount");
                return;
            }
            Tracker.addAdjust(v);
            manualField.setText("");
            flash("Added " + Money.signed(v) + " to this session");
            rebuild();
        });

        y = py + 176;
        balanceField = field(px + 110, y + 1, 100, 18, "", 16, null);
        hints.put(balanceField, "e.g. 1.5M");
        addBtn("Set", px + 214, y, 50, b -> {
            Long v = Money.parse(balanceField.getText());
            if (v == null || v < 0) {
                flash("Couldn't read that balance");
                return;
            }
            Tracker.setBalanceManual(v);
            balanceField.setText("");
            flash("Balance set to $" + Money.compact(v));
            rebuild();
        });
    }

    private void drawTracker(DrawContext ctx) {
        int x = px + 14;
        ctx.drawText(textRenderer, "Balance: " + (Tracker.balance >= 0 ? "$" + Money.compact(Tracker.balance) : "unknown"),
                x, py + 38, 0xFFFFFFFF, false);

        Config.Session a = cfg().active;
        if (a != null) {
            long p = Tracker.activeProfit();
            ctx.drawText(textRenderer, "This session: " + Money.signed(p) + "   (" + Money.duration(Tracker.sessionMillis()) + ")",
                    x, py + 52, 0xFF000000 | Money.profitColor(p), false);
        } else {
            ctx.drawText(textRenderer, "No active session", x, py + 52, GRAY, false);
        }

        long total = Tracker.totalProfit();
        ctx.drawText(textRenderer, "All-time: " + Money.signed(total) + "  over " + cfg().sessions.size() + " saved sessions",
                x, py + 66, 0xFF000000 | Money.profitColor(total), false);
        ctx.drawText(textRenderer, Tracker.status, x, py + 82, GRAY, false);

        ctx.drawText(textRenderer, "Scoreboard word:", px + 196, py + 132, LABEL, false);
        ctx.drawText(textRenderer, "Manual win/loss:", px + 10, py + 158, LABEL, false);
        ctx.drawText(textRenderer, "(use - for a loss)", px + 272, py + 158, GRAY, false);
        ctx.drawText(textRenderer, "Set balance:", px + 10, py + 182, LABEL, false);
        ctx.drawText(textRenderer, "(if it can't be read)", px + 272, py + 182, GRAY, false);
    }

    // ----------------------------------------------------------- Sessions tab

    /** Live session first (if any), then saved sessions newest-first. */
    private List<Config.Session> rows() {
        List<Config.Session> rows = new ArrayList<>();
        if (cfg().active != null) rows.add(cfg().active);
        List<Config.Session> saved = cfg().sessions;
        for (int i = saved.size() - 1; i >= 0; i--) rows.add(saved.get(i));
        return rows;
    }

    private void initSessions() {
        List<Config.Session> rows = rows();
        int pages = Math.max(1, (rows.size() + ROWS - 1) / ROWS);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < ROWS; i++) {
            int idx = page * ROWS + i;
            if (idx >= rows.size()) break;
            final Config.Session s = rows.get(idx);
            if (s == cfg().active) continue; // can't delete a live session; stop it first
            addBtnH("X", px + 366, py + 69 + i * 16, 24, 14, b -> {
                cfg().sessions.remove(s);
                Config.save();
                rebuild();
            });
        }

        ButtonWidget prev = addBtn("<", px + 10, py + 152, 20, b -> {
            page--;
            rebuild();
        });
        prev.active = page > 0;
        ButtonWidget next = addBtn(">", px + 110, py + 152, 20, b -> {
            page++;
            rebuild();
        });
        next.active = page < pages - 1;

        nameField = field(px + 10, py + 177, 120, 18, "", 24, null);
        hints.put(nameField, "Session name");
        profitField = field(px + 134, py + 177, 100, 18, "", 16, null);
        hints.put(profitField, "+/- amount");
        addBtn("Add session", px + 238, py + 176, 80, b -> {
            Long v = Money.parse(profitField.getText());
            if (v == null) {
                flash("Couldn't read that profit/loss amount");
                return;
            }
            Config.Session s = new Config.Session();
            String n = nameField.getText().trim();
            s.name = n.isEmpty() ? "Manual session" : n;
            s.manual = true;
            s.adjust = v;
            s.startTime = System.currentTimeMillis();
            s.endTime = s.startTime;
            cfg().sessions.add(s);
            Config.save();
            page = 0;
            flash("Added session: " + Money.signed(v));
            rebuild();
        });
    }

    private void drawSessions(DrawContext ctx) {
        List<Config.Session> saved = cfg().sessions;
        long lifetime = Tracker.totalProfit();
        long best = Long.MIN_VALUE, worst = Long.MAX_VALUE, sum = 0;
        for (Config.Session s : saved) {
            long p = s.profit();
            best = Math.max(best, p);
            worst = Math.min(worst, p);
            sum += p;
        }
        String avg = saved.isEmpty() ? "-" : Money.signed(sum / saved.size());
        ctx.drawText(textRenderer, "Saved sessions: " + saved.size() + "    Lifetime: " + Money.signed(lifetime)
                + "    Avg: " + avg, px + 14, py + 36, 0xFF000000 | Money.profitColor(lifetime), false);
        ctx.drawText(textRenderer, saved.isEmpty() ? "No saved sessions yet"
                        : "Best: " + Money.signed(best) + "    Worst: " + Money.signed(worst),
                px + 14, py + 47, GRAY, false);

        ctx.drawText(textRenderer, "Name", px + 14, py + 59, GRAY, false);
        ctx.drawText(textRenderer, "Started", px + 128, py + 59, GRAY, false);
        ctx.drawText(textRenderer, "Length", px + 206, py + 59, GRAY, false);
        ctx.drawText(textRenderer, "Profit", px + 270, py + 59, GRAY, false);

        List<Config.Session> rows = rows();
        for (int i = 0; i < ROWS; i++) {
            int idx = page * ROWS + i;
            if (idx >= rows.size()) break;
            Config.Session s = rows.get(idx);
            int y = py + 72 + i * 16;
            ctx.fill(px + 10, y - 3, px + 362, y + 11, (i % 2 == 0) ? 0x22FFFFFF : 0x11FFFFFF);

            boolean live = s == cfg().active;
            String name = (live ? "(live) " : "") + s.name;
            ctx.drawText(textRenderer, textRenderer.trimToWidth(name, 108), px + 14, y, 0xFFFFFFFF, false);

            long start = s.startTime;
            String date = DATE.format(Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()));
            ctx.drawText(textRenderer, date, px + 128, y, LABEL, false);

            String len = s.manual ? "manual"
                    : Money.duration((live ? System.currentTimeMillis() : s.endTime) - s.startTime);
            ctx.drawText(textRenderer, len, px + 206, y, LABEL, false);

            long p = s.profit();
            ctx.drawText(textRenderer, Money.signed(p), px + 270, y, 0xFF000000 | Money.profitColor(p), false);
        }

        int pages = Math.max(1, (rows.size() + ROWS - 1) / ROWS);
        ctx.drawText(textRenderer, "Page " + (page + 1) + "/" + pages, px + 36, py + 158, LABEL, false);
        ctx.drawText(textRenderer, "Add a past session manually:", px + 140, py + 158, GRAY, false);
    }

    // -------------------------------------------------------------- rendering

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Drawn manually in render() so the panel isn't blurred.
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x99000000);
        ctx.fill(px - 2, py - 2, px + PW + 2, py + PH + 2, 0xFF3A3A4A);
        ctx.fill(px, py, px + PW, py + PH, 0xFF1E1E26);

        super.render(ctx, mouseX, mouseY, delta);

        switch (tab) {
            case 0 -> drawOverlay(ctx);
            case 1 -> drawTracker(ctx);
            default -> drawSessions(ctx);
        }

        for (Map.Entry<TextFieldWidget, String> e : hints.entrySet()) {
            TextFieldWidget f = e.getKey();
            if (f.getText().isEmpty() && !f.isFocused()) {
                ctx.drawText(textRenderer, e.getValue(), f.getX() + 4, f.getY() + 5, 0xFF707070, false);
            }
        }

        if (!statusMsg.isEmpty() && System.currentTimeMillis() < statusUntil) {
            ctx.drawText(textRenderer, statusMsg, px + 10, py + PH - 20, 0xFFFFD27F, false);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (tab == 0 && button == 0) {
            Config.HudText t = cur();
            if (t != null) {
                for (int i = 0; i < SWATCHES.length; i++) {
                    int x = px + 130 + i * 18, y = py + 100;
                    if (mx >= x && mx < x + 14 && my >= y && my < y + 14) {
                        t.color = SWATCHES[i];
                        t.rainbow = false;
                        t.profitColor = false;
                        rebuild();
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
