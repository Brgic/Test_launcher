package ch.lumen.tvlauncher;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import java.io.File;
import java.io.FileWriter;

/**
 * Fängt die Assistant-/Sprach-/Suchtaste der Fernbedienung ab und löst damit die in Home Assistant
 * hinterlegte Aktion aus ("remote_key" in der Knopfliste). Ist nichts hinterlegt, bleibt die Taste
 * unverändert. Die letzten Tastencodes stehen zur Diagnose in keylog.txt im App-Ordner.
 */
public final class KeyService extends AccessibilityService {
    private static final int[] DEFAULT_KEYS = {
            KeyEvent.KEYCODE_ASSIST, KeyEvent.KEYCODE_VOICE_ASSIST, KeyEvent.KEYCODE_SEARCH
    };
    private long lastFire;
    private final StringBuilder log = new StringBuilder();

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) writeLog(e);
        final String own = keyAction(e.getKeyCode());
        if (own != null) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0
                    && System.currentTimeMillis() - lastFire > 800) {
                lastFire = System.currentTimeMillis();
                runAction(own);
            }
            return true;
        }
        if (!isRemoteKey(e.getKeyCode())) return false;
        final String target = HaButtons.remoteKeyTarget(this);
        if (target == null) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0
                && System.currentTimeMillis() - lastFire > 1500) {
            lastFire = System.currentTimeMillis();
            String name = target;
            for (HaButtons.Btn b : HaButtons.load(this)) if (b.id.equals(target)) name = b.name;
            Toast.makeText(this, name, Toast.LENGTH_SHORT).show();
            final HaButtons.Btn btn = new HaButtons.Btn(target, name);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    HaButtons.trigger(getApplicationContext(), btn);
                }
            }, "lumen-key").start();
        }
        return true;   // Taste verbrauchen (Down und Up)
    }

    /**
     * Eigene Belegung aus key_actions.txt im App-Ordner, eine Zeile pro Taste: "Tastencode=Ziel".
     * Ziel ist ein Paketname (App öffnen) oder scene.x / script.x (Home Assistant per Webhook).
     */
    private String keyAction(int code) {
        try {
            File dir = getExternalFilesDir(null);
            File f = dir == null ? null : new File(dir, "key_actions.txt");
            if (f == null || !f.isFile() || f.length() > 4096) return null;
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f))) {
                String l;
                while ((l = r.readLine()) != null) {
                    l = l.trim();
                    int eq = l.indexOf('=');
                    if (l.startsWith("#") || eq <= 0) continue;
                    try {
                        if (Integer.parseInt(l.substring(0, eq).trim()) == code) {
                            String t = l.substring(eq + 1).trim();
                            return t.isEmpty() ? null : t;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private void runAction(String target) {
        if (target.startsWith("scene.") || target.startsWith("script.")) {
            String name = target;
            for (HaButtons.Btn b : HaButtons.load(this)) if (b.id.equals(target)) name = b.name;
            Toast.makeText(this, name, Toast.LENGTH_SHORT).show();
            final HaButtons.Btn btn = new HaButtons.Btn(target, name);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    HaButtons.trigger(getApplicationContext(), btn);
                }
            }, "lumen-key").start();
            return;
        }
        // Manche Hersteller (z. B. Philips bei der Netflix-Taste) reagieren selbst noch auf die Taste
        // und holen danach den Startbildschirm nach vorne – darum kurz warten und notfalls nachstarten.
        final String pkg = target;
        android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                launch(pkg);
            }
        }, 150);
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!pkg.equals(foregroundPackage())) launch(pkg);
            }
        }, 1500);
    }

    private volatile String lastWindowPkg;

    private String foregroundPackage() {
        return lastWindowPkg;
    }

    private void launch(String target) {
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            android.content.Intent i = null;
            if (android.os.Build.VERSION.SDK_INT >= 21) i = pm.getLeanbackLaunchIntentForPackage(target);
            if (i == null) i = pm.getLaunchIntentForPackage(target);
            if (i == null) return;
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    | android.content.Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    private boolean isRemoteKey(int code) {
        for (int k : extraKeys()) if (k == code) return true;
        for (int k : DEFAULT_KEYS) if (k == code) return true;
        return false;
    }

    /** Zusätzliche Tastencodes aus remote_keys.txt (eine Zahl pro Zeile), für Hersteller-Tasten. */
    private int[] extraKeys() {
        try {
            File dir = getExternalFilesDir(null);
            File f = dir == null ? null : new File(dir, "remote_keys.txt");
            if (f == null || !f.isFile() || f.length() > 1024) return new int[0];
            StringBuilder sb = new StringBuilder();
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f))) {
                String l;
                while ((l = r.readLine()) != null) sb.append(l).append(' ');
            }
            String[] lines = sb.toString().trim().split("\\s+");
            int[] out = new int[lines.length];
            int n = 0;
            for (String l : lines) {
                try {
                    out[n++] = Integer.parseInt(l.trim());
                } catch (NumberFormatException ignored) {
                    n--;
                }
            }
            return java.util.Arrays.copyOf(out, Math.max(n, 0));
        } catch (Throwable t) {
            return new int[0];
        }
    }

    private void writeLog(KeyEvent e) {
        try {
            log.append(System.currentTimeMillis() / 1000).append(' ')
                    .append(KeyEvent.keyCodeToString(e.getKeyCode())).append(' ')
                    .append(e.getKeyCode()).append(" scan=").append(e.getScanCode()).append('\n');
            if (log.length() > 2000) log.delete(0, log.length() - 2000);
            File dir = getExternalFilesDir(null);
            if (dir == null) return;
            try (FileWriter w = new FileWriter(new File(dir, "keylog.txt"))) {
                w.write(log.toString());
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event != null && event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && event.getPackageName() != null) {
            lastWindowPkg = event.getPackageName().toString();
        }
    }

    @Override
    public void onInterrupt() {
    }
}
