package ch.lumen.tvlauncher;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Date;

/** Benachrichtigung als ruhige Pille: farbiger Punkt, Titel und (heller) Text in einer Zeile. */
@SuppressLint("ViewConstructor")
final class NotifCard extends LinearLayout {
    static final int DOT = 0xFFF2A23A;

    final Notif notif;
    private final TextView time;

    NotifCard(Context c, Notif n, Dims d, boolean focusable) {
        super(c);
        notif = n;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        int ph = Math.round(d.sh * 0.028f), pv = Math.round(d.sh * 0.017f);
        setPadding(ph, pv, Math.round(ph * 1.2f), pv);
        setBackground(UiKit.surface(d, d.sh, true));
        setMinimumWidth(Math.round(d.sw * 0.29f));

        View dot = new View(c);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(DOT);
        dot.setBackground(g);
        int ds = Math.round(d.sh * 0.017f);
        LayoutParams dl = new LayoutParams(ds, ds);
        dl.rightMargin = Math.round(d.sh * 0.017f);
        addView(dot, dl);

        String titleText = n.title.isEmpty() ? (n.message.isEmpty() ? "Home Assistant" : n.message) : n.title;
        SpannableStringBuilder sb = new SpannableStringBuilder(titleText);
        if (!n.title.isEmpty() && !n.message.isEmpty()) {
            int s = sb.length();
            sb.append("  ·  ").append(n.message.replace('\n', ' '));
            sb.setSpan(new ForegroundColorSpan(0xA6FFFFFF), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView text = UiKit.text(c, sb, d.sh * 0.027f, 0xFFFFFFFF, false);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setMaxWidth(Math.round(d.sw * 0.42f));
        addView(text, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        time = UiKit.text(c, "", d.sh * 0.02f, 0x73FFFFFF, false);
        LayoutParams tl = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        tl.leftMargin = Math.round(d.sh * 0.02f);
        addView(time, tl);

        updateTime();
        setFocusable(focusable);
        setClickable(focusable);
        if (focusable) {
            setOnFocusChangeListener((v, f) ->
                    v.animate().scaleX(f ? 1.03f : 1f).scaleY(f ? 1.03f : 1f).setDuration(160).start());
        }
        setPivotX(0f);
    }

    void updateTime() {
        long mins = (System.currentTimeMillis() - notif.time) / 60000;
        String s;
        if (mins < 1) s = "";
        else if (mins < 60) s = mins + " Min.";
        else if (mins < 180) s = (mins / 60) + " Std.";
        else s = DateFormat.getTimeFormat(getContext()).format(new Date(notif.time));
        time.setText(s);
        time.setVisibility(s.isEmpty() ? GONE : VISIBLE);
    }

    static int width(Dims d) {
        return Math.round(d.sw * 0.3f);
    }
}
