package dev.coldos.motion;

import android.app.*;
import android.app.usage.StorageStatsManager;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.graphics.Color;
import android.os.*;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.*;
import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.function.Consumer;
import org.json.JSONObject;

public class SettingsActivity extends Activity {
    private static final String INSTALLED = "dev.coldos.motion.INSTALL";
    private final ArrayList<View> pages = new ArrayList<>();
    private FrameLayout root;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION)
                startActivity((Intent) i.getParcelableExtra(Intent.EXTRA_INTENT));
            else if (status != PackageInstaller.STATUS_SUCCESS)
                toast("No se instaló: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
        }
    };

    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        boolean night = (getResources().getConfiguration().uiMode & 0x30) == 0x20;
        bg = night ? 0xFF000000 : 0xFFF1F2F6;
        surface = night ? 0xFF1B1C20 : 0xFFFFFFFF;
        ink = night ? 0xFFFFFFFF : 0xFF111215;
        if (!night) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        root.setBackgroundColor(bg);
        setContentView(root);
        IntentFilter filter = new IntentFilter(INSTALLED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
        push("Ajustes", this::home);
    }

    @Override protected void onDestroy() {
        unregisterReceiver(receiver);
        super.onDestroy();
    }

    private int bg, surface, ink;
    private static final int SUB = 0xFF8A8D96, LINE = 0x22888888;

    private void push(String title, Consumer<LinearLayout> fill) {
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(bg);
        page.setClickable(true);
        page.setFitsSystemWindows(true);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(64), dp(14), dp(32));
        TextView head = bold(title, 34, ink);
        head.setPadding(dp(10), 0, 0, dp(16));
        list.addView(head);
        fill.accept(list);
        scroll.addView(list);
        page.addView(scroll);
        TextView small = bold(title, 18, ink);
        small.setGravity(Gravity.CENTER);
        small.setBackgroundColor(bg);
        small.setAlpha(0);
        page.addView(small, new FrameLayout.LayoutParams(-1, dp(56)));
        if (!pages.isEmpty()) {
            TextView back = text("‹", 34, ink);
            back.setPadding(dp(20), dp(2), dp(20), dp(6));
            back.setOnClickListener(v -> onBackPressed());
            page.addView(back, new FrameLayout.LayoutParams(-2, -2));
        }
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            float k = Math.min(1, y / (float) dp(64));
            small.setAlpha(k);
            head.setAlpha(1 - k);
        });
        root.addView(page);
        if (!pages.isEmpty()) {
            int w = getResources().getDisplayMetrics().widthPixels;
            slide(page, w, 0, null);
            slide(pages.get(pages.size() - 1), 0, -w * 0.25f, null);
        }
        pages.add(page);
    }

    private void slide(View v, float from, float to, Runnable end) {
        v.setTranslationX(from);
        SpringAnimation a = new SpringAnimation(v, DynamicAnimation.TRANSLATION_X, to);
        a.getSpring().setDampingRatio(0.92f).setStiffness(380);
        if (end != null) a.addEndListener((x, c, value, vel) -> end.run());
        a.start();
    }

    @Override public void onBackPressed() {
        if (pages.size() < 2) { finish(); return; }
        View top = pages.remove(pages.size() - 1);
        slide(top, 0, root.getWidth(), () -> root.removeView(top));
        slide(pages.get(pages.size() - 1), -root.getWidth() * 0.25f, 0, null);
    }

    private TextView text(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private TextView bold(String s, float size, int color) {
        TextView t = text(s, size, color);
        t.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        return t;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Anim.box(surface, dp(28)));
        c.setClipToOutline(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(12);
        parent.addView(c, p);
        return c;
    }

    private void tappable(View v, Runnable tap) {
        v.setOnTouchListener((view, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) view.setAlpha(0.55f);
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) view.animate().alpha(1).setDuration(220);
            return false;
        });
        v.setOnClickListener(x -> tap.run());
    }

    private TextView row(LinearLayout card, String title, String value, Runnable tap) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(20), dp(14), dp(20), dp(14));
        r.addView(text(title + (tap == null ? "" : "  ›"), 16, ink));
        TextView v = text(value, 13, SUB);
        if (!value.isEmpty()) r.addView(v);
        if (tap != null) tappable(r, tap);
        card.addView(r);
        return v;
    }

    private void item(LinearLayout card, int kind, int color, String title, String value, Runnable tap) {
        if (card.getChildCount() > 0) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
            lp.setMargins(dp(64), 0, dp(18), 0);
            View line = new View(this);
            line.setBackgroundColor(LINE);
            card.addView(line, lp);
        }
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(16), dp(13), dp(18), dp(13));
        FrameLayout icon = new FrameLayout(this);
        icon.setBackground(Anim.box(color, dp(11)));
        icon.addView(new Glyph(this, kind), new FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER));
        r.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView name = text(title, 16, ink);
        name.setPadding(dp(14), 0, dp(8), 0);
        r.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(text(value, 13, SUB));
        r.addView(text("  ›", 20, SUB));
        r.setTag(title.toLowerCase());
        tappable(r, tap);
        card.addView(r);
    }

    private Runnable open(String action) {
        return () -> {
            try { startActivity(new Intent(action)); }
            catch (Exception e) { toast("No disponible en este móvil"); }
        };
    }

    private void system(LinearLayout card, String title, String action) {
        row(card, title, "", open(action));
    }

    private void home(LinearLayout list) {
        EditText search = new EditText(this);
        search.setHint("Buscar en ajustes");
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(ink);
        search.setHintTextColor(SUB);
        search.setBackground(Anim.box(surface, dp(24)));
        search.setPadding(dp(20), dp(12), dp(20), dp(12));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.bottomMargin = dp(12);
        list.addView(search, sp);
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable e) { filter(list, e.toString().trim().toLowerCase()); }
        });

        LinearLayout c = card(list);
        LinearLayout me = new LinearLayout(this);
        me.setGravity(Gravity.CENTER_VERTICAL);
        me.setPadding(dp(16), dp(16), dp(18), dp(16));
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Anim.box(0xFF0B2A4A, dp(28)));
        badge.addView(new ColdLogo(this), new FrameLayout.LayoutParams(dp(50), dp(50), Gravity.CENTER));
        me.addView(badge, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(14), 0, 0, 0);
        words.addView(bold(Build.MODEL, 18, ink));
        words.addView(text("ColdOS 0." + version() + " · Android " + Build.VERSION.RELEASE, 13, SUB));
        me.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        me.addView(text("›", 22, SUB));
        me.setTag("acerca del teléfono dispositivo versión");
        tappable(me, () -> push("Acerca del teléfono", this::about));
        c.addView(me);

        c = card(list);
        item(c, 0, 0xFF2F8CFF, "Wi-Fi", "", open(Settings.ACTION_WIFI_SETTINGS));
        item(c, 2, 0xFF2F8CFF, "Bluetooth", "", open(Settings.ACTION_BLUETOOTH_SETTINGS));
        item(c, 1, 0xFF34C759, "Red móvil", "", open(Settings.ACTION_DATA_ROAMING_SETTINGS));
        item(c, 5, 0xFFFF9F0A, "Modo avión", "", open(Settings.ACTION_AIRPLANE_MODE_SETTINGS));
        c = card(list);
        item(c, 8, 0xFFFFB300, "Pantalla y brillo", "", open(Settings.ACTION_DISPLAY_SETTINGS));
        item(c, 9, 0xFFFF375F, "Sonido y vibración", "", open(Settings.ACTION_SOUND_SETTINGS));
        item(c, 24, 0xFFFF453A, "Notificaciones", "", open("android.settings.ALL_APPS_NOTIFICATION_SETTINGS"));
        item(c, 7, 0xFF34C759, "Batería", "", () -> push("Batería", this::battery));
        item(c, 27, 0xFF5E5CE6, "Almacenamiento y memoria", "", () -> push("Almacenamiento", this::storage));
        c = card(list);
        item(c, 19, 0xFF5B8DEF, "Aplicaciones", "", open(Settings.ACTION_APPLICATION_SETTINGS));
        item(c, 20, 0xFF30B0C7, "Seguridad", "", open(Settings.ACTION_SECURITY_SETTINGS));
        item(c, 4, 0xFF7D7AFF, "Privacidad", "", open(Settings.ACTION_PRIVACY_SETTINGS));
        item(c, 17, 0xFF2F8CFF, "Ubicación", "", open(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        item(c, 21, 0xFFFF9F0A, "Cuentas", "", open(Settings.ACTION_SYNC_SETTINGS));
        c = card(list);
        item(c, 22, 0xFF30B0C7, "Idioma", "", open(Settings.ACTION_LOCALE_SETTINGS));
        item(c, 23, 0xFF8E8E93, "Fecha y hora", "", open(Settings.ACTION_DATE_SETTINGS));
        item(c, 25, 0xFF34C759, "Accesibilidad", "", open(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        item(c, 26, 0xFF636366, "Opciones de desarrollador", "", open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        item(c, 13, 0xFF8E8E93, "Todos los ajustes de Android", "", open(Settings.ACTION_SETTINGS));
    }

    private void filter(LinearLayout list, String query) {
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (!(child instanceof LinearLayout)) continue;
            LinearLayout group = (LinearLayout) child;
            boolean any = query.isEmpty();
            for (int j = 0; j < group.getChildCount(); j++) {
                View v = group.getChildAt(j);
                boolean show = query.isEmpty() || (v.getTag() != null && v.getTag().toString().contains(query));
                v.setVisibility(show ? View.VISIBLE : View.GONE);
                any |= show;
            }
            group.setVisibility(any ? View.VISIBLE : View.GONE);
        }
    }

    private void tiles(LinearLayout list, int k1, String l1, String v1, int k2, String l2, String v2) {
        LinearLayout pair = new LinearLayout(this);
        int[] kinds = {k1, k2};
        String[][] data = {{l1, v1}, {l2, v2}};
        for (int i = 0; i < 2; i++) {
            LinearLayout t = new LinearLayout(this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setPadding(dp(18), dp(18), dp(14), dp(18));
            t.setBackground(Anim.box(surface, dp(30)));
            FrameLayout icon = new FrameLayout(this);
            android.graphics.drawable.GradientDrawable round = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFF5CC8FF, 0xFF2563EB});
            round.setCornerRadius(dp(20));
            icon.setBackground(round);
            icon.addView(new Glyph(this, kinds[i]), new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
            t.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
            TextView label = text(data[i][0], 13, SUB);
            label.setPadding(0, dp(14), 0, dp(3));
            t.addView(label);
            t.addView(bold(data[i][1], 17, ink));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            if (i == 1) p.leftMargin = dp(12);
            pair.addView(t, p);
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(12);
        list.addView(pair, p);
    }

    private TextView shiny(String s, float size) {
        TextView t = bold(s, size, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.getPaint().setShader(new android.graphics.LinearGradient(0, 0, 0, dp(size * 1.15f),
            Color.WHITE, 0xFF8FDBFF, android.graphics.Shader.TileMode.CLAMP));
        return t;
    }

    private void about(LinearLayout list) {
        FrameLayout hero = new FrameLayout(this);
        hero.setBackground(Anim.box(0xFF050D1F, dp(38)));
        hero.setClipToOutline(true);
        hero.addView(new Aurora(this), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout front = new LinearLayout(this);
        front.setOrientation(LinearLayout.VERTICAL);
        front.setGravity(Gravity.CENTER_HORIZONTAL);
        front.setPadding(0, dp(26), 0, 0);
        ColdLogo logo = new ColdLogo(this);
        logo.interactive = true;
        front.addView(logo, new LinearLayout.LayoutParams(dp(210), dp(210)));
        front.addView(shiny("ColdOS", 24));
        front.addView(shiny("0." + version(), 68));
        TextView check = text("Buscar actualizaciones  ›", 13, Color.WHITE);
        check.setBackground(Anim.box(0x2EFFFFFF, dp(22)));
        check.setPadding(dp(20), dp(10), dp(20), dp(10));
        tappable(check, () -> push("Actualizaciones", this::updates));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
        cp.topMargin = dp(14);
        front.addView(check, cp);
        hero.addView(front);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, dp(440));
        hp.bottomMargin = dp(12);
        list.addView(hero, hp);
        hero.getViewTreeObserver().addOnScrollChangedListener(() -> {
            if (!(list.getParent() instanceof ScrollView)) return;
            int y = ((ScrollView) list.getParent()).getScrollY();
            front.setTranslationY(y * 0.35f);
            front.setAlpha(Math.max(0, 1 - y / (float) dp(360)));
        });

        LinearLayout c = card(list);
        try {
            StorageStatsManager st = (StorageStatsManager) getSystemService(STORAGE_STATS_SERVICE);
            long total = st.getTotalBytes(StorageManager.UUID_DEFAULT);
            long used = total - st.getFreeBytes(StorageManager.UUID_DEFAULT);
            row(c, "Almacenamiento", gb(used) + " usados de " + gb(total), () -> push("Almacenamiento", this::storage));
            bar(c, used / (float) total);
            c.setPadding(0, 0, 0, dp(10));
        } catch (IOException e) { row(c, "Almacenamiento", "No disponible", null); }

        ActivityManager.MemoryInfo mem = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mem);
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        Display screen = getWindowManager().getDefaultDisplay();
        screen.getRealMetrics(m);
        tiles(list, 28, "Dispositivo", Build.MANUFACTURER + " " + Build.MODEL,
            29, "Procesador", chip());
        tiles(list, 30, "Memoria RAM", gb(mem.totalMem),
            8, "Pantalla", m.widthPixels + " × " + m.heightPixels + "\n" + Math.round(screen.getRefreshRate()) + " Hz");

        c = card(list);
        row(c, "Versión de Android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")", null);
        row(c, "Parche de seguridad", Build.VERSION.SECURITY_PATCH, null);
        row(c, "Número de compilación", Build.DISPLAY, null);
        row(c, "Kernel", System.getProperty("os.version"), null);
        row(c, "Núcleos y arquitectura", Runtime.getRuntime().availableProcessors() + " · " + Build.SUPPORTED_ABIS[0], null);
        long min = SystemClock.elapsedRealtime() / 60000;
        row(c, "Tiempo encendido", (min / 60) + " h " + (min % 60) + " min", null);

        // Las tarjetas entran una tras otra.
        for (int i = 1; i < list.getChildCount(); i++) {
            View v = list.getChildAt(i);
            v.setAlpha(0);
            v.setTranslationY(dp(70));
            v.postDelayed(() -> {
                v.animate().alpha(1).setDuration(260);
                SpringAnimation a = new SpringAnimation(v, DynamicAnimation.TRANSLATION_Y, 0);
                a.getSpring().setDampingRatio(0.75f).setStiffness(260);
                a.start();
            }, 60 + i * 55L);
        }
    }

    /** Nombre comercial del procesador a partir de su código (SM7635 → Snapdragon 7s Gen 3). */
    private String chip() {
        if (Build.VERSION.SDK_INT < 31) return Build.HARDWARE;
        String code = Build.SOC_MODEL.toUpperCase();
        if (code.startsWith("SM6375-AC")) return "Snapdragon 6s Gen 3";
        for (String pair : "8850=8 Elite Gen 5,8845=8 Gen 5,8750=8 Elite,8735=8s Gen 4,8650=8 Gen 3,8635=8s Gen 3,8550=8 Gen 2,8475=8+ Gen 1,8450=8 Gen 1,8350=888,8250=865,8150=855,7750=7 Gen 4,7675=7+ Gen 3,7635=7s Gen 3,7550=7 Gen 3,7475=7+ Gen 2,7450=7 Gen 1,7435=7s Gen 2,7325=778G,7250=765G,6650=6 Gen 4,6475=6 Gen 3,6450=6 Gen 1,6375=695,6225=680,4450=4 Gen 2,4375=4 Gen 1".split(",")) {
            String[] p = pair.split("=");
            if (code.startsWith("SM" + p[0])) return "Snapdragon " + p[1];
        }
        return code.startsWith("SM") ? "Snapdragon (" + code + ")" : Build.SOC_MANUFACTURER + " " + code;
    }

    private void battery(LinearLayout list) {
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) return;
        LinearLayout c = card(list);
        int level = b.getIntExtra("level", 0) * 100 / b.getIntExtra("scale", 100);
        row(c, "Carga", level + " %", null);
        bar(c, level / 100f);
        row(c, "Estado", b.getIntExtra("plugged", 0) != 0 ? "Conectado al cargador" : "Usando batería", null);
        row(c, "Temperatura", b.getIntExtra("temperature", 0) / 10f + " °C", null);
        row(c, "Voltaje", b.getIntExtra("voltage", 0) / 1000f + " V", null);
        row(c, "Salud", b.getIntExtra("health", 0) == BatteryManager.BATTERY_HEALTH_GOOD ? "Buena" : "Revisar", null);
        system(c, "Uso de batería", Intent.ACTION_POWER_USAGE_SUMMARY);
    }

    private String gb(long bytes) { return android.text.format.Formatter.formatFileSize(this, bytes); }

    private void bar(LinearLayout card, float part) {
        FrameLayout track = new FrameLayout(this);
        track.setBackground(Anim.box(LINE, dp(6)));
        View fill = new View(this);
        fill.setBackground(Anim.box(0xFF2F8CFF, dp(6)));
        track.addView(fill, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(12));
        p.setMargins(dp(20), 0, dp(20), dp(8));
        card.addView(track, p);
        fill.setPivotX(0);
        fill.setScaleX(0);
        SpringAnimation a = new SpringAnimation(fill, DynamicAnimation.SCALE_X, part);
        a.getSpring().setDampingRatio(0.9f).setStiffness(120);
        a.start();
    }

    private void storage(LinearLayout list) {
        LinearLayout c = card(list);
        try {
            StorageStatsManager s = (StorageStatsManager) getSystemService(STORAGE_STATS_SERVICE);
            long total = s.getTotalBytes(StorageManager.UUID_DEFAULT), free = s.getFreeBytes(StorageManager.UUID_DEFAULT);
            row(c, "Almacenamiento", gb(total - free) + " usados de " + gb(total) + " · " + gb(free) + " libres", null);
            bar(c, (total - free) / (float) total);
        } catch (IOException e) {
            row(c, "Almacenamiento", "No se pudo leer", null);
        }
        system(c, "Gestionar archivos", Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
        c = card(list);
        row(c, "Memoria RAM", gb(m.totalMem - m.availMem) + " usados de " + gb(m.totalMem), null);
        bar(c, (m.totalMem - m.availMem) / (float) m.totalMem);
    }

    private int version() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; }
        catch (Exception e) { return 0; }
    }

    private void updates(LinearLayout list) {
        LinearLayout c = card(list);
        row(c, "Repositorio", getString(R.string.repo), () -> startActivity(
            new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/" + getString(R.string.repo)))));
        TextView status = row(c, "Versión instalada", String.valueOf(version()), null);
        String[] url = new String[1];
        LinearLayout button = card(list);
        TextView action = text("Buscar actualizaciones", 16, Color.WHITE);
        action.setGravity(Gravity.CENTER);
        action.setPadding(0, dp(16), 0, dp(16));
        button.setBackground(Anim.box(0xFF2F8CFF, dp(28)));
        button.addView(action);
        action.setOnClickListener(v -> {
            if (url[0] != null) { status.setText("Descargando…"); install(url[0], status); return; }
            status.setText("Buscando…");
            new Thread(() -> {
                try {
                    HttpURLConnection h = (HttpURLConnection) new URL("https://api.github.com/repos/"
                        + getString(R.string.repo) + "/releases/latest").openConnection();
                    h.setRequestProperty("User-Agent", "ColdOS");
                    JSONObject j;
                    try (java.util.Scanner in = new java.util.Scanner(h.getInputStream(), "UTF-8")) {
                        j = new JSONObject(in.useDelimiter("\\A").next());
                    }
                    int latest = Integer.parseInt(j.getString("tag_name").substring(1));
                    String file = j.getJSONArray("assets").getJSONObject(0).getString("browser_download_url");
                    runOnUiThread(() -> {
                        if (latest > version()) {
                            url[0] = file;
                            status.setText("Disponible la versión " + latest);
                            action.setText("Descargar e instalar");
                        } else status.setText(version() + " · Ya estás al día");
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> status.setText("No se pudo comprobar: " + e.getMessage()));
                }
            }).start();
        });
    }

    private void install(String url, TextView status) {
        new Thread(() -> {
            try {
                PackageInstaller installer = getPackageManager().getPackageInstaller();
                int id = installer.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
                try (PackageInstaller.Session session = installer.openSession(id)) {
                    try (InputStream in = new URL(url).openStream(); OutputStream out = session.openWrite("apk", 0, -1)) {
                        byte[] buffer = new byte[65536];
                        for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
                        session.fsync(out);
                    }
                    session.commit(PendingIntent.getBroadcast(this, id, new Intent(INSTALLED).setPackage(getPackageName()),
                        PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
                }
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Error: " + e.getMessage()));
            }
        }).start();
    }
}
