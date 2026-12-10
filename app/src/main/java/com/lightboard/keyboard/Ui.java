package com.lightboard.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

final class Ui {
    private Ui() { }

    static boolean appBold;

    static float panelR = 18f;

    static final String[] GLOBAL_KEYS = {"swipe", "trail", "autocorrect", "autocaps", "autoperiod", "autospace", "clip", "spacecursor", "langswipe", "langswipedir", "langswipedist", "clearall", "clearhold", "haptic", "sound", "soundvol2",
            "theme", "height", "panelround", "botpad", "font", "bold", "keyPct", "panelPct", "panelHue", "panelInt", "keyHue", "keyInt", "round", "keybg", "padw", "padh", "popup", "digits", "hintnum", "hintsym", "hintdia", "words", "toolsauto", "mic", "menuswap", "langkey", "globe", "commakey", "bottombar", "swapicons", "blur", "blurDp", "logo", "micpos"};

    static final int LOOK_FROM = 16;

    private static final String[] DESIGN_EXTRA = {"g_material", "bg_blur", "onehand", "onehand_w", "split", "floating", "float_s", "menu_order"};

    static void swapDesign(SharedPreferences sp, String from, String to) {
        if (from.equals(to)) return;
        java.util.Map<String, ?> all = sp.getAll();
        SharedPreferences.Editor ed = sp.edit();
        int n = GLOBAL_KEYS.length - LOOK_FROM + DESIGN_EXTRA.length;
        for (int i = 0; i < n; i++) {
            String k = LOOK_FROM + i < GLOBAL_KEYS.length ? GLOBAL_KEYS[LOOK_FROM + i] : DESIGN_EXTRA[LOOK_FROM + i - GLOBAL_KEYS.length];
            Object v = all.get(k);
            String so = "dz:" + from + ":" + k;
            if (v != null) copy(ed, so, v); else ed.remove(so);
            Object nv = all.get("dz:" + to + ":" + k);
            if (nv != null) copy(ed, k, nv); else ed.remove(k);
        }
        ed.putLong("mode_t", System.currentTimeMillis()).apply();
    }

    static int defPanelPct(boolean material) { return material || android.os.Build.VERSION.SDK_INT < 31 ? 100 : 80; }

    static boolean isLookKey(String b) {
        for (int i = LOOK_FROM; i < GLOBAL_KEYS.length; i++) if (GLOBAL_KEYS[i].equals(b)) return true;
        return false;
    }

    static boolean isGlobalKey(String b) {
        for (String g : GLOBAL_KEYS) if (g.equals(b)) return true;
        return false;
    }

    private static void copy(SharedPreferences.Editor ed, String k, Object v) {
        if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
        else if (v instanceof Integer) ed.putInt(k, (Integer) v);
        else if (v instanceof Long) ed.putLong(k, (Long) v);
        else if (v instanceof Float) ed.putFloat(k, (Float) v);
        else if (v instanceof String) ed.putString(k, (String) v);
    }

    static void migrateGlobal(SharedPreferences sp) {
        if (sp.getBoolean("glob2", false)) return;
        java.util.Map<String, ?> all = sp.getAll();
        boolean cup = cupertinoId(sp.getString("design", "material"));
        String pre = cup ? "i_" : "g_", other = cup ? "g_" : "i_";
        SharedPreferences.Editor ed = sp.edit();
        for (String k : GLOBAL_KEYS) {
            Object v = all.get(pre + k);
            if (v == null) v = all.get(other + k);
            if (v != null && !all.containsKey(k)) copy(ed, k, v);
            ed.remove("g_" + k).remove("i_" + k);
        }
        for (String k : all.keySet()) {
            if (!k.startsWith("a:")) continue;
            int i = k.lastIndexOf(':') + 1;
            String n = k.substring(i);
            if (n.length() < 3 || n.charAt(1) != '_' || (n.charAt(0) != 'g' && n.charAt(0) != 'i') || !isGlobalKey(n.substring(2))) continue;
            String nk = k.substring(0, i) + n.substring(2);
            if (n.startsWith(pre) && !all.containsKey(nk)) copy(ed, nk, all.get(k));
            ed.remove(k);
        }
        ed.putBoolean("glob2", true).apply();
    }

    static boolean tablet(Context c) { return c.getResources().getConfiguration().smallestScreenWidthDp >= 600; }

    static boolean cupertinoId(String v) { return v != null && (v.equals("cupertino") || v.length() == 3); }

    static int defRound(Context c, boolean cupertino) { return cupertino && tablet(c) ? 65 : Shape.DEFAULT; }

    static float heightMul(Context c) { return tablet(c) ? 1.3f : 1f; }
    static float textMul(Context c) { return tablet(c) ? 1.25f : 1f; }
}
