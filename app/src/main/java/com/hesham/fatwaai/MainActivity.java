package com.hesham.fatwaai;

import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import com.google.android.material.snackbar.Snackbar;

import androidx.core.content.ContextCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;

/** Native chat screen. No WebView: every control is a real Android view. */
public class MainActivity extends AppCompatActivity {

    private static final String CHANNEL = "https://www.youtube.com/@ftawamostafaaladwy";
    private static final String DEV_CHANNEL = "https://www.youtube.com/@heshamtech";
    private static final String CONTACT = "https://heshamman17-oss.github.io/store/contact.html";

    private RecyclerView list;
    private ChatAdapter adapter;
    private EditText input;
    private LinearLayout welcome;
    private boolean busy = false;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private String lastQuestion = "";
    private boolean night = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        buildUi();
        Api.refreshEndpoint(this);
        checkUpdates();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildUi() {
        int bg = getColor(night ? R.color.dark_bg : R.color.cream);
        int ink = getColor(night ? R.color.dark_ink : R.color.ink);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        // ---- header ----
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView title = new TextView(this);
        title.setText(getString(R.string.app_name));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ink);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(tlp);
        head.addView(title);

        ImageButton more = new ImageButton(this);
        more.setImageDrawable(ContextCompat.getDrawable(this, android.R.drawable.ic_menu_more));
        more.setBackgroundColor(Color.TRANSPARENT);
        more.setContentDescription("المزيد");
        more.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        more.setOnClickListener(this::showMenu);
        head.addView(more);

        ImageButton fresh = new ImageButton(this);
        fresh.setImageDrawable(ContextCompat.getDrawable(this, android.R.drawable.ic_menu_add));
        fresh.setBackgroundColor(Color.TRANSPARENT);
        fresh.setContentDescription(getString(R.string.new_chat));
        fresh.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        fresh.setOnClickListener(v -> startNewChat());
        head.addView(fresh);

        root.addView(head);

        // ---- list ----
        list = new RecyclerView(this);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        list.setLayoutParams(llp);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChatAdapter(this, night);
        list.setAdapter(adapter);
        root.addView(list);

        // ---- welcome ----
        welcome = new LinearLayout(this);
        welcome.setOrientation(LinearLayout.VERTICAL);
        welcome.setPadding(dp(24), dp(40), dp(24), dp(10));
        TextView wt = new TextView(this);
        wt.setText(getString(R.string.welcome_title));
        wt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        wt.setTypeface(Typeface.DEFAULT_BOLD);
        wt.setTextColor(ink);
        wt.setGravity(Gravity.CENTER);
        welcome.addView(wt);
        TextView wb = new TextView(this);
        wb.setText(getString(R.string.welcome_body));
        wb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        wb.setTextColor(ink);
        wb.setGravity(Gravity.CENTER);
        wb.setPadding(0, dp(10), 0, 0);
        welcome.addView(wb);
        root.addView(welcome);

        // ---- input ----
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(10), dp(8), dp(10), dp(10));

        input = new EditText(this);
        input.setHint(getString(R.string.input_hint));
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        input.setTextColor(ink);
        input.setHintTextColor(night ? 0xFF8A9386 : 0xFF8C8878);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        input.setMaxLines(5);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                send();
                return true;
            }
            return false;
        });
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.rightMargin = dp(8);
        input.setLayoutParams(ilp);
        bar.addView(input);

        ImageButton sendBtn = new ImageButton(this);
        sendBtn.setImageDrawable(ContextCompat.getDrawable(this, android.R.drawable.ic_menu_send));
        sendBtn.setBackgroundResource(R.drawable.bg_btn);
        sendBtn.setContentDescription(getString(R.string.send));
        sendBtn.setOnClickListener(v -> send());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(48), dp(48));
        sendBtn.setLayoutParams(slp);
        bar.addView(sendBtn);

        root.addView(bar);
        setContentView(root);
    }

    private void showMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor, Gravity.END);
        pm.getMenu().add(getString(R.string.menu_channel));
        pm.getMenu().add(getString(R.string.menu_dev));
        pm.getMenu().add(getString(R.string.dev_line));
        pm.setOnMenuItemClickListener(item -> {
            String t = String.valueOf(item.getTitle());
            if (t.equals(getString(R.string.menu_channel))) open(CHANNEL);
            else if (t.equals(getString(R.string.menu_dev))) open(DEV_CHANNEL);
            else open(CONTACT);
            return true;
        });
        pm.show();
    }

    private void open(String url) {
        try {
            Uri u = Uri.parse(url);
            String sch = u.getScheme() == null ? "" : u.getScheme().toLowerCase();
            if (!sch.equals("https") && !sch.equals("http")) return;
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, u));
        } catch (Throwable ignored) {
        }
    }

    private void checkUpdates() {
        UpdateManager.check(this, (version, apkUrl) -> runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            Snackbar.make(list, "فيه نسخة أحدث (" + version + ")", Snackbar.LENGTH_INDEFINITE)
                    .setAction("تحميل", v -> open(apkUrl))
                    .show();
        }));
    }

    private void startNewChat() {
        adapter.clear();
        welcome.setVisibility(View.VISIBLE);
    }

    private void send() {
        if (busy) return;
        final String q = input.getText().toString().trim();
        if (q.length() < 2) return;
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        input.setText("");
        welcome.setVisibility(View.GONE);
        adapter.add(new Msg(Msg.USER, q));
        adapter.add(new Msg(Msg.TYPING, "…"));
        scrollBottom();
        busy = true;

        lastQuestion = q;
        io.execute(() -> {
            Msg reply;
            boolean failed = false;
            try {
                JSONObject res = Api.ask(getApplicationContext(), q);
                if (!res.has("q")) res.put("q", q);
                reply = Api.toMsg(res);
            } catch (Exception e) {
                failed = true;
                reply = new Msg(Msg.SYS, "النت عندك واقع شكله كده — جرّب تاني بعد شوية.");
            }
            final Msg out = reply;
            final boolean bad = failed;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.removeLast();
                adapter.add(out);
                busy = false;
                scrollBottom();
                if (bad) {
                    Snackbar.make(list, "مفيش اتصال", Snackbar.LENGTH_LONG)
                            .setAction("إعادة المحاولة", v -> retry())
                            .show();
                }
            });
        });
    }

    private void retry() {
        if (busy || lastQuestion.isEmpty()) return;
        input.setText(lastQuestion);
        adapter.removeLast();
        send();
    }

    @Override
    public void onBackPressed() {
        if (input != null && input.isFocused()) {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
            input.clearFocus();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean n = (newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (n != night) {
            night = n;
            java.util.List<Msg> keep = adapter.items();
            buildUi();
            for (Msg m : keep) adapter.add(m);
            if (!keep.isEmpty()) welcome.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdownNow();
    }

    private void scrollBottom() {
        list.post(() -> list.scrollToPosition(adapter.getItemCount() - 1));
    }
}
