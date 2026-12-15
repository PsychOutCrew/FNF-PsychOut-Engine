package com.stepspro.psychout;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LauncherActivity extends Activity {

    private static final int TAB_HOME = 0;
    private static final int TAB_MODS = 1;
    private static final int TAB_WORKSHOP = 2;
    private static final int TAB_SETTINGS = 3;
    private static final int REQUEST_INSTALL = 4001;

    private static final int ICON_HOME = 1;
    private static final int ICON_MODS = 2;
    private static final int ICON_WORKSHOP = 3;
    private static final int ICON_SETTINGS = 4;
    private static final int ICON_PLAY = 5;
    private static final int ICON_DOWNLOAD = 6;
    private static final int ICON_TRASH = 7;
    private static final int ICON_PLUS = 8;
    private static final int ICON_CHECK = 9;
    private static final int ICON_CLOCK = 10;
    private static final int ICON_CUBE = 11;
    private static final int ICON_FOLDER_PLUS = 12;
    private static final int ICON_BOLT = 13;
    private static final int ICON_EXPORT = 14;
    private static final int ICON_CLOSE = 15;
    private static final int ICON_CODE = 16;

    private SharedPreferences prefs;
    private int currentTheme;
    private int currentTab;
    private boolean autoStartEnabled;
    private boolean checkUpdatesEnabled;
    private boolean fpsCounterEnabled;
    private boolean keepScreenOnEnabled;
    private int graphicsPreset;

    private List<LauncherStorage.ModEntry> mods = new ArrayList<>();
    private LinearLayout root;
    private ScrollView scrollView;
    private LinearLayout contentContainer;
    private TextView autoStartSubtitle;
    private TextView modsCountPill;
    private TextView validationResultView;
    private String validationText = "• Нажмите кнопку, чтобы проверить активные моды";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable autoStartRunnable;

    private static class Theme {
        int bgStart, bgEnd, card, cardAlt, accent, onAccent, text, textMuted, border, accentText, trackOff, success, danger;
        boolean glass;
    }

    private Theme getTheme() {
        Theme t = new Theme();
        if (currentTheme == 1) {
            t.bgStart = 0xFF0D111A;
            t.bgEnd = 0xFF181629;
            t.card = 0x1AFFFFFF;
            t.cardAlt = 0x14FFFFFF;
            t.accent = 0x4D7DD3FC;
            t.onAccent = 0xFFF0F9FF;
            t.text = 0xFFF0F9FF;
            t.textMuted = 0xFFB8C7DD;
            t.border = 0x38FFFFFF;
            t.accentText = 0xFF7DD3FC;
            t.trackOff = 0x66FFFFFF;
            t.success = 0xFF4ADE80;
            t.danger = 0xFFFF6B7A;
            t.glass = true;
        } else {
            t.bgStart = 0xFF111318;
            t.bgEnd = 0xFF111318;
            t.card = 0xFF1B1E24;
            t.cardAlt = 0xFF262931;
            t.accent = 0xFF3B4578;
            t.onAccent = 0xFFE0E4FF;
            t.text = 0xFFE0E4FF;
            t.textMuted = 0xFF9AA0B4;
            t.border = 0x00000000;
            t.accentText = 0xFFB8C7FF;
            t.trackOff = 0xFF5A5F6E;
            t.success = 0xFF35C77A;
            t.danger = 0xFFFF5C6C;
            t.glass = false;
        }
        return t;
    }
        private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private GradientDrawable cardBg(Theme t, int color, int radiusDp, boolean forceBorder) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (t.glass) g.setStroke(dp(1), t.border);
        else if (forceBorder) g.setStroke(dp(1), 0xFF2E323B);
        return g;
    }

    private GradientDrawable pillBg(Theme t, int color, boolean border) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(999));
        if (t.glass) g.setStroke(dp(1), t.border);
        else if (border) g.setStroke(dp(1), 0xFF2E323B);
        return g;
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) g.setStroke(dp(1), strokeColor);
        return g;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(value == null ? "" : value);
        tv.setTextSize(size);
        tv.setTextColor(color);
        tv.setIncludeFontPadding(false);
        tv.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private TextView makePill(Theme t, String value, int bgColor, int textColor) {
        TextView tv = text(value, 11, textColor, true);
        tv.setBackground(pillBg(t, bgColor, false));
        tv.setPadding(dp(10), dp(5), dp(10), dp(5));
        return tv;
    }

    private LinearLayout makeCard(Theme t) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(18), dp(18), dp(18));
        c.setBackground(cardBg(t, t.card, 24, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(14));
        c.setLayoutParams(lp);
        return c;
    }

    private LinearLayout makeButton(Theme t, String label, int iconType, boolean primary, Runnable onClick) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(18), 0, dp(18), 0);
        b.setClickable(true);
        b.setFocusable(true);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(22));
        if (primary) {
            bg.setColor(t.accent);
            if (t.glass) bg.setStroke(dp(1), t.border);
        } else {
            bg.setColor(t.cardAlt);
            bg.setStroke(dp(1), t.glass ? t.border : 0xFF2E323B);
        }
        b.setBackground(bg);
        b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));

        if (iconType != 0) {
            IconView iv = new IconView(this, iconType, primary ? t.onAccent : t.text);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(20), dp(20));
            ilp.setMargins(0, 0, dp(8), 0);
            iv.setLayoutParams(ilp);
            b.addView(iv);
        }

        b.addView(text(label, 15, primary ? t.onAccent : t.text, true));
        b.setOnClickListener(v -> { if (onClick != null) onClick.run(); });
        return b;
    }

    private LinearLayout makeSwitchRow(Theme t, String title, String subtitle, boolean checked, ToggleView.OnToggleListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = text(title, 15, t.text, true);
        TextView tvSub = text(subtitle, 12, t.textMuted, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, dp(4), 0, 0);
        tvSub.setLayoutParams(slp);

        col.addView(tvTitle);
        col.addView(tvSub);

        ToggleView sw = new ToggleView(this, checked, t.accent, t.trackOff, t.glass);
        sw.setOnToggleListener(listener);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(dp(54), dp(30));
        swLp.setMargins(dp(12), 0, 0, 0);
        sw.setLayoutParams(swLp);

        row.addView(col);
        row.addView(sw);
        return row;
    }
        private View makeDivider(Theme t) {
        View v = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.setMargins(0, dp(10), 0, dp(10));
        v.setLayoutParams(lp);
        v.setBackgroundColor(t.glass ? 0x22FFFFFF : 0xFF2A2D35);
        return v;
    }

    private TextView makeSectionLabel(Theme t, String value) {
        TextView tv = text(value, 13, t.accentText, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(16), 0, dp(10));
        tv.setLayoutParams(lp);
        return tv;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        prefs = getSharedPreferences("psychout_launcher", MODE_PRIVATE);
        currentTheme = prefs.getInt("theme", 0);
        autoStartEnabled = prefs.getBoolean("autostart", false);
        checkUpdatesEnabled = prefs.getBoolean("check_updates", true);
        fpsCounterEnabled = prefs.getBoolean("fps", true);
        keepScreenOnEnabled = prefs.getBoolean("keep_screen", true);
        graphicsPreset = prefs.getInt("graphics", 0);

        autoStartRunnable = () -> launchGame();

        reloadMods();
        buildUi(0);
        applyKeepScreenOn();
        if (autoStartEnabled) startAutoStartTimer(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelAutoStartTimer();
    }

    @Override
    public void onBackPressed() {
        if (currentTab != TAB_HOME) {
            currentTab = TAB_HOME;
            buildUi(0);
        } else {
            super.onBackPressed();
        }
    }

    private void reloadMods() {
        List<LauncherStorage.ModEntry> loaded = LauncherStorage.loadMods();
        mods = (loaded == null) ? new ArrayList<>() : new ArrayList<>(loaded);
    }

    private int countEnabledMods() {
        int count = 0;
        for (LauncherStorage.ModEntry m : mods) {
            if (m != null && m.enabled) count++;
        }
        return count;
    }

    private String getTabTitle() {
        if (currentTab == TAB_MODS) return "Моды";
        if (currentTab == TAB_WORKSHOP) return "Мастерская";
        if (currentTab == TAB_SETTINGS) return "Настройки";
        return "Главная";
    }

    private void buildUi(int scrollY) {
        Theme t = getTheme();

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{t.bgStart, t.bgEnd}));

        addHeader(t);

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(18), dp(6), dp(18), dp(20));
        contentContainer.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollView.addView(contentContainer);

        if (currentTab == TAB_HOME) renderHome(t);
        else if (currentTab == TAB_MODS) renderMods(t);
        else if (currentTab == TAB_WORKSHOP) renderWorkshop(t);
        else renderSettings(t);

        root.addView(scrollView);
        addBottomNav(t);

        setContentView(root);
        getWindow().setStatusBarColor(t.bgStart);
        getWindow().setNavigationBarColor(t.bgStart);

        if (scrollY > 0) {
            final int y = scrollY;
            scrollView.post(() -> scrollView.scrollTo(0, y));
        }
            }
        private void rebuildKeepScroll() {
        int y = scrollView == null ? 0 : scrollView.getScrollY();
        buildUi(y);
    }

    private void addHeader(Theme t) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(14), dp(20), dp(10));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView label = text("PSYCHOUT LAUNCHER", 11, t.accentText, true);
        label.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.setMargins(0, 0, 0, dp(3));
        label.setLayoutParams(labelLp);

        left.addView(label);
        left.addView(text(getTabTitle(), 28, t.text, true));

        TextView themePill = text(currentTheme == 0 ? "Material You" : "Liquid Glass", 12, t.text, true);
        themePill.setBackground(pillBg(t, t.cardAlt, true));
        themePill.setPadding(dp(14), dp(8), dp(14), dp(8));
        themePill.setGravity(Gravity.CENTER);
        themePill.setClickable(true);
        themePill.setOnClickListener(v -> toggleTheme());

        header.addView(left);
        header.addView(themePill);
        root.addView(header);
    }

    private void toggleTheme() {
        currentTheme = currentTheme == 0 ? 1 : 0;
        prefs.edit().putInt("theme", currentTheme).apply();
        rebuildKeepScroll();
        Toast.makeText(this, currentTheme == 0 ? "Тема: Material You" : "Тема: Liquid Glass", Toast.LENGTH_SHORT).show();
    }

    private void addBottomNav(Theme t) {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(8), dp(8), dp(8), dp(10));
        nav.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        GradientDrawable navBg = new GradientDrawable();
        navBg.setColor(t.card);
        float r = dp(24);
        navBg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        navBg.setStroke(dp(1), t.glass ? t.border : 0x1AFFFFFF);
        nav.setBackground(navBg);

        String[] labels = {"Главная", "Моды", "Мастерская", "Настройки"};
        int[] icons = {ICON_HOME, ICON_MODS, ICON_WORKSHOP, ICON_SETTINGS};

        for (int i = 0; i < 4; i++) {
            final int index = i;
            boolean selected = currentTab == i;

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setClickable(true);
            item.setFocusable(true);
            item.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            FrameLayout iconBox = new FrameLayout(this);
            iconBox.setLayoutParams(new FrameLayout.LayoutParams(dp(58), dp(30), Gravity.CENTER_HORIZONTAL));
            if (selected) iconBox.setBackground(pillBg(t, t.accent, false));

            IconView icon = new IconView(this, icons[i], selected ? t.onAccent : t.textMuted);
            icon.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
            iconBox.addView(icon);

            TextView tv = text(labels[i], 11, selected ? t.text : t.textMuted, selected);
            tv.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tvLp.setMargins(0, dp(5), 0, 0);
            tv.setLayoutParams(tvLp);

            item.addView(iconBox);
            item.addView(tv);
            item.setOnClickListener(v -> {
                if (currentTab != index) {
                    currentTab = index;
                    buildUi(0);
                }
            });
            nav.addView(item);
        }
        root.addView(nav);
    }
        private void renderHome(Theme t) {
        LinearLayout engine = makeCard(t);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout badge = new FrameLayout(this);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
        badge.setBackground(rounded(t.accent, 18, t.glass ? t.border : 0));
        IconView cube = new IconView(this, ICON_CUBE, t.onAccent);
        cube.setLayoutParams(new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        badge.addView(cube);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        infoLp.setMargins(dp(14), 0, 0, 0);
        info.setLayoutParams(infoLp);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("PsychOut Engine", 18, t.text, true);
        TextView ver = makePill(t, "v1.0.0", t.accent, t.onAccent);
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        verLp.setMargins(dp(8), 0, 0, 0);
        ver.setLayoutParams(verLp);

        titleRow.addView(title);
        titleRow.addView(ver);

        TextView path = text("/sdcard/.PsychOutEngine", 12, t.textMuted, false);
        LinearLayout.LayoutParams pathLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pathLp.setMargins(0, dp(5), 0, 0);
        path.setLayoutParams(pathLp);

        info.addView(titleRow);
        info.addView(path);
        top.addView(badge);
        top.addView(info);
        engine.addView(top);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams statsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statsLp.setMargins(0, dp(16), 0, 0);
        stats.setLayoutParams(statsLp);

        stats.addView(makeStatBox(t, "Свободно в памяти", LauncherStorage.getFreeSpaceText(), true));
        stats.addView(makeStatBox(t, "Статус модов", "Активно: " + countEnabledMods() + " из " + mods.size(), false));
        engine.addView(stats);
        contentContainer.addView(engine);

        LinearLayout launch = makeButton(t, "ЗАПУСТИТЬ ИГРУ", ICON_PLAY, true, () -> launchGame());
        LinearLayout.LayoutParams launchLp = (LinearLayout.LayoutParams) launch.getLayoutParams();
        launchLp.height = dp(64);
        launchLp.setMargins(0, 0, 0, dp(14));
        launch.setLayoutParams(launchLp);
        GradientDrawable launchBg = new GradientDrawable();
        launchBg.setCornerRadius(dp(24));
        launchBg.setColor(t.accent);
        if (t.glass) launchBg.setStroke(dp(1), t.border);
        launch.setBackground(launchBg);
        contentContainer.addView(launch);

        LinearLayout auto = makeCard(t);
        LinearLayout autoRow = new LinearLayout(this);
        autoRow.setOrientation(LinearLayout.HORIZONTAL);
        autoRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout autoCol = new LinearLayout(this);
        autoCol.setOrientation(LinearLayout.VERTICAL);
        autoCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView autoTitle = text("Автозапуск (3 сек)", 16, t.text, true);
        autoStartSubtitle = text(autoStartEnabled ? "Включено • Запуск через 3 сек" : "Отключено • Нажмите для запуска таймера", 12, t.textMuted, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.setMargins(0, dp(4), 0, 0);
        autoStartSubtitle.setLayoutParams(subLp);

        autoCol.addView(autoTitle);
        autoCol.addView(autoStartSubtitle);

        ToggleView autoSwitch = new ToggleView(this, autoStartEnabled, t.accent, t.trackOff, t.glass);
        autoSwitch.setOnToggleListener(checked -> {
            autoStartEnabled = checked;
            prefs.edit().putBoolean("autostart", checked).apply();
            updateAutoStartSubtitle();
            if (checked) startAutoStartTimer(true);
            else cancelAutoStartTimer();
        });
        LinearLayout.LayoutParams autoSwLp = new LinearLayout.LayoutParams(dp(54), dp(30));
        autoSwLp.setMargins(dp(12), 0, 0, 0);
        autoSwitch.setLayoutParams(autoSwLp);

        autoRow.addView(autoCol);
        autoRow.addView(autoSwitch);
        auto.addView(autoRow);
        contentContainer.addView(auto);

        LinearLayout update = makeCard(t);
        LinearLayout updateHead = new LinearLayout(this);
        updateHead.setOrientation(LinearLayout.HORIZONTAL);
        updateHead.setGravity(Gravity.CENTER_VERTICAL);

        TextView updateTitle = text("Обновление движка", 16, t.text, true);
        updateTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView updatePill = makePill(t, "v1.1.0 доступно", withAlpha(t.success, 40), t.success);

        updateHead.addView(updateTitle);
        updateHead.addView(updatePill);
        update.addView(updateHead);

        TextView changelog = text(
                "• Ускорена компиляция HScript и Lua-шейдеров на Android\n" +
                "• Исправлен вылет при горячей перезагрузке Chart Editor\n" +
                "• Добавлена поддержка кастомных тач-кнопок Hitbox",
                13, t.textMuted, false
        );
        changelog.setLineSpacing(0, 1.35f);
        LinearLayout.LayoutParams changeLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        changeLp.setMargins(0, dp(14), 0, 0);
        changelog.setLayoutParams(changeLp);
        update.addView(changelog);

        LinearLayout installUpdate = makeButton(t, "Установить v1.1.0 (Готово)", ICON_DOWNLOAD, false,
                () -> showCustomDialog("Обновление движка", "Версия v1.1.0 уже загружена. Установить сейчас?", "Установить",
                        () -> Toast.makeText(this, "Обновление установлено (демо)", Toast.LENGTH_SHORT).show())
        );
        LinearLayout.LayoutParams installLp = (LinearLayout.LayoutParams) installUpdate.getLayoutParams();
        installLp.setMargins(0, dp(16), 0, 0);
        installUpdate.setLayoutParams(installLp);
        update.addView(installUpdate);
        contentContainer.addView(update);

        LinearLayout links = new LinearLayout(this);
        links.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams linksLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        linksLp.setMargins(0, 0, 0, dp(14));
        links.setLayoutParams(linksLp);
        links.addView(makeLinkCard(t, "GitHub", "Исходный код", ICON_CODE, true));
        links.addView(makeLinkCard(t, "GameBanana", "Моды и порты", ICON_CUBE, false));
        contentContainer.addView(links);
        }
        private LinearLayout makeStatBox(Theme t, String label, String value, boolean first) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(12), dp(12), dp(12));
        box.setBackground(cardBg(t, t.cardAlt, 18, false));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (!first) lp.setMargins(dp(10), 0, 0, 0);
        box.setLayoutParams(lp);

        TextView l = text(label, 11, t.textMuted, false);
        l.setSingleLine(true);
        l.setEllipsize(TextUtils.TruncateAt.END);

        TextView v = text(value, 15, t.text, true);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.setMargins(0, dp(6), 0, 0);
        v.setLayoutParams(vlp);

        box.addView(l);
        box.addView(v);
        return box;
    }

    private LinearLayout makeLinkCard(Theme t, String title, String subtitle, int iconType, boolean first) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        c.setBackground(cardBg(t, t.card, 22, false));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (first) lp.setMargins(0, 0, dp(7), 0);
        else lp.setMargins(dp(7), 0, 0, 0);
        c.setLayoutParams(lp);

        FrameLayout iconBox = new FrameLayout(this);
        iconBox.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        iconBox.setBackground(cardBg(t, t.cardAlt, 14, false));
        IconView icon = new IconView(this, iconType, t.accentText);
        icon.setLayoutParams(new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        iconBox.addView(icon);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMargins(dp(10), 0, 0, 0);
        texts.setLayoutParams(textsLp);

        TextView titleTv = text(title, 14, t.text, true);
        TextView subTv = text(subtitle, 11, t.textMuted, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.setMargins(0, dp(3), 0, 0);
        subTv.setLayoutParams(subLp);

        texts.addView(titleTv);
        texts.addView(subTv);
        c.addView(iconBox);
        c.addView(texts);
        c.setClickable(true);
        c.setOnClickListener(v -> Toast.makeText(this, title + ": ссылка откроется в браузере", Toast.LENGTH_SHORT).show());
        return c;
    }

    private void renderMods(Theme t) {
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.setMargins(0, 0, 0, dp(14));
        topRow.setLayoutParams(rowLp);

        LinearLayout install = makeButton(t, "Установить мод (.zip)", ICON_PLUS, true, () -> openModPicker());
        LinearLayout.LayoutParams installLp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        installLp.setMargins(0, 0, dp(10), 0);
        install.setLayoutParams(installLp);

        modsCountPill = makePill(t, "Вкл: " + countEnabledMods() + " / " + mods.size(), t.cardAlt, t.text);
        modsCountPill.setTextSize(12);
        modsCountPill.setPadding(dp(14), dp(10), dp(14), dp(10));
        modsCountPill.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        topRow.addView(install);
        topRow.addView(modsCountPill);
        contentContainer.addView(topRow);

        if (mods.isEmpty()) {
            LinearLayout empty = makeCard(t);
            TextView e1 = text("Модов пока нет", 16, t.text, true);
            TextView e2 = text("Нажмите «Установить мод (.zip)», чтобы добавить мод.", 12, t.textMuted, false);
            LinearLayout.LayoutParams e2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            e2Lp.setMargins(0, dp(6), 0, 0);
            e2.setLayoutParams(e2Lp);
            empty.addView(e1);
            empty.addView(e2);
            contentContainer.addView(empty);
            return;
        }

        for (int i = 0; i < mods.size(); i++) {
            contentContainer.addView(makeModCard(t, mods.get(i), i));
        }
    }
        private LinearLayout makeModCard(Theme t, final LauncherStorage.ModEntry mod, int index) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(cardBg(t, t.card, 24, false));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(cardLp);

        TextView icon = text(initials(mod.title), 18, Color.WHITE, true);
        icon.setGravity(Gravity.CENTER);
        int[] palette = iconColors(index);
        GradientDrawable iconBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{palette[0], palette[1]});
        iconBg.setCornerRadius(dp(16));
        icon.setBackground(iconBg);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(50), dp(50)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        midLp.setMargins(dp(12), 0, dp(8), 0);
        mid.setLayoutParams(midLp);

        TextView title = text(safe(mod.title, "Без названия"), 16, t.text, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);

        TextView desc = text(safe(mod.description, "Описание отсутствует"), 12, t.textMuted, false);
        desc.setMaxLines(2);
        desc.setEllipsize(TextUtils.TruncateAt.END);
        desc.setLineSpacing(0, 1.15f);
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descLp.setMargins(0, dp(4), 0, 0);
        desc.setLayoutParams(descLp);

        mid.addView(title);
        mid.addView(desc);

        ToggleView sw = new ToggleView(this, mod.enabled, t.accent, t.trackOff, t.glass);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(dp(54), dp(30));
        swLp.setMargins(0, 0, dp(10), 0);
        sw.setLayoutParams(swLp);
        sw.setOnToggleListener(checked -> {
            mod.enabled = checked;
            LauncherStorage.saveModsList(mods);
            updateModsCountPill();
        });

        FrameLayout trashBox = new FrameLayout(this);
        trashBox.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        IconView trash = new IconView(this, ICON_TRASH, t.textMuted);
        trash.setLayoutParams(new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        trashBox.addView(trash);
        trashBox.setClickable(true);
        trashBox.setOnClickListener(v -> showCustomDialog(
                "Удалить мод?",
                "Удалить «" + safe(mod.title, "мод") + "» и все его файлы?",
                "Удалить",
                () -> {
                    try {
                        if (mod.folder != null) LauncherStorage.deleteRecursive(mod.folder);
                    } catch (Throwable ignored) {}
                    mods.remove(mod);
                    LauncherStorage.saveModsList(mods);
                    Toast.makeText(this, "Мод удалён", Toast.LENGTH_SHORT).show();
                    buildUi(0);
                }
        ));

        card.addView(icon);
        card.addView(mid);
        card.addView(sw);
        card.addView(trashBox);

        card.setLongClickable(true);
        card.setOnLongClickListener(v -> {
            try {
                File zip = LauncherStorage.exportModToZip(this, mod);
                if (zip != null) Toast.makeText(this, "Экспортировано: " + zip.getAbsolutePath(), Toast.LENGTH_LONG).show();
                else Toast.makeText(this, "Не удалось экспортировать мод", Toast.LENGTH_SHORT).show();
            } catch (Throwable e) {
                Toast.makeText(this, "Ошибка экспорта: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        return card;
    }

    private void updateModsCountPill() {
        if (modsCountPill != null) modsCountPill.setText("Вкл: " + countEnabledMods() + " / " + mods.size());
    }

    private int[] iconColors(int index) {
        int[][] palette = {
                {0xFFF24B6A, 0xFFFF6B6B}, {0xFFC13BFF, 0xFF8B5CFF}, {0xFFFFB300, 0xFFFF8A00},
                {0xFF2BD67B, 0xFF19B5A5}, {0xFF2EA8FF, 0xFF4D7DD3}, {0xFFFF4D4D, 0xFFFF7A45}
        };
        return palette[index % palette.length];
    }

    private String initials(String value) {
        if (value == null) return "?";
        String[] parts = value.trim().replace('-', ' ').split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return "?";
        StringBuilder sb = new StringBuilder();
        sb.append(Character.toUpperCase(parts[0].charAt(0)));
        if (parts.length > 1 && !parts[1].isEmpty()) sb.append(Character.toUpperCase(parts[1].charAt(0)));
        return sb.toString();
    }

    private String safe(String value, String fallback) {
        return (value == null || value.trim().isEmpty()) ? fallback : value;
    }

    private void openModPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_INSTALL);
        } catch (Throwable e) {
            Toast.makeText(this, "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_INSTALL && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String displayName = uri.getLastPathSegment();
            if (displayName == null) displayName = "mod.zip";
            try {
                String result = LauncherStorage.installModFromUri(this, uri, displayName);
                Toast.makeText(this, result == null ? "Мод установлен" : result, Toast.LENGTH_LONG).show();
                reloadMods();
                buildUi(0);
            } catch (Throwable e) {
                Toast.makeText(this, "Ошибка установки: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }
    private void renderWorkshop(Theme t) {
        LinearLayout create = makeCard(t);
        create.addView(text("Создать новый мод", 16, t.text, true));
        TextView createSub = text("Генератор чистой структуры каталогов в /mods/", 12, t.textMuted, false);
        LinearLayout.LayoutParams createSubLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        createSubLp.setMargins(0, dp(4), 0, 0);
        createSub.setLayoutParams(createSubLp);
        create.addView(createSub);

        final EditText input = new EditText(this);
        input.setHint("Название мода (например, VS Neon)");
        input.setHintTextColor(t.textMuted);
        input.setTextColor(t.text);
        input.setTextSize(14);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackground(cardBg(t, t.cardAlt, 18, false));
        input.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        inputLp.setMargins(0, dp(14), 0, dp(10));
        input.setLayoutParams(inputLp);
        create.addView(input);

        create.addView(makeChipRow(t, new String[]{"songs/", "characters/", "stages/", "scripts/"}));
        create.addView(makeChipRow(t, new String[]{"global/", "pack.json"}));

        LinearLayout createBtn = makeButton(t, "Создать структуру", ICON_FOLDER_PLUS, true, () -> createModStructure(input));
        LinearLayout.LayoutParams createBtnLp = (LinearLayout.LayoutParams) createBtn.getLayoutParams();
        createBtnLp.setMargins(0, dp(14), 0, 0);
        createBtn.setLayoutParams(createBtnLp);
        create.addView(createBtn);
        contentContainer.addView(create);

        LinearLayout validate = makeCard(t);
        validate.addView(text("Экспресс-проверка модов", 16, t.text, true));
        TextView valSub = text("Валидация pack.json, Lua-скриптов и иконок перед запуском", 12, t.textMuted, false);
        LinearLayout.LayoutParams valSubLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valSubLp.setMargins(0, dp(4), 0, 0);
        valSub.setLayoutParams(valSubLp);
        validate.addView(valSub);

        LinearLayout checkBtn = makeButton(t, "Проверить активные моды", ICON_CHECK, true, () -> {
            String result = LauncherStorage.validateActiveMods();
            if (result == null || result.trim().isEmpty()) result = "Проверка завершена";
            validationText = result;
            if (validationResultView != null) validationResultView.setText(validationText);
            Toast.makeText(this, "Проверка активных модов завершена", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams checkLp = (LinearLayout.LayoutParams) checkBtn.getLayoutParams();
        checkLp.setMargins(0, dp(14), 0, 0);
        checkBtn.setLayoutParams(checkLp);
        validate.addView(checkBtn);

        validationResultView = text(validationText, 13, t.text, false);
        validationResultView.setLineSpacing(0, 1.3f);
        validationResultView.setPadding(dp(14), dp(12), dp(14), dp(12));
        validationResultView.setBackground(cardBg(t, t.cardAlt, 18, false));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resLp.setMargins(0, dp(12), 0, 0);
        validationResultView.setLayoutParams(resLp);
        validate.addView(validationResultView);

        LinearLayout optimize = makeButton(t, "Оптимизировать моды для мобильных", ICON_BOLT, false, () -> {
            String result = LauncherStorage.optimizeModsForMobile();
            Toast.makeText(this, result == null ? "Оптимизация завершена" : result, Toast.LENGTH_LONG).show();
        });
        LinearLayout.LayoutParams optLp = (LinearLayout.LayoutParams) optimize.getLayoutParams();
        optLp.setMargins(0, dp(12), 0, 0);
        optimize.setLayoutParams(optLp);
        validate.addView(optimize);
        contentContainer.addView(validate);
        LinearLayout storage = makeCard(t);
        LinearLayout storageHead = new LinearLayout(this);
        storageHead.setOrientation(LinearLayout.HORIZONTAL);
        storageHead.setGravity(Gravity.CENTER_VERTICAL);

        TextView storageTitle = text("Диагностика хранилища", 16, t.text, true);
        storageTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        File base = new File(Environment.getExternalStorageDirectory(), ".PsychOutEngine");
        long sizeMods = dirSize(new File(base, "mods"));
        long sizeAssets = dirSize(new File(base, "assets"));
        long sizeSaves = dirSize(new File(base, "saves"));
        long totalSize = sizeMods + sizeAssets + sizeSaves;

        TextView storageTotal = text(totalSize > 0 ? formatSize(totalSize) : "—", 13, t.text, true);
        storageHead.addView(storageTitle);
        storageHead.addView(storageTotal);
        storage.addView(storageHead);

        float[] parts = (totalSize > 0)
                ? new float[]{sizeMods / (float) totalSize, sizeAssets / (float) totalSize, sizeSaves / (float) totalSize}
                : new float[]{0.62f, 0.08f, 0.12f};

        int barBg = t.glass ? 0x22FFFFFF : 0xFF2A2D35;
        StorageBarView bar = new StorageBarView(this, parts, new int[]{t.accentText, 0xFFC58CFF, t.success}, barBg);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10));
        barLp.setMargins(0, dp(14), 0, dp(12));
        bar.setLayoutParams(barLp);
        storage.addView(bar);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.HORIZONTAL);
        labels.addView(makeStorageLabel(t, t.accentText, "mods/ (" + formatSize(sizeMods) + ")", true));
        labels.addView(makeStorageLabel(t, 0xFFC58CFF, "assets/ (" + formatSize(sizeAssets) + ")", false));
        labels.addView(makeStorageLabel(t, t.success, "saves/ (" + formatSize(sizeSaves) + ")", false));
        storage.addView(labels);

        LinearLayout clear = makeButton(t, "Очистить кэш", ICON_TRASH, false, () -> {
            clearCacheDir();
            Toast.makeText(this, "Кэш очищен", Toast.LENGTH_SHORT).show();
            rebuildKeepScroll();
        });
        LinearLayout.LayoutParams clearLp = (LinearLayout.LayoutParams) clear.getLayoutParams();
        clearLp.setMargins(0, dp(14), 0, 0);
        clear.setLayoutParams(clearLp);
        storage.addView(clear);
        contentContainer.addView(storage);

        LinearLayout crash = makeCard(t);
        crash.addView(text("Аварийный лог", 16, t.text, true));
        TextView crashSub = text("Последний crash-лог движка", 12, t.textMuted, false);
        LinearLayout.LayoutParams crashSubLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crashSubLp.setMargins(0, dp(4), 0, 0);
        crashSub.setLayoutParams(crashSubLp);
        crash.addView(crashSub);

        LinearLayout crashBtn = makeButton(t, "Показать последний краш-лог", ICON_DOWNLOAD, false, () -> {
            String log = LauncherStorage.getLatestCrashLog();
            if (log == null || log.trim().isEmpty()) Toast.makeText(this, "Краш-логов нет", Toast.LENGTH_SHORT).show();
            else showCustomDialog("Последний краш-лог", log, "Понятно", null);
        });
        LinearLayout.LayoutParams crashBtnLp = (LinearLayout.LayoutParams) crashBtn.getLayoutParams();
        crashBtnLp.setMargins(0, dp(14), 0, 0);
        crashBtn.setLayoutParams(crashBtnLp);
        crash.addView(crashBtn);
        contentContainer.addView(crash);
    }

    private LinearLayout makeChipRow(Theme t, String[] values) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.setMargins(0, 0, 0, dp(8));
        row.setLayoutParams(rowLp);

        for (String value : values) {
            TextView chip = text(value, 12, t.text, false);
            chip.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            chip.setBackground(cardBg(t, t.cardAlt, 10, false));
            chip.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(8), 0);
            chip.setLayoutParams(lp);
            row.addView(chip);
        }
        return row;
    }

    private LinearLayout makeStorageLabel(Theme t, int color, String label, boolean first) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (!first) lp.setMargins(dp(6), 0, 0, 0);
        item.setLayoutParams(lp);

        View dot = new View(this);
        dot.setLayoutParams(new LinearLayout.LayoutParams(dp(8), dp(8)));
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(color);
        dot.setBackground(dg);
        item.addView(dot);

        TextView tv = text(label, 11, t.textMuted, false);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(dp(6), 0, 0, 0);
        tv.setLayoutParams(tlp);
        item.addView(tv);
        return item;
    }
        private void createModStructure(EditText input) {
        String raw = input.getText().toString().trim();
        if (raw.isEmpty()) {
            Toast.makeText(this, "Введите название мода", Toast.LENGTH_SHORT).show();
            return;
        }
        String name = raw.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (name.trim().isEmpty()) name = "NewMod";

        File base = new File(Environment.getExternalStorageDirectory(), ".PsychOutEngine/mods");
        File folder = new File(base, name);
        if (!folder.exists() && !folder.mkdirs()) {
            Toast.makeText(this, "Не удалось создать папку", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] dirs = {"songs", "characters", "stages", "scripts", "global"};
        for (String dir : dirs) {
            File child = new File(folder, dir);
            if (!child.exists()) child.mkdirs();
        }

        File pack = new File(folder, "pack.json");
        if (!pack.exists()) {
            try (FileOutputStream fos = new FileOutputStream(pack)) {
                String json = "{\n  \"name\": \"" + name + "\",\n  \"version\": \"1.0.0\"\n}\n";
                fos.write(json.getBytes());
            } catch (IOException ignored) {}
        }

        reloadMods();
        input.setText("");
        Toast.makeText(this, "Создана структура /mods/" + name + "/", Toast.LENGTH_LONG).show();
    }

    private void renderSettings(Theme t) {
        contentContainer.addView(makeSectionLabel(t, "Внешний вид и лаунчер"));

        LinearLayout styleCard = makeCard(t);
        styleCard.addView(text("Стиль интерфейса", 16, t.text, true));
        TextView styleSub = text("Мгновенная смена дизайн-системы всего приложения", 12, t.textMuted, false);
        LinearLayout.LayoutParams styleSubLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        styleSubLp.setMargins(0, dp(4), 0, 0);
        styleSub.setLayoutParams(styleSubLp);
        styleCard.addView(styleSub);

        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams themeRowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        themeRowLp.setMargins(0, dp(14), 0, 0);
        themeRow.setLayoutParams(themeRowLp);

        themeRow.addView(makeThemeCard(t, 0, "Material You", "Тональный тёмный", "M3", new int[]{0xFFB8C7FF, 0xFF7C86C9}, true));
        themeRow.addView(makeThemeCard(t, 1, "Liquid Glass", "Blur 20px и блики", "iOS", new int[]{0xFF7DD3FC, 0xFF8B7DFF}, false));
        styleCard.addView(themeRow);
        contentContainer.addView(styleCard);

        LinearLayout switches = makeCard(t);
        switches.addView(makeSwitchRow(t, "Автозапуск через 3 сек", "Синхронизировано с главным экраном", autoStartEnabled, checked -> {
            autoStartEnabled = checked;
            prefs.edit().putBoolean("autostart", checked).apply();
            updateAutoStartSubtitle();
        }));
        switches.addView(makeDivider(t));
        switches.addView(makeSwitchRow(t, "Проверять обновления при входе", "Запрос к GitHub Releases API при старте", checkUpdatesEnabled, checked -> {
            checkUpdatesEnabled = checked;
            prefs.edit().putBoolean("check_updates", checked).apply();
        }));
        contentContainer.addView(switches);

        contentContainer.addView(makeSectionLabel(t, "Быстрые пресеты движка"));

        LinearLayout presetCard = makeCard(t);
        presetCard.addView(text("Пресет графики", 16, t.text, true));

        String[] presets = {"Стандарт (60 FPS, сбалансированный)", "Слабый телефон (Low-End)", "Максимум (Shaders ON)"};

        for (int i = 0; i < presets.length; i++) {
            final int index = i;
            LinearLayout row = makeRadioRow(t, presets[i], graphicsPreset == i, () -> {
                graphicsPreset = index;
                prefs.edit().putInt("graphics", index).apply();
                rebuildKeepScroll();
            });
            LinearLayout.LayoutParams rowLp = (LinearLayout.LayoutParams) row.getLayoutParams();
            if (i == 0) rowLp.setMargins(0, dp(14), 0, dp(10));
            row.setLayoutParams(rowLp);
            presetCard.addView(row);
        }

        presetCard.addView(makeDivider(t));
        presetCard.addView(makeSwitchRow(t, "Счётчик FPS", "Оверлей кадров и памяти в углу экрана", fpsCounterEnabled, checked -> {
            fpsCounterEnabled = checked;
            prefs.edit().putBoolean("fps", checked).apply();
        }));
        presetCard.addView(makeDivider(t));
        presetCard.addView(makeSwitchRow(t, "Не выключать экран", "Блокировка спящего режима во время игры", keepScreenOnEnabled, checked -> {
            keepScreenOnEnabled = checked;
            prefs.edit().putBoolean("keep_screen", checked).apply();
            applyKeepScreenOn();
        }));
        contentContainer.addView(presetCard);
        }
        private LinearLayout makeThemeCard(Theme t, int themeId, String title, String subtitle, String badge, int[] gradient, boolean first) {
        boolean selected = currentTheme == themeId;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setMinimumHeight(dp(122));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        bg.setColor(selected ? t.accent : t.cardAlt);
        if (selected) bg.setStroke(dp(2), t.accentText);
        else bg.setStroke(dp(1), t.glass ? t.border : 0xFF2E323B);
        card.setBackground(bg);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (first) cardLp.setMargins(0, 0, dp(6), 0);
        else cardLp.setMargins(dp(6), 0, 0, 0);
        card.setLayoutParams(cardLp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        View dot = new View(this);
        dot.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));
        GradientDrawable dotBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, gradient);
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setStroke(dp(1), 0x55FFFFFF);
        dot.setBackground(dotBg);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));

        TextView badgeTv = text(badge, 10, selected ? t.onAccent : t.textMuted, true);

        top.addView(dot);
        top.addView(spacer);
        top.addView(badgeTv);
        card.addView(top);

        TextView titleTv = text(title, 15, selected ? t.onAccent : t.text, true);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.setMargins(0, dp(12), 0, 0);
        titleTv.setLayoutParams(titleLp);
        card.addView(titleTv);

        TextView subTv = text(subtitle, 11, selected ? withAlpha(t.onAccent, 200) : t.textMuted, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.setMargins(0, dp(4), 0, 0);
        subTv.setLayoutParams(subLp);
        card.addView(subTv);

        card.setClickable(true);
        card.setOnClickListener(v -> {
            if (currentTheme != themeId) {
                currentTheme = themeId;
                prefs.edit().putInt("theme", themeId).apply();
                rebuildKeepScroll();
                Toast.makeText(this, "Тема: " + title, Toast.LENGTH_SHORT).show();
            }
        });
        return card;
    }

    private LinearLayout makeRadioRow(Theme t, String label, boolean selected, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), 0, dp(16), 0);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        if (selected) {
            bg.setColor(t.accent);
            bg.setStroke(dp(2), t.accentText);
        } else {
            bg.setColor(t.cardAlt);
            bg.setStroke(dp(1), t.glass ? t.border : 0xFF2E323B);
        }
        row.setBackground(bg);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        rowLp.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(rowLp);

        TextView tv = text(label, 14, selected ? t.onAccent : t.text, true);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        RadioView radio = new RadioView(this);
        radio.setRadioColors(selected ? t.onAccent : t.textMuted, t.textMuted);
        radio.setRadioSelected(selected);
        radio.setLayoutParams(new LinearLayout.LayoutParams(dp(20), dp(20)));
        row.addView(radio);

        row.setClickable(true);
        row.setOnClickListener(v -> { if (onClick != null) onClick.run(); });
        return row;
    }

    private void updateAutoStartSubtitle() {
        if (autoStartSubtitle != null) {
            autoStartSubtitle.setText(autoStartEnabled ? "Включено • Запуск через 3 сек" : "Отключено • Нажмите для запуска таймера");
        }
    }

    private void startAutoStartTimer(boolean showToast) {
        handler.removeCallbacks(autoStartRunnable);
        handler.postDelayed(autoStartRunnable, 3000);
        if (showToast) Toast.makeText(this, "Автозапуск через 3 секунды", Toast.LENGTH_SHORT).show();
    }

    private void cancelAutoStartTimer() {
        if (autoStartRunnable != null) handler.removeCallbacks(autoStartRunnable);
    }

    private void launchGame() {
        cancelAutoStartTimer();
        try {
            Class<?> clazz = Class.forName("com.stepspro.psychout.MainActivity");
            startActivity(new Intent(this, clazz));
        } catch (Throwable e) {
            Toast.makeText(this, "Не удалось запустить игру: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void applyKeepScreenOn() {
        if (keepScreenOnEnabled) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private long dirSize(File file) {
        if (file == null || !file.exists()) return 0;
        if (file.isFile()) return file.length();
        File[] children = file.listFiles();
        if (children == null) return 0;
        long size = 0;
        for (File child : children) size += dirSize(child);
        return size;
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "0 Б";
        if (bytes >= 1073741824L) return String.format(Locale.US, "%.1f ГБ", bytes / 1073741824.0);
        if (bytes >= 1048576L) return String.format(Locale.US, "%.0f МБ", bytes / 1048576.0);
        if (bytes >= 1024L) return String.format(Locale.US, "%.0f КБ", bytes / 1024.0);
        return bytes + " Б";
    }

    private void clearCacheDir() {
        File cache = getCacheDir();
        if (cache == null || !cache.exists()) return;
        File[] children = cache.listFiles();
        if (children == null) return;
        for (File child : children) {
            try { LauncherStorage.deleteRecursive(child); } catch (Throwable ignored) {}
        }
                               }
        private void showCustomDialog(final String title, final String message, final String actionText, final Runnable onAction) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final Theme t = getTheme();

        FrameLayout wrapper = new FrameLayout(this);
        wrapper.setPadding(dp(20), dp(20), dp(20), dp(20));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(22), dp(22), dp(22), dp(22));
        card.setBackground(cardBg(t, t.card, 28, true));
        card.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(text(title, 19, t.text, true));

        TextView msgTv = text(message == null ? "" : message, 14, t.textMuted, false);
        msgTv.setLineSpacing(0, 1.3f);

        if (message != null && message.length() > 260) {
            ScrollView sc = new ScrollView(this);
            msgTv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            sc.addView(msgTv);
            LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280));
            scLp.setMargins(0, dp(12), 0, 0);
            sc.setLayoutParams(scLp);
            card.addView(sc);
        } else {
            LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            msgLp.setMargins(0, dp(12), 0, 0);
            msgTv.setLayoutParams(msgLp);
            card.addView(msgTv);
        }

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsLp.setMargins(0, dp(20), 0, 0);
        buttons.setLayoutParams(buttonsLp);

        TextView cancel = makeDialogButton(t, "Отмена", false);
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        cancelLp.setMargins(0, 0, dp(8), 0);
        cancel.setLayoutParams(cancelLp);
        cancel.setOnClickListener(v -> dialog.dismiss());

        TextView action = makeDialogButton(t, actionText == null ? "OK" : actionText, true);
        action.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        action.setOnClickListener(v -> {
            dialog.dismiss();
            if (onAction != null) onAction.run();
        });

        buttons.addView(cancel);
        buttons.addView(action);
        card.addView(buttons);
        wrapper.addView(card);
        dialog.setContentView(wrapper);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attrs = window.getAttributes();
            attrs.dimAmount = 0.65f;
            window.setAttributes(attrs);
        }
    }

    private TextView makeDialogButton(Theme t, String label, boolean primary) {
        TextView tv = text(label, 14, primary ? t.onAccent : t.text, true);
        tv.setGravity(Gravity.CENTER);
        tv.setClickable(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        if (primary) {
            bg.setColor(t.accent);
            if (t.glass) bg.setStroke(dp(1), t.border);
        } else {
            bg.setColor(t.cardAlt);
            bg.setStroke(dp(1), t.glass ? t.border : 0xFF2E323B);
        }
        tv.setBackground(bg);
        return tv;
            }
        private class IconView extends View {
        private final int type, color;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public IconView(Context context, int type, int color) {
            super(context);
            this.type = type;
            this.color = color;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(color);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w / 2f, cy = h / 2f;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.8f));

            if (type == ICON_HOME) {
                path.reset();
                path.moveTo(w * 0.12f, h * 0.50f); path.lineTo(w * 0.50f, h * 0.14f); path.lineTo(w * 0.88f, h * 0.50f);
                path.moveTo(w * 0.22f, h * 0.46f); path.lineTo(w * 0.22f, h * 0.86f); path.lineTo(w * 0.78f, h * 0.86f); path.lineTo(w * 0.78f, h * 0.46f);
                canvas.drawPath(path, paint);
            } else if (type == ICON_MODS) {
                float r = w * 0.07f;
                canvas.drawRoundRect(new RectF(w * 0.16f, h * 0.16f, w * 0.44f, h * 0.44f), r, r, paint);
                canvas.drawRoundRect(new RectF(w * 0.56f, h * 0.16f, w * 0.84f, h * 0.44f), r, r, paint);
                canvas.drawRoundRect(new RectF(w * 0.16f, h * 0.56f, w * 0.44f, h * 0.84f), r, r, paint);
                canvas.drawRoundRect(new RectF(w * 0.56f, h * 0.56f, w * 0.84f, h * 0.84f), r, r, paint);
            } else if (type == ICON_WORKSHOP) {
                path.reset();
                path.moveTo(w * 0.22f, h * 0.78f); path.lineTo(w * 0.58f, h * 0.42f);
                canvas.drawPath(path, paint);
                canvas.drawArc(new RectF(w * 0.54f, h * 0.10f, w * 0.90f, h * 0.46f), 35f, 290f, false, paint);
            } else if (type == ICON_SETTINGS) {
                canvas.drawCircle(cx, cy, w * 0.16f, paint);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    canvas.drawLine(cx + (float) Math.cos(a) * w * 0.27f, cy + (float) Math.sin(a) * w * 0.27f,
                            cx + (float) Math.cos(a) * w * 0.39f, cy + (float) Math.sin(a) * w * 0.39f, paint);
                }
            } else if (type == ICON_PLAY) {
                paint.setStyle(Paint.Style.FILL);
                path.reset();
                path.moveTo(w * 0.30f, h * 0.20f); path.lineTo(w * 0.82f, h * 0.50f); path.lineTo(w * 0.30f, h * 0.80f);
                path.close();
                canvas.drawPath(path, paint);
            } else if (type == ICON_DOWNLOAD) {
                path.reset();
                path.moveTo(cx, h * 0.16f); path.lineTo(cx, h * 0.62f);
                path.moveTo(w * 0.34f, h * 0.44f); path.lineTo(cx, h * 0.64f); path.lineTo(w * 0.66f, h * 0.44f);
                path.moveTo(w * 0.18f, h * 0.68f); path.lineTo(w * 0.18f, h * 0.84f); path.lineTo(w * 0.82f, h * 0.84f); path.lineTo(w * 0.82f, h * 0.68f);
                canvas.drawPath(path, paint);
            } else if (type == ICON_TRASH) {
                path.reset();
                path.moveTo(w * 0.18f, h * 0.28f); path.lineTo(w * 0.82f, h * 0.28f);
                path.moveTo(w * 0.38f, h * 0.28f); path.lineTo(w * 0.38f, h * 0.16f); path.lineTo(w * 0.62f, h * 0.16f); path.lineTo(w * 0.62f, h * 0.28f);
                path.moveTo(w * 0.26f, h * 0.28f); path.lineTo(w * 0.30f, h * 0.86f); path.lineTo(w * 0.70f, h * 0.86f); path.lineTo(w * 0.74f, h * 0.28f);
                canvas.drawPath(path, paint);
            } else if (type == ICON_PLUS) {
                canvas.drawLine(cx, h * 0.20f, cx, h * 0.80f, paint);
                canvas.drawLine(w * 0.20f, cy, w * 0.80f, cy, paint);
            } else if (type == ICON_CHECK) {
                path.reset();
                path.moveTo(w * 0.18f, h * 0.54f); path.lineTo(w * 0.42f, h * 0.78f); path.lineTo(w * 0.84f, h * 0.24f);
                canvas.drawPath(path, paint);
            } else if (type == ICON_CUBE) {
                path.reset();
                path.moveTo(cx, h * 0.12f); path.lineTo(w * 0.82f, h * 0.30f); path.lineTo(cx, h * 0.48f); path.lineTo(w * 0.18f, h * 0.30f); path.close();
                path.moveTo(cx, h * 0.48f); path.lineTo(cx, h * 0.86f);
                path.moveTo(w * 0.18f, h * 0.30f); path.lineTo(w * 0.18f, h * 0.66f); path.lineTo(cx, h * 0.86f);
                path.moveTo(w * 0.82f, h * 0.30f); path.lineTo(w * 0.82f, h * 0.66f); path.lineTo(cx, h * 0.86f);
                canvas.drawPath(path, paint);
            } else if (type == ICON_FOLDER_PLUS) {
                path.reset();
                path.moveTo(w * 0.14f, h * 0.28f); path.lineTo(w * 0.42f, h * 0.28f); path.lineTo(w * 0.50f, h * 0.38f);
                path.lineTo(w * 0.86f, h * 0.38f); path.lineTo(w * 0.86f, h * 0.82f); path.lineTo(w * 0.14f, h * 0.82f); path.close();
                path.moveTo(cx, h * 0.50f); path.lineTo(cx, h * 0.72f);
                path.moveTo(w * 0.38f, h * 0.61f); path.lineTo(w * 0.62f, h * 0.61f);
                canvas.drawPath(path, paint);
            } else if (type == ICON_BOLT) {
                paint.setStyle(Paint.Style.FILL);
                path.reset();
                path.moveTo(w * 0.58f, h * 0.08f); path.lineTo(w * 0.22f, h * 0.54f); path.lineTo(w * 0.48f, h * 0.54f);
                path.lineTo(w * 0.38f, h * 0.92f); path.lineTo(w * 0.78f, h * 0.42f); path.lineTo(w * 0.52f, h * 0.42f);
                path.close();
                canvas.drawPath(path, paint);
            } else if (type == ICON_CODE) {
                path.reset();
                path.moveTo(w * 0.38f, h * 0.28f); path.lineTo(w * 0.16f, h * 0.50f); path.lineTo(w * 0.38f, h * 0.72f);
                path.moveTo(w * 0.62f, h * 0.28f); path.lineTo(w * 0.84f, h * 0.50f); path.lineTo(w * 0.62f, h * 0.72f);
                path.moveTo(w * 0.56f, h * 0.20f); path.lineTo(w * 0.44f, h * 0.80f);
                canvas.drawPath(path, paint);
            }
        }
        }
        private class ToggleView extends View {
        private boolean checked;
        private OnToggleListener listener;
        private final int accentColor, offColor;
        private final GradientDrawable track = new GradientDrawable(), knob = new GradientDrawable();

        public interface OnToggleListener { void onToggle(boolean checked); }

        public ToggleView(Context context, boolean checked, int accentColor, int offColor, boolean glass) {
            super(context);
            this.checked = checked;
            this.accentColor = accentColor;
            this.offColor = offColor;
            setClickable(true);
            track.setCornerRadius(dp(999));
            knob.setShape(GradientDrawable.OVAL);
            knob.setColor(Color.WHITE);
            setOnClickListener(v -> {
                this.checked = !this.checked;
                invalidate();
                if (listener != null) listener.onToggle(this.checked);
            });
        }

        public void setOnToggleListener(OnToggleListener listener) { this.listener = listener; }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) { setMeasuredDimension(dp(54), dp(30)); }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            track.setBounds(0, 0, (int) w, (int) h);
            if (checked) { track.setColor(accentColor); track.setStroke(0, Color.TRANSPARENT); }
            else { track.setColor(Color.TRANSPARENT); track.setStroke(dp(1.2f), offColor); }
            track.draw(canvas);
            float d = h - dp(8);
            float left = checked ? w - d - dp(4) : dp(4);
            knob.setBounds((int) left, dp(4), (int) (left + d), (int) (dp(4) + d));
            knob.draw(canvas);
        }
    }

    private class RadioView extends View {
        private boolean selected;
        private int selectedColor, unselectedColor;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public RadioView(Context context) { super(context); }
        public void setRadioSelected(boolean value) { selected = value; invalidate(); }
        public void setRadioColors(int s, int u) { selectedColor = s; unselectedColor = u; invalidate(); }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f - dp(1f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.5f));
            paint.setColor(selected ? selectedColor : unselectedColor);
            canvas.drawCircle(cx, cy, r, paint);
            if (selected) {
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx, cy, Math.min(w, h) * 0.22f, paint);
            }
        }
    }

    private class StorageBarView extends View {
        private final float[] parts;
        private final int[] colors;
        private final int bgColor;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public StorageBarView(Context context, float[] parts, int[] colors, int bgColor) {
            super(context);
            this.parts = parts;
            this.colors = colors;
            this.bgColor = bgColor;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            RectF rect = new RectF(0, 0, w, h);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(bgColor);
            canvas.drawRoundRect(rect, h / 2f, h / 2f, paint);
            Path clip = new Path();
            clip.addRoundRect(rect, h / 2f, h / 2f, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            float x = 0, gap = dp(2);
            for (int i = 0; i < parts.length; i++) {
                float sw = Math.max(0, parts[i] * w);
                if (x > w) break;
                float right = Math.min(w, x + sw);
                float drawRight = (i < parts.length - 1) ? Math.max(x, right - gap) : right;
                if (drawRight > x) {
                    paint.setColor(colors[i % colors.length]);
                    canvas.drawRect(x, 0, drawRight, h, paint);
                }
                x += sw;
            }
            canvas.restore();
        }
    }
}
