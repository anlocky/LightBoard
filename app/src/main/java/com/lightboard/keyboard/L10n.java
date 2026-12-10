package com.lightboard.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

final class L10n {
    private L10n() { }

    static final String[] LANGS = {"ru", "en", "uk", "de", "es", "pt", "fr", "it", "tr", "pl", "id", "vi"};

    static String[][] table() {
        ArrayList<String[]> rows = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(L10n.class.getResourceAsStream("/l10n.tsv"), StandardCharsets.UTF_8))) {
            for (String line = br.readLine(); line != null; line = br.readLine()) rows.add(line.split("\t", -1));
        } catch (IOException | RuntimeException ignored) { }
        return rows.toArray(new String[0][]);
    }

    private static HashMap<String, String> map;

    static void set(String pref) {
        String l = pref;
        if (l == null || l.equals("auto")) l = Locale.getDefault().getLanguage();
        int col = 1;
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(l)) { col = i; break; }
        if (col == 0) { map = null; return; }
        String[][] t = table();
        map = new HashMap<>(t.length * 2);
        for (String[] r : t) map.put(r[0], r[col]);
    }

    static String t(String ru) {
        if (map == null) return ru;
        String v = map.get(ru);
        return v == null ? ru : v;
    }
}
