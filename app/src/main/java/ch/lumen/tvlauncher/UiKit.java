package ch.lumen.tvlauncher;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.widget.TextView;

/** Kleine UI-Bausteine im ruhigen Lumen-Stil: dunkle Flächen, Fokus = heller mit weißem Rand. */
final class UiKit {
    static final int SURFACE = 0xE02A2E36;        // Kachel/Pille in Ruhe
    static final int SURFACE_FOCUS = 0xFF3B404A;  // Kachel/Pille mit Fokus
    static final int RING = 0xF2FFFFFF;           // weißer Fokusrand

    private UiKit() {}

    static TextView text(Context c, CharSequence s, float px, int color, boolean medium) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
        t.setTextColor(color);
        t.setTypeface(android.graphics.Typeface.create(medium ? "sans-serif-medium" : "sans-serif", android.graphics.Typeface.NORMAL));
        return t;
    }

    /** Hintergrund für Kacheln, Pillen und Karten; mit focusable=true inklusive Fokuszustand. */
    static Drawable surface(Dims d, float radius, boolean focusable) {
        GradientDrawable off = new GradientDrawable();
        off.setCornerRadius(radius);
        off.setColor(SURFACE);
        if (!focusable) return off;
        GradientDrawable on = new GradientDrawable();
        on.setCornerRadius(radius);
        on.setColor(SURFACE_FOCUS);
        on.setStroke(Math.max(2, Math.round(d.sh * 0.0032f)), RING);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused}, on);
        bg.addState(new int[]{}, off);
        return bg;
    }

    /** Pille: dunkle Fläche, bei Fokus heller mit weißem Rand. */
    static TextView pill(Context c, CharSequence s, Dims d) {
        TextView t = text(c, s, d.sh * 0.027f, 0xFFFFFFFF, false);
        t.setBackground(surface(d, d.sh, true));
        t.setGravity(android.view.Gravity.CENTER);
        int ph = Math.round(d.sh * 0.04f), pv = Math.round(d.sh * 0.016f);
        t.setPadding(ph, pv, ph, pv);
        t.setMinWidth(Math.round(d.sh * 0.19f));
        t.setFocusable(true);
        t.setClickable(true);
        t.setOnFocusChangeListener((v, f) ->
                v.animate().scaleX(f ? 1.05f : 1f).scaleY(f ? 1.05f : 1f).setDuration(160).start());
        return t;
    }
}
