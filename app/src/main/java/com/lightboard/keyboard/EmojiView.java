package com.lightboard.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Locale;

final class EmojiView extends View {

    interface Listener {
        void onEmoji(String e);
        void onBack();
        void onAbc();
        void onSearch(boolean on);
        void onRemove(String e);
    }

    private static final float TITLE_H = 34, BAR_H = 52, SIDE = 4;

    private final Theme th;
    private final int fixedH;
    private final float den;
    private Listener lis;
    private final Handler h = new Handler(Looper.getMainLooper());

    private String[] names = new String[0], icons = new String[0], titles = new String[0];
    private String[][] cells = new String[0][];
    private int[] startCol = new int[0];
    private int totalCols, rows = 5;
    private boolean loaded;
    private String recent = "";
    private boolean searchOn, sDrag, srDown;
    private long resT0;
    private final StringBuilder query = new StringBuilder();
    private String[] keyTok, keyLines;
    private String[] results = new String[0];
    private float sScroll, sCell, sDownX, sLastX, sMax;

    private int W, H;
    private float cell, gridTop, barTop, scrollX, maxScroll, hlX = -1f;
    private float vel, target = -1f;
    private long lastFrame, tapT;
    private int tapCol = -1, tapRow = -1;

    private float downX, downY, lastX;
    private boolean dragging, barDown;
    private int barItem = -2;
    private VelocityTracker vt;
    private final int slop;
    private boolean backHeld;
    private final Runnable rep = new Runnable() {
        @Override public void run() {
            if (!backHeld) return;
            if (lis == null) return;
            lis.onBack(); h.postDelayed(this, 45);
        }
    };

    private final Paint pEmoji = new Paint(Paint.ANTI_ALIAS_FLAG), pSmall = new Paint(Paint.ANTI_ALIAS_FLAG),
            pTitle = new Paint(Paint.ANTI_ALIAS_FLAG), pFill = new Paint(Paint.ANTI_ALIAS_FLAG),
            pStroke = new Paint(Paint.ANTI_ALIAS_FLAG), pPanel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float offEmoji, offSmall;

    EmojiView(Context c, Theme theme, int heightPx) {
        super(c);
        th = theme; fixedH = heightPx;
        den = c.getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        pEmoji.setTextAlign(Paint.Align.CENTER);
        pSmall.setTextAlign(Paint.Align.CENTER);
        pSmall.setTextSize(20 * den);
        pTitle.setTextSize(12 * den); pTitle.setTypeface(Typeface.DEFAULT_BOLD); pTitle.setLetterSpacing(0.04f);
        pStroke.setStyle(Paint.Style.STROKE); pStroke.setStrokeWidth(1.6f * den);
        pStroke.setStrokeCap(Paint.Cap.ROUND); pStroke.setStrokeJoin(Paint.Join.ROUND);
        Paint.FontMetrics f = pSmall.getFontMetrics(); offSmall = -(f.ascent + f.descent) / 2f;
    }

    void setListener(Listener l) { lis = l; }
    private float bd = 1f;

    void setBackdrop(boolean on) { float v = on ? Board.BACKDROP : 1f; if (bd != v) { bd = v; makeShader(); invalidate(); } }

    void themeChanged() { makeShader(); invalidate(); }

    private void makeShader() {
        if (H == 0) return;
        pPanel.setShader(new android.graphics.LinearGradient(0, 0, 0, H, Theme.fade(th.panelTop, bd), Theme.fade(th.panelBot, bd), android.graphics.Shader.TileMode.CLAMP));
    }

    void open(String recentList) {
        recent = recentList == null ? "" : recentList.trim();
        if (!loaded) load(); else rebuildRecent();
        setSearch(false);
        layout();
        scrollX = 0; vel = 0; target = -1f; hlX = -1f;
        invalidate();
    }

    private final ArrayList<String> bName = new ArrayList<>(), bIcon = new ArrayList<>();
    private final ArrayList<String[]> bCells = new ArrayList<>();

    private void load() {
        loaded = true;
        bName.clear(); bIcon.clear(); bCells.clear();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(getContext().getAssets().open("emoji.txt"), "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split("\\|", 3);
                if (p.length < 3) continue;
                String[] toks = p[2].trim().split("\\s+");
                ArrayList<String> keep = new ArrayList<>(toks.length);
                for (String t : toks) {
                    String x = t.length() == 1 ? t + "\uFE0F" : flag(t);
                    if (pEmoji.hasGlyph(x)) keep.add(x);
                }
                bName.add(p[0]); bIcon.add(fix(p[1])); bCells.add(keep.toArray(new String[0]));
            }
        } catch (IOException ignored) { }
        rebuildRecent();
    }

    private static String flag(String t) {
        if (t.length() != 2 || t.charAt(0) > 'Z' || t.charAt(0) < 'A') return t;
        return new String(Character.toChars(0x1F1E6 + t.charAt(0) - 'A')) + new String(Character.toChars(0x1F1E6 + t.charAt(1) - 'A'));
    }

    private static String fix(String s) { return s.length() == 1 ? s + "\uFE0F" : s; }

    private void rebuildRecent() {
        int n = bName.size();
        ArrayList<String> nm = new ArrayList<>(n + 1), ic = new ArrayList<>(n + 1);
        ArrayList<String[]> cl = new ArrayList<>(n + 1);
        int off = 0;
        if (!recent.isEmpty()) {
            if (n > 0 && bName.get(0).equals("Недавние")) off = 1;
            nm.add("Недавние"); ic.add("\uD83D\uDD52"); cl.add(recent.split("\\s+"));
        } else if (n > 0 && bName.get(0).equals("Недавние")) off = 1;
        for (int i = off; i < n; i++) { nm.add(bName.get(i)); ic.add(bIcon.get(i)); cl.add(bCells.get(i)); }
        bName.clear(); bName.addAll(nm); bIcon.clear(); bIcon.addAll(ic); bCells.clear(); bCells.addAll(cl);
        names = nm.toArray(new String[0]); icons = ic.toArray(new String[0]); cells = cl.toArray(new String[0][]);
        titles = new String[names.length];
        for (int i = 0; i < names.length; i++) titles[i] = KbText.t(names[i]).toUpperCase(Locale.getDefault());
    }

    private void layout() {
        if (W == 0) return;
        if (searchOn) { fixMax(); return; }
        rows = H < 260 * den ? 4 : 5;
        gridTop = TITLE_H * den; barTop = H - BAR_H * den;
        cell = (barTop - gridTop) / rows;
        pEmoji.setTextSize(cell * 0.62f);
        Paint.FontMetrics f = pEmoji.getFontMetrics(); offEmoji = -(f.ascent + f.descent) / 2f;
        startCol = new int[cells.length];
        int c = 0;
        for (int i = 0; i < cells.length; i++) { startCol[i] = c; c += (cells[i].length + rows - 1) / rows; }
        totalCols = c;
        maxScroll = Math.max(0f, totalCols * cell + 2 * SIDE * den - W);
    }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws);
        if (w == 0) w = getResources().getDisplayMetrics().widthPixels;
        setMeasuredDimension(w, searchOn ? MeasureSpec.getSize(hs) : fixedH);
    }

    @Override protected void onSizeChanged(int w, int hh, int ow, int oh) {
        W = w; H = hh;
        makeShader();
        layout();
    }

    private int sectionAt(float sx) {
        int col = (int) ((sx + W * 0.2f) / cell);
        int s = 0;
        for (int i = 0; i < startCol.length; i++) if (col >= startCol[i]) s = i;
        return s;
    }

    private boolean tick(long now) {
        float dt = lastFrame == 0 ? 0f : Math.min(48f, now - lastFrame);
        boolean a = false;
        if (target >= 0f) {
            float diff = target - scrollX;
            if (Math.abs(diff) < 0.6f) { scrollX = target; target = -1f; }
            else { scrollX += diff * (1f - (float) Math.exp(-dt / 85f)); a = true; }
        } else if (Math.abs(vel) > 0.02f && !dragging) {
            scrollX -= vel * dt;
            vel *= (float) Math.exp(-dt / 320f);
            a = true;
        }
        if (scrollX < 0f) { scrollX = 0f; vel = 0f; }
        if (scrollX > maxScroll) { scrollX = maxScroll; vel = 0f; }
        if (tapT != 0) { if (now - tapT < 260) a = true; else { tapT = 0; tapCol = -1; } }
        if (names.length > 0) {
            float tx = iconX(sectionAt(scrollX));
            if (hlX < 0f) hlX = tx;
            else if (Math.abs(tx - hlX) > 0.5f) { hlX += (tx - hlX) * (1f - (float) Math.exp(-dt / 70f)); a = true; }
        }
        lastFrame = a ? now : 0;
        return a;
    }

    private float iconX(int i) {
        float l = 66 * den, r = W - 66 * den, n = Math.max(1, names.length);
        return l + (r - l) * (i + 0.5f) / n;
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        boolean anim = tick(now);
        float rad = Ui.panelR * den;
        if (searchOn) {
            if (drawSearch(c, now) || anim) postInvalidateOnAnimation();
            return;
        }
        c.drawRoundRect(0, 0, W, H + rad, rad, rad, pPanel);
        if (names.length == 0) return;

        int sec = sectionAt(scrollX);
        pTitle.setColor(th.muted);
        c.drawText(titles[sec], 16 * den, 22 * den, pTitle);
        searchBtn(c, W - 30 * den, TITLE_H * den / 2f, 44 * den, TITLE_H * den - 10 * den, srDown);

        int first = Math.max(0, (int) ((scrollX - SIDE * den) / cell)), last = (int) ((scrollX + W) / cell) + 1;
        int si = 0;
        for (int i = 0; i < startCol.length; i++) if (startCol[i] <= first) si = i;
        for (int col = first; col <= last && col < totalCols; col++) {
            while (si + 1 < startCol.length && col >= startCol[si + 1]) si++;
            String[] cl = cells[si];
            float cx = SIDE * den + col * cell + cell / 2f - scrollX;
            for (int r = 0; r < rows; r++) {
                int idx = (col - startCol[si]) * rows + r;
                if (idx >= cl.length) break;
                float cy = gridTop + r * cell + cell / 2f;
                float sc = 1f;
                if (tapT != 0 && col == tapCol && r == tapRow) {
                    float p = Math.min(1f, (now - tapT) / 260f);
                    sc = 1f + 0.4f * (float) Math.sin(Math.PI * p);
                    pFill.setColor(Theme.fade(th.text, 0.10f * (1f - p)));
                    c.drawCircle(cx, cy, cell * 0.5f, pFill);
                }
                if (sc != 1f) { c.save(); c.scale(sc, sc, cx, cy); }
                c.drawText(cl[idx], cx, cy + offEmoji, pEmoji);
                if (sc != 1f) c.restore();
            }
        }

        float by = barTop + (H - barTop) * 0.46f;
        float w = 50 * den, hh = 34 * den;
        pFill.setColor(barItem == -1 && barDown ? th.specDown : th.spec);
        c.drawRoundRect(8 * den, by - hh / 2f, 8 * den + w, by + hh / 2f, 7 * den, 7 * den, pFill);
        pSmall.setColor(th.keyText); pSmall.setTextSize(15 * den);
        float o15 = offSmall * 15f / 20f;
        c.drawText("ABC", 8 * den + w / 2f, by + o15, pSmall);
        pSmall.setTextSize(20 * den);

        float rx = W - 8 * den - w;
        pFill.setColor(barItem == 1000 && barDown ? th.specDown : th.spec);
        c.drawRoundRect(rx, by - hh / 2f, rx + w, by + hh / 2f, 7 * den, 7 * den, pFill);
        Icons.back(c, path, pStroke, rx + w / 2f, by, den, th.keyText);

        if (hlX >= 0f) {
            float pw = names.length > 1 ? Math.min(16 * den, (iconX(1) - iconX(0)) / 2f - 0.5f * den) : 16 * den;
            pFill.setColor(Theme.fade(th.text, 0.22f));
            c.drawRoundRect(hlX - pw, by - 15 * den, hlX + pw, by + 15 * den, 15 * den, 15 * den, pFill);
        }
        for (int i = 0; i < icons.length; i++) {
            pSmall.setAlpha(i == sec ? 255 : 150);
            pSmall.setTextSize(i == sec ? 19 * den : 15 * den);
            c.drawText(icons[i], iconX(i), by + offSmall, pSmall);
        }
        pSmall.setAlpha(255); pSmall.setTextSize(20 * den);
        if (anim) postInvalidateOnAnimation();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (searchOn) return searchTouch(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                downX = lastX = e.getX(); downY = e.getY(); dragging = false; vel = 0f; target = -1f;
                if (vt != null) vt.recycle();
                vt = VelocityTracker.obtain(); vt.addMovement(e);
                barDown = false; barItem = -2;
                srDown = downY < gridTop && downX > W - 56 * den;
                if (downY >= barTop) {
                    barDown = true; barItem = barHit(downX);
                    if (barItem == 1000 && lis != null) { lis.onBack(); backHeld = true; h.postDelayed(rep, 400); }
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (vt != null) vt.addMovement(e);
                if (barDown || srDown) return true;
                float x = e.getX();
                if (!dragging && Math.abs(x - downX) > slop) dragging = true;
                if (dragging) {
                    scrollX -= x - lastX;
                    if (scrollX < 0f) scrollX = 0f; else if (scrollX > maxScroll) scrollX = maxScroll;
                    lastX = x; invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                backHeld = false; h.removeCallbacks(rep);
                boolean up = e.getActionMasked() == MotionEvent.ACTION_UP;
                if (srDown) {
                    srDown = false;
                    if (up && e.getY() < gridTop && e.getX() > W - 56 * den && lis != null) lis.onSearch(true);
                } else if (barDown) {
                    if (up && barItem != -2 && barItem == barHit(e.getX())) {
                        if (barItem == -1 && lis != null) lis.onAbc();
                        else if (barItem >= 0 && barItem < 1000 && barItem < startCol.length) {
                            target = Math.min(maxScroll, startCol[barItem] * cell);
                        }
                    }
                    barDown = false; barItem = -2;
                } else if (dragging) {
                    if (vt != null) { vt.addMovement(e); vt.computeCurrentVelocity(1); vel = vt.getXVelocity(); }
                } else if (up) {
                    tapAt(e.getX(), e.getY());
                }
                if (vt != null) { vt.recycle(); vt = null; }
                dragging = false;
                invalidate();
                return true;
            }
        }
        return true;
    }

    private void searchBtn(Canvas c, float cx, float cy, float w, float h, boolean bg) {
        if (bg) {
            pFill.setColor(th.specDown);
            c.drawRoundRect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f, 7 * den, 7 * den, pFill);
        }
        magnifier(c, cx, cy, bg ? th.keyText : th.muted);
    }

    private void magnifier(Canvas c, float cx, float cy, int color) {
        pStroke.setColor(color);
        c.drawCircle(cx - 2 * den, cy - 2 * den, 6 * den, pStroke);
        c.drawLine(cx + 2.4f * den, cy + 2.4f * den, cx + 8 * den, cy + 8 * den, pStroke);
    }

    void setSearch(boolean on) {
        if (searchOn == on && !on) return;
        searchOn = on; query.setLength(0); keyTok = keyLines = null; sDrag = false;
        sCell = cell > 0f ? cell : 38 * den;
        if (on) runSearch();
        requestLayout(); invalidate();
    }

    void searchChar(String t) {
        if (!searchOn) return;
        for (int i = 0; i < t.length() && query.length() < 24; i++) query.append(t.charAt(i));
        runSearch(); invalidate();
    }

    void searchBack() {
        if (query.length() > 0) { query.setLength(query.length() - 1); runSearch(); invalidate(); }
    }

    private void ensureKeys() {
        if (keyLines != null) return;
        ArrayList<String> all = new ArrayList<>();
        for (String[] cl : bCells) for (String x : cl) all.add(x);
        keyTok = all.toArray(new String[0]);
        keyLines = new String[keyTok.length];
        Locale ui = Locale.getDefault();
        for (int i = 0; i < keyLines.length; i++) {
            String t = keyTok[i];
            StringBuilder sb = new StringBuilder(" ");
            int c0 = t.codePointAt(0);
            if (c0 >= 0x1F1E6 && c0 <= 0x1F1FF && t.length() == 4) {
                String cc = "" + (char) (t.codePointAt(0) - 0x1F1E6 + 'A') + (char) (t.codePointAt(2) - 0x1F1E6 + 'A');
                Locale l = new Locale("", cc);
                sb.append("flag ").append(cc.toLowerCase(Locale.ROOT)).append(' ').append(l.getDisplayCountry(ui)).append(' ').append(l.getDisplayCountry(Locale.ENGLISH));
            } else {
                for (int k = 0; k < t.length(); k += Character.charCount(t.codePointAt(k))) {
                    int cp = t.codePointAt(k);
                    if (cp == 0xFE0F || cp == 0x200D) continue;
                    String n = Character.getName(cp);
                    if (n != null) sb.append(n).append(' ');
                }
            }
            keyLines[i] = sb.append(' ').toString().toLowerCase(Locale.ROOT);
        }
    }

    private static final String SYN = "lov,люб,сердц,heart,обож,романт,corazon,corazón,amor,herz,liebe,coeur,amour,cuore,coração,coracao,serce,kalp,серце,кохан=heart,love,kiss,cupid;smil,улыб,радост,happ,счастл,laugh,смех,смеш,ржа,haha,весел,joy,sonri,risa,lach,läch,sourir,rire,sorri,riso,uśmiech,usmiech,gülü,gulum,посміх,смішн,радіс=smil,grin,laugh,joy,beam;sad,груст,печал,cry,плак,слез,tear,рыда,triste,llor,traurig,weine,pleur,piang,chor,smutn,płak,plak,üzgün,uzgun,ağla,agla,сум,плач=cry,sad,tear,sob,pensive,disappoint,worr;angr,злой,злост,гнев,ярост,rage,enojad,wütend,wutend,ärger,arger,colère,colere,fâch,arrabbi,raiva,zły,zly,wściek,kızgın,kizgin,злий,сердит=angry,rage,pout,symbols;kiss,цел,поцел,beso,besar,kuss,küss,bais,baci,beij,buzi,öp,поцілун=kiss;like,лайк,хорош,good,thumb,одобр,супер,great,bueno,gut,bien,bom,buono,dobr,iyi,добре=thumbs,ok,clap;pray,молит,спасиб,thank,please,пожалуйст,hope,надеж,gracias,danke,bitte,merci,grazie,obrigad,dzięk,dziek,teşekkür,tesekkur,дякую=folded,pray;hello,привет,bye,пока,wave,махат,hola,hallo,salut,bonjour,ciao,olá,czesc,cześć,merhaba,привіт=waving,wave;think,дума,размыш,сомнев=thinking;sleep,спат,сон,устал,tired,зева,yawn,dorm,sueño,sueno,schlaf,müde,mude,sonno,spać,spac,uyku,спати=sleep,yawn,tired;sick,боле,темпера,болит=sick,thermometer,mask,vomit;fire,огон,огн,fuego,feuer,fuoco,fogo,ogie,ateş,ates,вогон=fire,flame;горяч,жарк=hot;cold,холод,мерзн,замерз,snow,снег,лёд,ice,frío,frio,kalt,froid,freddo,zimn,soğuk,soguk=cold,snow,ice;sun,солн,лето,summer,sonne,soleil,sole,słońc,slonc,güneş,gunes,сонц=sun;rain,дожд,зонт,umbrella,lluvia,regen,pluie,pioggia,chuva,deszcz,yağmur,yagmur,дощ=rain,umbrella,cloud;cat,кош,кот,мяу,gato,gatto,katze,chat,kedi,кіт,кішк=cat;dog,соба,пёс,пес,щен,perro,hund,chien,cane,cão,cachorro,pies,köpek,kopek=dog,puppy;food,еда,ест,кушат,hungry,голод,обед,ужин,eat,comida,essen,nourriture,manger,cibo,jedzenie,yemek,їжа=pizza,hamburger,fork,spaghetti,bread,meat;drink,пить,пив,beer,вин,wine,бокал,cheers,cerveza,bier,bière,biere,birra,cerveja,piwo,bira,пиво,вино=beer,wine,cocktail,champagne,clinking;coffee,кофе,чай,tea,café,cafe,kaffee,caffè,caffe,kawa,kahve,кава=hot,teacup;money,деньг,cash,dollar,доллар,богат,rich,dinero,geld,argent,soldi,dinheiro,pieni,para,гроші,грош=money,dollar,coin,banknote;gift,подар,birthday,рожден,праздн,party,вечерин,поздрав,celebr,congrat,regalo,geschenk,cadeau,presente,prezent,hediye,подарун,cumplea,geburtstag,anniversaire,compleanno,aniversário,urodzin,doğum=gift,birthday,party,confetti,balloon,tada;music,музык,песн,song,sing,пет,танц,dance,música,musica,musik,musique,muzyk,müzik,muzik,музик=musical,note,microphone,dancer,guitar;car,машин,авто,drive,ехат,такси,coche,auto,voiture,macchina,carro,samochód,samochod,araba=automobile,car,taxi;travel,путеш,отпуск,vacation,пляж,beach,самол=airplane,beach,palm,luggage;home,дом,house,casa,haus,maison,dom,дім=house,home;work,работ,office,офис,study,школ,учеб,книг,book,laptop,ноутбук,trabajo,arbeit,travail,lavoro,trabalho,praca,робота=book,laptop,briefcase,pencil,memo;scary,страш,страх,боюсь,череп,skull,ghost,привидени=skull,ghost,fearful,scream;star,звезд,magic,волшеб,блест,estrella,stern,étoile,etoile,stella,estrela,gwiazd,yıldız,yildiz,зірк=star,sparkle,glowing;yes,да,верно,правиль,check=check;нет,стоп,запрет,stop,forbid=prohibited,entry,stop,cross;wow,удив,шок,shock,ого=astonish,surpris,hushed,scream,exploding,flushed;sport,спорт,футбол,мяч,ball,игр,game=ball,soccer,basketball,video,trophy;flower,цвет,роз,rose,tulip,весн,flor,blume,fleur,fiore,kwiat,çiçek,cicek,квіт=rose,tulip,blossom,flower;hand,рук,ладон,пальц,палец=hand,finger,palm,fist,point;flag,флаг=flag;торт,пирог=cake,shortcake;пицц=pizza;бургер,гамбург=hamburger;картош,фри=french,potato;хлеб,булк,багет=bread,baguette,croissant;сыр=cheese;яйц=egg;мороженое,мороженн=ice,cream;шоколад,конфет,сладк,леденц=chocolate,candy,lollipop,cookie,doughnut;печень=cookie;пончик=doughnut;яблок=apple;банан=banana;арбуз=watermelon;клубник,ягод=strawberry,blueberries,cherries;вишн=cherries;лимон=lemon;апельсин,мандарин=tangerine;виноград=grapes;помидор,томат=tomato;морков=carrot;огур=cucumber;кукуруз=maize;перец=pepper;гриб=mushroom;арахис,орех=peanuts,chestnut;мясо,стейк,колбас=meat,bacon,cut;рыб=fish;суши=sushi;лапш,рамен=steaming,spaghetti;попкорн=popcorn;молок=milk;вода,водич,капл=droplet,sweat;мыш=mouse;свин=pig;коров=cow;лошад,конь=horse;обезьян=monkey;мишк,медвед=bear;лис=fox;волк=wolf;лев=lion;тигр=tiger;кролик,заяц,зайч=rabbit;панд=panda;куриц,цыпл,петух=chicken,hatching,rooster;птиц,птич=bird;кит=whale;дельфин=dolphin;акул=shark;змея,змей=snake;лягуш=frog;бабоч=butterfly;пчел=honeybee;паук=spider;жук=beetle,lady;единорог=unicorn;слон=elephant;жираф=giraffe;черепах=turtle;осьминог=octopus;краб=crab;пингвин=penguin;сов=owl;утк=duck;орел,орёл=eagle;дерев,ёлк,елк=tree,evergreen,christmas;пальм=palm;кактус=cactus;листь,листв,лист=leaf,maple;гор=mountain;вулкан=volcano;океан,волн,море=wave;луна,лун,месяц,ноч=moon,crescent,night;радуг=rainbow;молни,гроз=lightning,thunder;облак,туч=cloud;ветер=wind;снежин,снеговик=snowflake,snowman;земл,планет=earth,globe;ракет,космос=rocket,milky;поезд=train,locomotive;автобус=bus;велосипед=bicycle;мотоцикл=motorcycle;корабл,лодк,яхт=ship,boat,sailboat;вертол=helicopter;грузов=delivery,truck;пожар=fire,engine;полиц=police;скорая=ambulance;телефон,мобил,смартфон,звонок=mobile,telephone;часы,часов,будильник=watch,clock,alarm;ключ=key;замок=lock;лампоч,идея=bulb;камера,фото=camera;тв,телевиз,видео=television,video;гитар=guitar;бараб=drum;микрофон=microphone;наушник=headphone;свеч=candle;бомб=bomb;нож=knife,dagger;меч=crossed,swords;корон=crown;кольц=ring;очк=glasses,sunglasses;шляп=hat,top;сумк=handbag,purse;обув,кроссов,туфл,ботин=shoe,boot;футболк,одежд,платье=shirt,jeans,dress;бикини,купальн=bikini;ангел=angel;дьявол,чёрт,черт,демон=horns,imp;клоун=clown;робот=robot;инопланет,пришелец=alien;какаш,говн=pile,poo;ребен,малыш,младен=baby,child;мужчин,парен=man,boy;женщин,девушк,девочк=woman,girl;бабушк,дедуш,стар=old;беремен=pregnant;глаз=eye,eyes;нос=nose;ух=ear;рот,губ=mouth,lips;язык=tongue;зуб=tooth;мозг=brain;кост=bone;нога,ног,ступн=foot,leg,footprints;мышц,сила,бицепс=flexed,biceps;кулак=fist;аплодис,хлоп=clapping;победа=victory;вопрос=question;восклиц=exclamation;миг,мигн,подмиг=winking;смущ,стесн=flushed;влюбл=heart-shaped,kissing;крут,круто,cool=sunglasses,fire;нейтр,равнодуш=neutral,expressionless;пьян=tumbler;шахмат=chess;карт=playing,card;кубик=die;плав,бассейн=swimmer;бег=runner;йога=lotus;врач,медиц,больниц=medical,stethoscope,hospital;таблетк,лекарств=pill;шприц,укол,вакцин=syringe;карандаш=pencil;ножниц=scissors;скрепк=paperclip;письм,почт,мейл=envelope,mail;календар=calendar;график=chart";

    private static String[][] synStems, synKeys;

    private static void parseSyn() {
        String[] es = SYN.split(";");
        String[][] st = new String[es.length][], kw = new String[es.length][];
        for (int i = 0; i < es.length; i++) {
            int q = es[i].indexOf('=');
            st[i] = es[i].substring(0, q).split(",");
            kw[i] = es[i].substring(q + 1).split(",");
        }
        synKeys = kw; synStems = st;
    }

    private String[] stemsFor(String w) {
        if (synStems == null) parseSyn();
        ArrayList<String> a = new ArrayList<>();
        a.add(w);
        for (int i = 0; i < synStems.length; i++) {
            for (String t : synStems[i]) {
                int tl = t.length();
                if ((w.startsWith(t) && (tl > 3 || w.length() <= tl + 2)) || (w.length() >= 3 && tl > w.length() && t.startsWith(w))) {
                    for (String x : synKeys[i]) if (!a.contains(x)) a.add(x);
                    break;
                }
            }
        }
        return a.toArray(new String[0]);
    }

    private void runSearch() {
        String q = query.toString().trim().toLowerCase(Locale.ROOT);
        ArrayList<String> r = new ArrayList<>();
        if (q.isEmpty()) {
            if (!recent.isEmpty()) for (String t : recent.split("\\s+")) r.add(t);
        } else {
            ensureKeys();
            String[] qw = q.split("\\s+");
            String[][] st = new String[qw.length][];
            for (int j = 0; j < qw.length; j++) st[j] = stemsFor(qw[j]);
            ArrayList<String> ex = new ArrayList<>();
            for (int i = 0; i < keyLines.length && r.size() + ex.size() < 150; i++) {
                String k = keyLines[i];
                boolean m = true, whole = true;
                for (String[] alts : st) {
                    boolean any = false, w = false;
                    for (String x : alts) {
                        if (k.contains(" " + x + " ")) { any = w = true; break; }
                        if (k.contains(" " + x)) any = true;
                    }
                    if (!any) { m = false; break; }
                    whole &= w;
                }
                if (m) (whole ? ex : r).add(keyTok[i]);
            }
            ex.addAll(r);
            r = ex;
        }
        results = r.toArray(new String[0]);
        resT0 = SystemClock.uptimeMillis();
        sScroll = 0f;
        fixMax();
    }

    private void fixMax() { sMax = Math.max(0f, results.length * sCell + 4 * den - (W - 56 * den - resX())); }

    private float resX() { return 14 * den + Math.min(W * 0.29f, 120 * den) + 6 * den; }

    private int rmIdx = -1;
    private final Runnable rmR = new Runnable() { @Override public void run() {
        if (rmIdx < 0 || rmIdx >= results.length || lis == null) return;
        sDrag = true;
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        lis.onRemove(results[rmIdx]);
    } };

    void setRecent(String s) {
        recent = s.trim();
        rebuildRecent();
        if (searchOn) runSearch();
        invalidate();
    }

    private boolean searchTouch(MotionEvent e) {
        float x = e.getX();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                sDownX = sLastX = x; sDrag = false;
                rmIdx = query.length() == 0 && x >= resX() && x < W - 56 * den ? (int) ((x - resX() + sScroll) / sCell) : -1;
                if (rmIdx >= 0) h.postDelayed(rmR, 500);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!sDrag && Math.abs(x - sDownX) > slop) { sDrag = true; h.removeCallbacks(rmR); }
                if (sDrag) { sScroll = Math.max(0f, Math.min(sMax, sScroll - (x - sLastX))); invalidate(); }
                sLastX = x;
                return true;
            case MotionEvent.ACTION_UP:
                h.removeCallbacks(rmR);
                if (!sDrag && lis != null) {
                    if (x > W - 56 * den) lis.onSearch(false);
                    else if (x >= resX()) {
                        int i = (int) ((x - resX() + sScroll) / sCell);
                        if (i >= 0 && i < results.length) {
                            tapCol = i; tapT = SystemClock.uptimeMillis();
                            invalidate();
                            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                            lis.onEmoji(results[i]);
                        }
                    }
                }
                sDrag = false;
                return true;
            default:
                h.removeCallbacks(rmR);
                sDrag = false;
                return true;
        }
    }

    private boolean drawSearch(Canvas c, long now) {
        float mid = H / 2f, qx = 14 * den, qe = resX() - 6 * den, rx = resX();
        searchBtn(c, W - 30 * den, TITLE_H * den / 2f, 44 * den, TITLE_H * den - 10 * den, true);
        pFill.setColor(th.spec);
        c.drawRoundRect(qx, 5 * den, qe, H - 5 * den, 14 * den, 14 * den, pFill);
        pSmall.setTextSize(15 * den);
        float o15 = offSmall * 15f / 20f, tx = qx + 12 * den, te = qe - 10 * den;
        c.save();
        c.clipRect(tx, 0, te, H);
        pSmall.setTextAlign(Paint.Align.LEFT);
        if (query.length() == 0) {
            pSmall.setColor(th.muted);
            c.drawText(KbText.t("Поиск"), tx, mid + o15, pSmall);
        } else {
            float tw = pSmall.measureText(query, 0, query.length());
            pSmall.setColor(th.keyText);
            c.drawText(query, 0, query.length(), tw > te - tx ? te - tw : tx, mid + o15, pSmall);
        }
        c.restore();
        pSmall.setTextAlign(Paint.Align.CENTER);
        pSmall.setTextSize(20 * den);

        boolean a = false;
        Paint.FontMetrics fm = pEmoji.getFontMetrics();
        float oe = -(fm.ascent + fm.descent) / 2f;
        c.save();
        c.clipRect(rx, 0, W - 56 * den, H);
        int first = Math.max(0, (int) (sScroll / sCell));
        for (int i = first; i < results.length; i++) {
            float x = rx + i * sCell + sCell / 2f - sScroll;
            if (x - sCell / 2f > W) break;
            float p = Anim.clamp((now - resT0 - Math.min(i, 12) * 16L) / 220f, 0f, 1f);
            float sc = 0.55f + 0.45f * Anim.back(p);
            if (p < 1f) a = true;
            if (tapT != 0 && i == tapCol) {
                float tp = Math.min(1f, (now - tapT) / 260f);
                sc *= 1f + 0.4f * (float) Math.sin(Math.PI * tp);
                pFill.setColor(Theme.fade(th.text, 0.10f * (1f - tp)));
                c.drawCircle(x, mid, sCell * 0.5f, pFill);
            }
            pEmoji.setAlpha((int) (255 * Anim.ease(p)));
            c.save();
            c.scale(sc, sc, x, mid);
            c.drawText(results[i], x, mid + oe, pEmoji);
            c.restore();
        }
        pEmoji.setAlpha(255);
        c.restore();
        return a;
    }

    private int barHit(float x) {
        if (x < 66 * den) return x < 62 * den ? -1 : -2;
        if (x > W - 66 * den) return 1000;
        float l = 66 * den, r = W - 66 * den, n = Math.max(1, names.length);
        int i = (int) ((x - l) / ((r - l) / n));
        return Math.max(0, Math.min(names.length - 1, i));
    }

    private void tapAt(float x, float y) {
        if (y < gridTop || y >= barTop || lis == null) return;
        int col = (int) ((x + scrollX - SIDE * den) / cell), r = (int) ((y - gridTop) / cell);
        if (col < 0 || col >= totalCols || r < 0 || r >= rows) return;
        int si = 0;
        for (int i = 0; i < startCol.length; i++) if (col >= startCol[i]) si = i;
        int idx = (col - startCol[si]) * rows + r;
        if (idx >= cells[si].length) return;
        tapCol = col; tapRow = r; tapT = SystemClock.uptimeMillis();
        performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        lis.onEmoji(cells[si][idx]);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        h.removeCallbacksAndMessages(null);
        if (vt != null) { vt.recycle(); vt = null; }
    }
}
