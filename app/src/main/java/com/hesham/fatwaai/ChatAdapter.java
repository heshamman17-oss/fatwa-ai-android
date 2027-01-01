package com.hesham.fatwaai;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Renders the chat: user bubbles on one side, answers on the other. */
public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.VH> {

    private final Context ctx;
    private final boolean night;
    private final List<Msg> items = new ArrayList<>();

    public ChatAdapter(Context ctx, boolean night) {
        this.ctx = ctx;
        this.night = night;
    }

    public void add(Msg m) {
        items.add(m);
        notifyItemInserted(items.size() - 1);
    }

    public void removeLast() {
        if (items.isEmpty()) return;
        int i = items.size() - 1;
        items.remove(i);
        notifyItemRemoved(i);
    }

    public java.util.List<Msg> items() {
        return new ArrayList<>(items);
    }

    public void clear() {
        items.clear();
        notifyDataSetChanged();
    }

    public int count() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        LinearLayout row;

        VH(LinearLayout v) {
            super(v);
            row = v;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LinearLayout row = new LinearLayout(ctx);
        row.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setOrientation(LinearLayout.VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = dp(12);
        row.setPadding(pad, dp(6), pad, dp(6));
        return new VH(row);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        h.row.removeAllViews();
        Msg m = items.get(position);
        if (m.kind == Msg.USER) {
            h.row.setGravity(Gravity.END);
            h.row.addView(bubble(m.text, true));
        } else if (m.kind == Msg.TYPING) {
            h.row.setGravity(Gravity.START);
            h.row.addView(bubble("…", false));
        } else if (m.kind == Msg.SYS) {
            h.row.setGravity(Gravity.START);
            h.row.addView(softCard(m.text, m.linkText, m.linkUrl));
        } else {
            h.row.setGravity(Gravity.START);
            h.row.addView(answerCard(m));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /* ---------- pieces ---------- */

    private TextView bubble(String text, boolean user) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tv.setTextColor(user ? Color.WHITE : ink());
        tv.setLineSpacing(dp(3), 1f);
        tv.setPadding(dp(14), dp(10), dp(14), dp(10));
        tv.setBackgroundResource(user ? R.drawable.bg_bubble_user : R.drawable.bg_bubble_ai);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = user ? Gravity.END : Gravity.START;
        tv.setLayoutParams(lp);
        tv.setMaxWidth((int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.88));
        return tv;
    }

    private View softCard(String text) {
        return softCard(text, "", "");
    }

    private View softCard(String text, String linkText, String linkUrl) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setBackgroundResource(R.drawable.bg_card);
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tv.setTextColor(ink());
        tv.setLineSpacing(dp(3), 1f);
        box.addView(tv);
        if (!linkText.isEmpty() && !linkUrl.isEmpty()) {
            TextView link = new TextView(ctx);
            link.setText(linkText + " ↗");
            link.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            link.setTypeface(font(true));
            link.setTextColor(ctx.getColor(R.color.green));
            link.setPadding(0, dp(8), 0, 0);
            final String u = linkUrl;
            link.setOnClickListener(v -> open(u));
            box.addView(link);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        box.setLayoutParams(lp);
        return box;
    }

    private View answerCard(Msg m) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackgroundResource(R.drawable.bg_card);

        if (!m.matches.isEmpty()) {
            for (int i = 0; i < m.matches.size(); i++) {
                final Src s = m.matches.get(i);
                LinearLayout one = new LinearLayout(ctx);
                one.setOrientation(LinearLayout.VERTICAL);
                one.setPadding(dp(12), dp(10), dp(12), dp(10));
                one.setBackgroundResource(R.drawable.bg_cond);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(8);
                one.setLayoutParams(lp);
                TextView t = new TextView(ctx);
                t.setText(s.title);
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                t.setTypeface(font(true));
                t.setTextColor(ink());
                one.addView(t);
                if (!TextUtils.isEmpty(s.text)) {
                    TextView sn = new TextView(ctx);
                    sn.setText(s.text);
                    sn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    sn.setTextColor(ink());
                    sn.setPadding(0, dp(4), 0, 0);
                    one.addView(sn);
                }
                TextView lk = new TextView(ctx);
                lk.setText((TextUtils.isEmpty(s.number) ? "" : "\u0641\u062a\u0648\u0649 \u0631\u0642\u0645 " + s.number + " \u00b7 ") + "\u0627\u0642\u0631\u0623 \u0627\u0644\u0641\u062a\u0648\u0649 \u2197");
                lk.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                lk.setTextColor(ctx.getColor(R.color.gold));
                lk.setPadding(0, dp(6), 0, 0);
                one.addView(lk);
                one.setOnClickListener(v -> open(s.url));
                card.addView(one);
            }
            if (!TextUtils.isEmpty(m.notice)) {
                TextView nt = new TextView(ctx);
                nt.setText(m.notice);
                nt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                nt.setTextColor(ctx.getColor(R.color.gold));
                nt.setPadding(0, dp(8), 0, 0);
                card.addView(nt);
            }
            return card;
        }

        // 1) الحكم: الكلمة الكبيرة للخمسة بس
        if (Msg.isBigRuling(m.ruling)) {
            TextView big = new TextView(ctx);
            big.setText(m.ruling.trim());
            big.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
            big.setTypeface(font(true));
            big.setTextColor(ctx.getColor(R.color.green));
            big.setPadding(0, 0, 0, dp(8));
            card.addView(big);
        } else if (!TextUtils.isEmpty(m.ruling)) {
            card.addView(smallHead(ctx.getString(R.string.ruling_head)));
        }

        // 2) الخلاصة
        if (!TextUtils.isEmpty(m.summary)) {
            card.addView(body(m.summary));
        }

        // 3) الشرط
        if (!TextUtils.isEmpty(m.condition)) {
            TextView c = new TextView(ctx);
            c.setText(m.condition);
            c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            c.setTextColor(night ? ctx.getColor(R.color.gold) : ctx.getColor(R.color.green));
            c.setPadding(dp(10), dp(8), dp(10), dp(8));
            c.setBackgroundResource(R.drawable.bg_cond);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            c.setLayoutParams(lp);
            card.addView(c);
        }

        // 4) نص الفتوى كامل
        String full = "";
        for (Src s : m.sources) {
            if (!"tafsir".equals(s.type) && !"video".equals(s.type) && !TextUtils.isEmpty(s.text)) {
                full = s.text;
                break;
            }
        }
        if (!TextUtils.isEmpty(full)) card.addView(body(full));

        // 5) الفيديو
        if (!TextUtils.isEmpty(m.videoUrl)) {
            TextView btn = new TextView(ctx);
            btn.setText("▶  " + ctx.getString(R.string.watch_video));
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            btn.setTextColor(Color.WHITE);
            btn.setTypeface(font(true));
            btn.setGravity(Gravity.CENTER);
            btn.setPadding(dp(12), dp(10), dp(12), dp(10));
            btn.setBackgroundResource(R.drawable.bg_btn);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(10);
            btn.setLayoutParams(lp);
            final String url = m.videoUrl;
            btn.setOnClickListener(v -> open(url));
            card.addView(btn);
        }

        // 6) المصادر
        if (!m.sources.isEmpty()) {
            TextView head = new TextView(ctx);
            head.setText(ctx.getString(R.string.sources));
            head.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            head.setTypeface(font(true));
            head.setTextColor(ink());
            head.setPadding(0, dp(12), 0, dp(4));
            card.addView(head);
            for (Src s : m.sources) {
                LinearLayout one = new LinearLayout(ctx);
                one.setOrientation(LinearLayout.VERTICAL);
                one.setPadding(0, dp(6), 0, dp(6));
                TextView t = new TextView(ctx);
                t.setText(TextUtils.isEmpty(s.title) ? "فتوى" : s.title);
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                t.setTypeface(font(true));
                t.setTextColor(ink());
                one.addView(t);
                String meta = "";
                if (!TextUtils.isEmpty(s.number)) meta += "فتوى رقم " + s.number;
                if (!TextUtils.isEmpty(s.date)) meta += (meta.isEmpty() ? "" : " · ") + s.date;
                if (!meta.isEmpty()) {
                    TextView mt = new TextView(ctx);
                    mt.setText(meta);
                    mt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                    mt.setTextColor(muted());
                    one.addView(mt);
                }
                if (!TextUtils.isEmpty(s.url)) {
                    TextView link = new TextView(ctx);
                    link.setText("افتح المصدر ↗");
                    link.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    link.setTextColor(ctx.getColor(R.color.green));
                    final String u = s.url;
                    link.setOnClickListener(v -> open(u));
                    one.addView(link);
                }
                card.addView(one);
            }
        }

        if (!TextUtils.isEmpty(m.notice)) {
            TextView n = new TextView(ctx);
            n.setText(m.notice);
            n.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            n.setTextColor(muted());
            n.setPadding(0, dp(8), 0, 0);
            card.addView(n);
        }

        return card;
    }

    private TextView smallHead(String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTextColor(muted());
        tv.setPadding(0, 0, 0, dp(4));
        return tv;
    }

    private TextView body(String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tv.setTextColor(ink());
        tv.setLineSpacing(dp(4), 1f);
        tv.setPadding(0, dp(4), 0, dp(4));
        return tv;
    }

    private void open(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    private android.graphics.Typeface font(boolean bold) {
        try {
            android.graphics.Typeface f = ResourcesCompat.getFont(ctx, R.font.cairo);
            if (f != null) return bold ? android.graphics.Typeface.create(f, android.graphics.Typeface.BOLD) : f;
        } catch (Throwable ignored) {
        }
        return bold ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT;
    }

    private int ink() {
        return night ? ctx.getColor(R.color.dark_ink) : ctx.getColor(R.color.ink);
    }

    private int muted() {
        return night ? 0xFF9AA396 : 0xFF6E6A5E;
    }

    private int dp(int v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density);
    }
}
