package com.stepspro.psychout;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;

public class LauncherTheme {
    public static final int THEME_MATERIAL_YOU = 0;
    public static final int THEME_LIQUID_GLASS = 1;

    public int id;
    public String name;
    public int bgColor;
    public int bgGradEnd;
    public int surfaceColor;
    public int surfaceHighColor;
    public int primaryColor;
    public int onPrimaryColor;
    public int secondaryColor;
    public int textMain;
    public int textSub;
    public int strokeColor;
    public float cardRadiusDp;
    public float btnRadiusDp;
    public int strokeWidthDp;

    public static int getSavedThemeId(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("psychout_launcher", Context.MODE_PRIVATE);
        return prefs.getInt("ui_theme", THEME_MATERIAL_YOU);
    }

    public static void saveThemeId(Context ctx, int id) {
        ctx.getSharedPreferences("psychout_launcher", Context.MODE_PRIVATE)
           .edit().putInt("ui_theme", id).apply();
    }

    public static LauncherTheme of(int id) {
        LauncherTheme t = new LauncherTheme();
        t.id = id;
        if (id == THEME_LIQUID_GLASS) {
            t.name = "Liquid Glass";
            t.bgColor = Color.parseColor("#0B1021");
            t.bgGradEnd = Color.parseColor("#1D143B");
            t.surfaceColor = Color.parseColor("#22FFFFFF");
            t.surfaceHighColor = Color.parseColor("#33FFFFFF");
            t.primaryColor = Color.parseColor("#38BDF8");
            t.onPrimaryColor = Color.parseColor("#041524");
            t.secondaryColor = Color.parseColor("#2B6CB0");
            t.textMain = Color.parseColor("#F8FAFC");
            t.textSub = Color.parseColor("#CBD5E1");
            t.strokeColor = Color.parseColor("#4DFFFFFF");
            t.cardRadiusDp = 22f;
            t.btnRadiusDp = 18f;
            t.strokeWidthDp = 1;
        } else {
            t.name = "Material You";
            t.bgColor = Color.parseColor("#111318");
            t.bgGradEnd = Color.parseColor("#111318");
            t.surfaceColor = Color.parseColor("#1D2026");
            t.surfaceHighColor = Color.parseColor("#282A31");
            t.primaryColor = Color.parseColor("#3A4379");
            t.onPrimaryColor = Color.parseColor("#DCE1FF");
            t.secondaryColor = Color.parseColor("#3E4759");
            t.textMain = Color.parseColor("#E2E2E9");
            t.textSub = Color.parseColor("#C4C6D0");
            t.strokeColor = Color.parseColor("#00000000");
            t.cardRadiusDp = 24f;
            t.btnRadiusDp = 20f;
            t.strokeWidthDp = 0;
        }
        return t;
    }

    public static int dp(Context ctx, float val) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()
        ));
    }

    public void styleRoot(Context ctx, View root) {
        if (bgColor != bgGradEnd) {
            GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{bgColor, bgGradEnd}
            );
            root.setBackground(gd);
        } else {
            root.setBackgroundColor(bgColor);
        }
    }

    public GradientDrawable cardBg(Context ctx, boolean high) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(high ? surfaceHighColor : surfaceColor);
        gd.setCornerRadius(dp(ctx, cardRadiusDp));
        if (strokeWidthDp > 0) {
            gd.setStroke(dp(ctx, strokeWidthDp), strokeColor);
        }
        return gd;
    }

    public GradientDrawable pillBg(Context ctx, int fillColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (id == THEME_LIQUID_GLASS) {
            gd.setStroke(dp(ctx, 1), strokeColor);
        }
        return gd;
    }
}
