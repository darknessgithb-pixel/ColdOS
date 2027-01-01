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
        root.setBackgroundColor(Color.parseColor("#07131F"));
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

    private void push(String title, Consumer<LinearLayout> fill) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#07131F"));
        scroll.setClickable(true);
        scroll.setFitsSystemWindows(true);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(48), dp(16), dp(32));
        TextView head = text(title, 34, Color.WHITE);
        head.setPadding(dp(8), 0, 0, dp(20));
        list.addView(head);
        fill.accept(list);
        scroll.addView(list);
        root.addView(scroll);
        if (!pages.isEmpty()) slide(scroll, getResources().getDisplayMetrics().widthPixels, 0, null);
        pages.add(scroll);
    }

    private void slide(View v, float from, float to, Runnable end) {
        v.setTranslationX(from);
        SpringAnimation a = new SpringAnimation(v, DynamicAnimation.TRANSLATION_X, to);
        a.getSpring().setDampingRatio(0.95f).setStiffness(400);
        if (end != null) a.addEndListener((x, c, value, vel) -> end.run());
        a.start();
    }

    @Override public void onBackPressed() {
        if (pages.size() < 2) { finish(); return; }
        View top = pages.remove(pages.size() - 1);
        slide(top, 0, root.getWidth(), () -> root.removeView(top));
    }

    private TextView text(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Anim.box(0xFF132536, dp(24)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(12);
        parent.addView(c, p);
        return c;
    }

    private TextView row(LinearLayout card, String title, String value, Runnable tap) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(20), dp(14), dp(20), dp(14));
        r.addView(text(title + (tap == null ? "" : "  ›"), 16, Color.WHITE));
        TextView v = text(value, 13, 0xFF8FA6BC);
        if (!value.isEmpty()) r.addView(v);
        if (tap != null) r.setOnClickListener(x -> tap.run());
        card.addView(r);
        return v;
    }

    private void system(LinearLayout card, String title, String action) {
        row(card, title, "", () -> {
            try { startActivity(new Intent(action)); }
            catch (Exception e) { toast("No disponible en este móvil"); }
        });
    }

    private void home(LinearLayout list) {
        LinearLayout c = card(list);
        row(c, Build.MANUFACTURER + " " + Build.MODEL, "Acerca del teléfono", () -> push("Acerca del teléfono", this::about));
        row(c, "Actualizaciones de ColdOS", "Versión " + version(), () -> push("Actualizaciones", this::updates));
        c = card(list);
        system(c, "Wi-Fi", Settings.ACTION_WIFI_SETTINGS);
        system(c, "Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS);
        system(c, "Red móvil", Settings.ACTION_DATA_ROAMING_SETTINGS);
        system(c, "Modo avión", Settings.ACTION_AIRPLANE_MODE_SETTINGS);
        c = card(list);
        system(c, "Pantalla y brillo", Settings.ACTION_DISPLAY_SETTINGS);
        system(c, "Sonido y vibración", Settings.ACTION_SOUND_SETTINGS);
        system(c, "Notificaciones", "android.settings.ALL_APPS_NOTIFICATION_SETTINGS");
        row(c, "Batería", "", () -> push("Batería", this::battery));
        row(c, "Almacenamiento y memoria", "", () -> push("Almacenamiento", this::storage));
        c = card(list);
        system(c, "Aplicaciones", Settings.ACTION_APPLICATION_SETTINGS);
        system(c, "Seguridad", Settings.ACTION_SECURITY_SETTINGS);
        system(c, "Privacidad", Settings.ACTION_PRIVACY_SETTINGS);
        system(c, "Ubicación", Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        system(c, "Cuentas", Settings.ACTION_SYNC_SETTINGS);
        system(c, "Idioma", Settings.ACTION_LOCALE_SETTINGS);
        system(c, "Fecha y hora", Settings.ACTION_DATE_SETTINGS);
        system(c, "Accesibilidad", Settings.ACTION_ACCESSIBILITY_SETTINGS);
        system(c, "Opciones de desarrollador", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
        system(c, "Todos los ajustes de Android", Settings.ACTION_SETTINGS);
    }

    private void about(LinearLayout list) {
        LinearLayout c = card(list);
        row(c, "Modelo", Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ")", null);
        row(c, "Procesador", Build.VERSION.SDK_INT >= 31 ? Build.SOC_MANUFACTURER + " " + Build.SOC_MODEL : Build.HARDWARE, null);
        row(c, "Núcleos y arquitectura", Runtime.getRuntime().availableProcessors() + " · " + Build.SUPPORTED_ABIS[0], null);
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        Display screen = getWindowManager().getDefaultDisplay();
        screen.getRealMetrics(m);
        row(c, "Pantalla", m.widthPixels + " × " + m.heightPixels + " · " + m.densityDpi + " ppp · " + Math.round(screen.getRefreshRate()) + " Hz", null);
        c = card(list);
        row(c, "Android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")", null);
        row(c, "Parche de seguridad", Build.VERSION.SECURITY_PATCH, null);
        row(c, "Compilación", Build.DISPLAY, null);
        row(c, "Kernel", System.getProperty("os.version"), null);
        long min = SystemClock.elapsedRealtime() / 60000;
        row(c, "Tiempo encendido", (min / 60) + " h " + (min % 60) + " min", null);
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
        track.setBackground(Anim.box(0x33FFFFFF, dp(6)));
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
