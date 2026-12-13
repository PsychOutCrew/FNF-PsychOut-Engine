package com.stepspro.psychout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import org.json.JSONObject;

public class LauncherActivity extends Activity {
    private static final int REQ_PICK_ZIP = 1042;
    private static final String ENGINE_VERSION = "1.0.0";
    private static final String GITHUB_REPO = "StepsPro112/FNF-PsychOut-Engine";

    private LauncherTheme theme;
    private SharedPreferences prefs;

    private LinearLayout rootLayout;
    private FrameLayout contentContainer;
    private LinearLayout navBar;
    private TextView snackBarText;

    private int currentTab = 0;
    private boolean autoLaunchEnabled = true;
    private boolean autoLaunchRunning = false;
    private int secondsLeft = 3;
    private Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;

    private Button playBtn;
    private ProgressBar launchProgress;
    private TextView updateStatusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        prefs = getSharedPreferences("psychout_launcher", MODE_PRIVATE);
        theme = LauncherTheme.of(LauncherTheme.getSavedThemeId(this));
        autoLaunchEnabled = prefs.getBoolean("auto_launch", true);
        autoLaunchRunning = autoLaunchEnabled;

        checkStoragePermission();
        buildRootUI();
        renderTab(0);
        startAutoLaunchCountdown();

        if (prefs.getBoolean("auto_check_updates", true)) {
            checkGitHubUpdates(false);
        }
    }

    private void checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception ignored) {}
            }
        }
    }

    private void buildRootUI() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        theme.styleRoot(this, rootLayout);

        contentContainer = new FrameLayout(this);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        );
        rootLayout.addView(contentContainer, contentParams);

        snackBarText = new TextView(this);
        snackBarText.setTextSize(13f);
        snackBarText.setTextColor(theme.onPrimaryColor);
        snackBarText.setBackground(theme.pillBg(this, theme.secondaryColor, 14f));
        int pH = LauncherTheme.dp(this, 14);
        int pV = LauncherTheme.dp(this, 8);
        snackBarText.setPadding(pH, pV, pH, pV);
        snackBarText.setText("Готов к запуску • " + theme.name);

        LinearLayout.LayoutParams snackParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        int m = LauncherTheme.dp(this, 12);
        snackParams.setMargins(m, 0, m, LauncherTheme.dp(this, 6));
        rootLayout.addView(snackBarText, snackParams);

        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setBackgroundColor(theme.surfaceColor);
        navBar.setPadding(m, pV, m, LauncherTheme.dp(this, 10));
        rootLayout.addView(navBar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        rebuildNavBar();
        setContentView(rootLayout);
    }
      private void rebuildNavBar() {
        navBar.removeAllViews();
        String[] labels = {"Главная", "Моды", "Мастерская", "Настройки"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(labels[i]);
            tab.setGravity(Gravity.CENTER);
            tab.setTextSize(13f);
            tab.setTypeface(null, i == currentTab ? Typeface.BOLD : Typeface.NORMAL);
            tab.setTextColor(i == currentTab ? theme.onPrimaryColor : theme.textSub);
            int padV = LauncherTheme.dp(this, 10);
            tab.setPadding(0, padV, 0, padV);
            if (i == currentTab) {
                tab.setBackground(theme.pillBg(this, theme.primaryColor, 20f));
            }
            tab.setOnClickListener(v -> {
                pauseAutoLaunch();
                renderTab(idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(LauncherTheme.dp(this, 4), 0, LauncherTheme.dp(this, 4), 0);
            navBar.addView(tab, lp);
        }
    }

    private void renderTab(int tabIdx) {
        currentTab = tabIdx;
        rebuildNavBar();
        contentContainer.removeAllViews();

        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = LauncherTheme.dp(this, 16);
        box.setPadding(pad, pad, pad, pad);
        scroll.addView(box);
        contentContainer.addView(scroll);

        if (tabIdx == 0) buildHomeTab(box);
        else if (tabIdx == 1) buildModsTab(box);
        else if (tabIdx == 2) buildWorkshopTab(box);
        else buildSettingsTab(box);
    }

    private void setStatus(String msg) {
        if (snackBarText != null) snackBarText.setText(msg);
    }

    private void buildHomeTab(LinearLayout box) {
        List<LauncherStorage.ModEntry> mods = LauncherStorage.loadMods();
        int enabledCount = 0;
        for (LauncherStorage.ModEntry m : mods) if (m.enabled) enabledCount++;

        LinearLayout hero = makeCard(box, false);
        TextView title = makeTitle("PsychOut Engine  v" + ENGINE_VERSION, 22f);
        TextView sub = makeSub("/sdcard/.PsychOutEngine  •  " + LauncherStorage.getFreeSpaceText());
        TextView modStat = makeSub("Активно модов: " + enabledCount + " из " + mods.size());
        modStat.setTextColor(theme.primaryColor == Color.parseColor("#3A4379") ? theme.onPrimaryColor : theme.primaryColor);
        hero.addView(title);
        hero.addView(sub);
        hero.addView(modStat);

        LinearLayout launchCard = makeCard(box, true);
        playBtn = new Button(this);
        playBtn.setText(autoLaunchRunning ? "ЗАПУСТИТЬ ИГРУ (3с)" : "ЗАПУСТИТЬ ИГРУ");
        playBtn.setTextColor(theme.onPrimaryColor);
        playBtn.setTextSize(16f);
        playBtn.setTypeface(null, Typeface.BOLD);
        playBtn.setBackground(theme.pillBg(this, theme.primaryColor, theme.btnRadiusDp));
        playBtn.setOnClickListener(v -> launchEngine());
        launchCard.addView(playBtn);

        launchProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        launchProgress.setMax(30);
        launchProgress.setProgress(30);
        launchProgress.setVisibility(autoLaunchRunning ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams progLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, LauncherTheme.dp(this, 6)
        );
        progLp.topMargin = LauncherTheme.dp(this, 8);
        launchCard.addView(launchProgress, progLp);

                Switch autoSw = makeSwitch("Автозапуск при старте (3 сек)", autoLaunchEnabled, (btn, checked) -> {
            autoLaunchEnabled = checked;
            prefs.edit().putBoolean("auto_launch", checked).apply();
            if (checked) {
                secondsLeft = 3;
                autoLaunchRunning = true;
                launchProgress.setVisibility(View.VISIBLE);
                startAutoLaunchCountdown();
                setStatus("Автозапуск включён");
            } else {
                pauseAutoLaunch();
                setStatus("Автозапуск выключен");
            }
        });
        launchCard.addView(autoSw);
              LinearLayout updCard = makeCard(box, false);
        updCard.addView(makeTitle("Обновления GitHub", 17f));
        updateStatusText = makeSub("Репозиторий: " + GITHUB_REPO);
        updCard.addView(updateStatusText);

        Button checkBtn = makeActionBtn("Проверить релизы");
        checkBtn.setOnClickListener(v -> {
            pauseAutoLaunch();
            checkGitHubUpdates(true);
        });
        updCard.addView(checkBtn);

        LinearLayout linksRow = new LinearLayout(this);
        linksRow.setOrientation(LinearLayout.HORIZONTAL);
        Button ghBtn = makeActionBtn("GitHub");
        ghBtn.setOnClickListener(v -> openUrl("https://github.com" + GITHUB_REPO));
        Button gbBtn = makeActionBtn("GameBanana");
        gbBtn.setOnClickListener(v -> openUrl("https://gamebanana.com"));

        LinearLayout.LayoutParams halfLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        halfLp.setMargins(LauncherTheme.dp(this, 4), 0, LauncherTheme.dp(this, 4), 0);
        linksRow.addView(ghBtn, halfLp);
        linksRow.addView(gbBtn, halfLp);
        box.addView(linksRow);
    }

    private void buildModsTab(LinearLayout box) {
        LinearLayout topCard = makeCard(box, true);
        Button installBtn = new Button(this);
        installBtn.setText("+ Установить мод (.zip)");
        installBtn.setTextColor(theme.onPrimaryColor);
        installBtn.setTypeface(null, Typeface.BOLD);
        installBtn.setBackground(theme.pillBg(this, theme.primaryColor, theme.btnRadiusDp));
        installBtn.setOnClickListener(v -> pickZipFile());
        topCard.addView(installBtn);

        List<LauncherStorage.ModEntry> mods = LauncherStorage.loadMods();
        if (mods.isEmpty()) {
            LinearLayout empty = makeCard(box, false);
            empty.addView(makeSub("Моды не найдены. Нажми кнопку выше, чтобы установить .zip архив в .PsychOutEngine/mods/"));
            return;
        }

        for (LauncherStorage.ModEntry m : mods) {
            LinearLayout item = makeCard(box, false);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            ImageView iconView = new ImageView(this);
            int iconSz = LauncherTheme.dp(this, 48);
            if (m.icon != null) {
                iconView.setImageBitmap(m.icon);
            } else {
                iconView.setBackground(theme.pillBg(this, theme.primaryColor, 12f));
            }
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSz, iconSz);
            iconLp.rightMargin = LauncherTheme.dp(this, 12);
            row.addView(iconView, iconLp);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.addView(makeTitle(m.title, 16f));
            info.addView(makeSub(m.description));
            row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Switch sw = new Switch(this);
            sw.setChecked(m.enabled);
            sw.setOnCheckedChangeListener((b, isChecked) -> {
                m.enabled = isChecked;
                LauncherStorage.saveModsList(mods);
                setStatus(m.title + (isChecked ? " включён" : " выключен"));
            });
            row.addView(sw);

            Button delBtn = new Button(this);
            delBtn.setText("✕");
            delBtn.setTextColor(Color.parseColor("#FF8A80"));
            delBtn.setBackgroundColor(Color.TRANSPARENT);
            delBtn.setOnClickListener(v -> confirmDeleteMod(m));
            row.addView(delBtn, new LinearLayout.LayoutParams(LauncherTheme.dp(this, 42), LauncherTheme.dp(this, 42)));

            item.addView(row);
        }
    }

    private void buildWorkshopTab(LinearLayout box) {
        LinearLayout valCard = makeCard(box, false);
        valCard.addView(makeTitle("Экспресс-проверка модов", 17f));
        valCard.addView(makeSub("Проверка pack.json, валидности чартов и аудио Inst.ogg"));
        Button valBtn = makeActionBtn("Запустить проверку");
        valBtn.setOnClickListener(v -> showResultDialog("Результат проверки", LauncherStorage.validateActiveMods()));
        valCard.addView(valBtn);

        LinearLayout crashCard = makeCard(box, false);
        crashCard.addView(makeTitle("Просмотрщик краш-логов", 17f));
        crashCard.addView(makeSub("Чтение последнего лога из .PsychOutEngine/crash/"));
        Button crashBtn = makeActionBtn("Открыть последний краш-лог");
        crashBtn.setOnClickListener(v -> {
            String log = LauncherStorage.getLatestCrashLog();
            new AlertDialog.Builder(this)
                .setTitle("Краш-лог движка")
                .setMessage(log)
                .setPositiveButton("Скопировать", (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("CrashLog", log));
                    setStatus("Лог скопирован в буфер обмена");
                })
                .setNegativeButton("Закрыть", null)
                .show();
        });
        crashCard.addView(crashBtn);

        LinearLayout expCard = makeCard(box, false);
        expCard.addView(makeTitle("Упаковать мод в .zip", 17f));
        expCard.addView(makeSub("Собрать папку мода в архив"));
        Button expBtn = makeActionBtn("Выбрать мод для экспорта");
        expBtn.setOnClickListener(v -> showExportModPicker());
        expCard.addView(expBtn);

        LinearLayout optCard = makeCard(box, false);
        optCard.addView(makeTitle("Mobile Optimizer", 17f));
        optCard.addView(makeSub("Отключить тяжёлые шейдеры в скриптах модов (с бэкапом .bak)"));
        Button optBtn = makeActionBtn("Оптимизировать моды под телефон");
        optBtn.setOnClickListener(v -> showResultDialog("Mobile Optimizer", LauncherStorage.optimizeModsForMobile()));
        optCard.addView(optBtn);
    }
      private void buildSettingsTab(LinearLayout box) {
        LinearLayout themeCard = makeCard(box, false);
        themeCard.addView(makeTitle("Стиль интерфейса", 17f));
        themeCard.addView(makeSub("Мгновенное переключение дизайн-системы лаунчера"));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button m3Btn = makeActionBtn("Material You");
        Button lgBtn = makeActionBtn("Liquid Glass");
        if (theme.id == LauncherTheme.THEME_MATERIAL_YOU) m3Btn.setBackground(theme.pillBg(this, theme.primaryColor, theme.btnRadiusDp));
        else lgBtn.setBackground(theme.pillBg(this, theme.primaryColor, theme.btnRadiusDp));

        m3Btn.setOnClickListener(v -> switchTheme(LauncherTheme.THEME_MATERIAL_YOU));
        lgBtn.setOnClickListener(v -> switchTheme(LauncherTheme.THEME_LIQUID_GLASS));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(LauncherTheme.dp(this, 4), LauncherTheme.dp(this, 8), LauncherTheme.dp(this, 4), 0);
        row.addView(m3Btn, lp);
        row.addView(lgBtn, lp);
        themeCard.addView(row);

        LinearLayout behaviorCard = makeCard(box, false);
        behaviorCard.addView(makeTitle("Поведение лаунчера", 17f));
                behaviorCard.addView(makeSwitch("Автозапуск через 3 секунды", autoLaunchEnabled, (btn, c) -> {
            autoLaunchEnabled = c;
            prefs.edit().putBoolean("auto_launch", c).apply();
            setStatus("Настройка автозапуска сохранена");
        }));
                behaviorCard.addView(makeSwitch("Проверять обновления при входе", prefs.getBoolean("auto_check_updates", true), (btn, c) -> {
            prefs.edit().putBoolean("auto_check_updates", c).apply();
            setStatus("Автопроверка обновлений обновлена");
        }));
    }

    private void switchTheme(int newThemeId) {
        LauncherTheme.saveThemeId(this, newThemeId);
        theme = LauncherTheme.of(newThemeId);
        buildRootUI();
        renderTab(3);
        setStatus("Применён стиль: " + theme.name);
    }

    private void startAutoLaunchCountdown() {
        if (timerRunnable != null) timerHandler.removeCallbacks(timerRunnable);
        if (!autoLaunchRunning) return;
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                if (!autoLaunchRunning) return;
                if (secondsLeft <= 0) {
                    launchEngine();
                    return;
                }
                if (playBtn != null) playBtn.setText("ЗАПУСТИТЬ ИГРУ (" + secondsLeft + "с)");
                if (launchProgress != null) launchProgress.setProgress(secondsLeft * 10);
                secondsLeft--;
                timerHandler.postDelayed(this, 1000);
            }
        };
        timerHandler.post(timerRunnable);
    }

    private void pauseAutoLaunch() {
        if (!autoLaunchRunning) return;
        autoLaunchRunning = false;
        if (timerRunnable != null) timerHandler.removeCallbacks(timerRunnable);
        if (playBtn != null) playBtn.setText("ЗАПУСТИТЬ ИГРУ");
        if (launchProgress != null) launchProgress.setVisibility(View.GONE);
    }

    private void launchEngine() {
        pauseAutoLaunch();
        try {
            Intent intent = new Intent(this, Class.forName("com.stepspro.psychout.MainActivity"));
            startActivity(intent);
            finish();
        } catch (Exception e) {
            showResultDialog("Ошибка запуска", "Не удалось запустить MainActivity: " + e.getMessage());
        }
    }

    private void pickZipFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        startActivityForResult(intent, REQ_PICK_ZIP);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_ZIP && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String name = getFileName(uri);
            setStatus("Распаковка " + name + "...");
            new Thread(() -> {
                try {
                    String installed = LauncherStorage.installModFromUri(this, uri, name);
                    runOnUiThread(() -> {
                        setStatus("Установлен мод: " + installed);
                        renderTab(1);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> showResultDialog("Ошибка распаковки", e.getMessage()));
                }
            }).start();
        }
    }

    private String getFileName(Uri uri) {
        String res = "mod.zip";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) res = c.getString(idx);
            }
        } catch (Exception ignored) {}
        return res;
    }

    private void confirmDeleteMod(LauncherStorage.ModEntry mod) {
        new AlertDialog.Builder(this)
            .setTitle("Удалить мод?")
            .setMessage("Папка " + mod.folderName + " будет удалена безвозвратно.")
            .setPositiveButton("Удалить", (d, w) -> {
                LauncherStorage.deleteRecursive(mod.folder);
                renderTab(1);
                setStatus("Мод удалён: " + mod.title);
            })
            .setNegativeButton("Отмена", null)
            .show();
    }

    private void showExportModPicker() {
        List<LauncherStorage.ModEntry> mods = LauncherStorage.loadMods();
        if (mods.isEmpty()) {
            setStatus("Нет модов для экспорта");
            return;
        }
        String[] names = new String[mods.size()];
        for (int i = 0; i < mods.size(); i++) names[i] = mods.get(i).title;

        new AlertDialog.Builder(this)
            .setTitle("Выбери мод для упаковки в .zip")
            .setItems(names, (d, which) -> {
                LauncherStorage.ModEntry chosen = mods.get(which);
                setStatus("Архивация " + chosen.folderName + "...");
                new Thread(() -> {
                    try {
                        File zip = LauncherStorage.exportModToZip(this, chosen);
                        runOnUiThread(() -> {
                            setStatus("Архив готов: " + zip.getAbsolutePath());
                            showResultDialog("Мод упакован!", "Архив сохранён в кэш:\n" + zip.getAbsolutePath());
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> showResultDialog("Ошибка упаковки", e.getMessage()));
                    }
                }).start();
            })
            .show();
    }

    private void checkGitHubUpdates(boolean showAlerts) {
        new Thread(() -> {
            try {
                URL url = new URL("https://github.com" + GITHUB_REPO + "/releases/latest");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("User-Agent", "PsychOutLauncher");
                conn.setConnectTimeout(5000);
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                JSONObject json = new JSONObject(sb.toString());
                String tag = json.optString("tag_name", "");
                runOnUiThread(() -> {
                    if (updateStatusText != null) updateStatusText.setText("Последний релиз: " + tag);
                    if (showAlerts) setStatus("Последний релиз на GitHub: " + tag);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (showAlerts) setStatus("Не удалось проверить обновления");
                });
            }
        }).start();
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ignored) {}
    }

    private void showResultDialog(String title, String msg) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("ОК", null).show();
    }

    private LinearLayout makeCard(LinearLayout parent, boolean high) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardBg(this, high));
        int p = LauncherTheme.dp(this, 16);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = LauncherTheme.dp(this, 12);
        parent.addView(card, lp);
        return card;
    }

    private TextView makeTitle(String text, float size) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(size);
        tv.setTextColor(theme.textMain);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private TextView makeSub(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTextColor(theme.textSub);
        tv.setPadding(0, LauncherTheme.dp(this, 4), 0, 0);
        return tv;
    }

    private Button makeActionBtn(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(13f);
        b.setTextColor(theme.textMain);
              b.setBackground(theme.pillBg(this, theme.surfaceHighColor, theme.btnRadiusDp));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = LauncherTheme.dp(this, 10);
        b.setLayoutParams(lp);
        return b;
    }

    private Switch makeSwitch(String label, boolean initial, CompoundButton.OnCheckedChangeListener listener) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setTextColor(theme.textMain);
        sw.setTextSize(14f);
        sw.setChecked(initial);
        sw.setPadding(0, LauncherTheme.dp(this, 10), 0, 0);
        sw.setOnCheckedChangeListener(listener);
        return sw;
    }
}
