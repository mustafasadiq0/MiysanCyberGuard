package iq.moc.cyberguard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Spanned;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import iq.moc.cyberguard.engine.ArabicText;
import iq.moc.cyberguard.engine.KnowledgeBase;
import iq.moc.cyberguard.engine.SearchEngine;

public class MainActivity extends Activity {

    // Palette
    private static final int NAVY = 0xFF0B3D5C, NAVY_DARK = 0xFF072A40, AMBER = 0xFFF2A900, BG = 0xFFF2F5F8,
            CARD = 0xFFFFFFFF, TEXT = 0xFF1C2B36, MUTED = 0xFF5B6B78, GREEN = 0xFF1E7F4F, GREEN_BG = 0xFFE3F4EA,
            ORANGE = 0xFF9A5B00, ORANGE_BG = 0xFFFFF1D6, RED = 0xFFB3261E, RED_BG = 0xFFFDE7E5, LINE = 0xFFDCE3EA,
            CHIP_BG = 0xFFE6EEF5;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private KnowledgeBase kb;
    private SearchEngine engine;
    private boolean kbOk = false;
    private SearchEngine.Role role = SearchEngine.Role.EMPLOYEE;
    private float fontScale = 1.0f;
    private SharedPreferences prefs;

    private LinearLayout chat;
    private ScrollView chatScroll;
    private EditText input;
    private View askPage, browsePage, aboutPage;
    private TextView[] navButtons = new TextView[3];
    private TextView roleEmployee, roleSpecialist;
    private LinearLayout chipsRow;
    private LinearLayout browseList;

    // ---------------------------------------------------------------- lifecycle

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ui", MODE_PRIVATE);
        role = "SPECIALIST".equals(prefs.getString("role", "EMPLOYEE")) ? SearchEngine.Role.SPECIALIST : SearchEngine.Role.EMPLOYEE;
        fontScale = prefs.getFloat("font", 1.0f);
        getWindow().setStatusBarColor(NAVY_DARK);

        Integrity.Report rep = Integrity.check(this);
        if (!rep.ok()) { showBlocked(rep); return; }
        try {
            InputStream in = getAssets().open("kb.dat");
            try { kb = KnowledgeBase.load(in); } finally { in.close(); }
            engine = new SearchEngine(kb);
            kbOk = true;
        } catch (Exception e) {
            showBlocked(null);
            return;
        }
        buildUi();
    }

    // ---------------------------------------------------------------- helpers

    private int dp(float v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics())); }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * fontScale);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.25f);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(Gravity.START);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        // OWASP M4: plain text only, never HTML, never auto-linked
        t.setAutoLinkMask(0);
        t.setLinksClickable(false);
        return t;
    }

    private GradientDrawable round(int fill, float radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private TextView chip(final String label, final Runnable onClick, boolean strong) {
        TextView c = text(label, 14, strong ? Color.WHITE : NAVY, false);
        c.setBackground(round(strong ? NAVY : CHIP_BG, 18, 0));
        c.setPadding(dp(14), dp(8), dp(14), dp(8));
        c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
        return c;
    }

    // ---------------------------------------------------------------- screens

    private void showBlocked(Integrity.Report rep) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(BG);
        box.setPadding(dp(28), dp(28), dp(28), dp(28));
        TextView t = text("تعذّر تشغيل التطبيق بأمان", 22, RED, true);
        t.setGravity(Gravity.CENTER);
        String why = rep == null
                ? "فشل التحقق من سلامة محتوى الوثيقة داخل التطبيق. قد يكون التطبيق تالفاً أو معدّلاً."
                : (!rep.signatureOk
                    ? "هذه النسخة غير موقّعة بالتوقيع الرسمي للتطبيق، ما يعني أنها قد تكون معدّلة وتحتوي سياسات غير صحيحة."
                    : "هذه نسخة تطوير غير مخصصة للاستخدام.");
        TextView d = text(why + "\n\nيرجى تثبيت النسخة الرسمية من وحدة الذكاء الاصطناعي والبحث والتطوير / قسم الحاسبة وتقنية المعلومات.", 16, TEXT, false);
        d.setGravity(Gravity.CENTER);
        d.setPadding(0, dp(16), 0, 0);
        box.addView(t); box.addView(d);
        setContentView(box);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(BG);
        root.setFilterTouchesWhenObscured(true); // anti-tapjacking

        root.addView(header());

        FrameLayout pages = new FrameLayout(this);
        askPage = buildAskPage();
        browsePage = buildBrowsePage();
        aboutPage = buildAboutPage();
        pages.addView(askPage);
        pages.addView(browsePage);
        pages.addView(aboutPage);
        root.addView(pages, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        root.addView(bottomNav());
        setContentView(root);
        selectPage(0);
        welcome();
    }

    private View header() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setBackgroundColor(NAVY);
        h.setPadding(dp(16), dp(12), dp(16), dp(10));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        top.addView(logo, lp(dp(40), dp(40)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, dp(10), 0);
        titles.addView(text("حارس ميسان السيبراني", 19, Color.WHITE, true));
        titles.addView(text("مساعدك في سياسات أمن المعلومات ومشاركة البيانات", 12.5f, 0xFFB9D3E6, false));
        top.addView(titles, new LinearLayout.LayoutParams(0, WRAP, 1f));
        h.addView(top);

        // role switch
        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(round(NAVY_DARK, 20, 0));
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        roleEmployee = text("👤 موظف", 13.5f, Color.WHITE, true);
        roleSpecialist = text("🛡️ مختص سيبراني", 13.5f, Color.WHITE, true);
        for (TextView t : new TextView[]{roleEmployee, roleSpecialist}) { t.setGravity(Gravity.CENTER); t.setPadding(dp(8), dp(7), dp(8), dp(7)); }
        roleEmployee.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setRole(SearchEngine.Role.EMPLOYEE, true); } });
        roleSpecialist.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setRole(SearchEngine.Role.SPECIALIST, true); } });
        seg.addView(roleEmployee, new LinearLayout.LayoutParams(0, WRAP, 1f));
        seg.addView(roleSpecialist, new LinearLayout.LayoutParams(0, WRAP, 1f));
        LinearLayout.LayoutParams sp = lp(MATCH, WRAP);
        sp.topMargin = dp(10);
        h.addView(seg, sp);
        paintRole();
        return h;
    }

    private void paintRole() {
        boolean emp = role == SearchEngine.Role.EMPLOYEE;
        roleEmployee.setBackground(emp ? round(AMBER, 17, 0) : null);
        roleEmployee.setTextColor(emp ? NAVY_DARK : 0xFFB9D3E6);
        roleSpecialist.setBackground(!emp ? round(AMBER, 17, 0) : null);
        roleSpecialist.setTextColor(!emp ? NAVY_DARK : 0xFFB9D3E6);
    }

    private void setRole(SearchEngine.Role r, boolean announce) {
        if (r == role) return;
        role = r;
        prefs.edit().putString("role", r.name()).apply();
        paintRole();
        refreshChips();
        if (announce) Toast.makeText(this, r == SearchEngine.Role.EMPLOYEE
                ? "وضع الموظف: الأولوية للسياسات العامة لكل الموظفين"
                : "وضع المختص: الأولوية لواجبات مدير النظام ومدير أمن المعلومات والمؤسسة", Toast.LENGTH_SHORT).show();
    }

    private View bottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(CARD);
        nav.setElevation(dp(8));
        String[] labels = {"💬\nاسأل", "📚\nتصفّح الوثيقة", "ℹ️\nحول التطبيق"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView b = text(labels[i], 12.5f, MUTED, true);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, dp(8), 0, dp(8));
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { selectPage(idx); } });
            navButtons[i] = b;
            nav.addView(b, new LinearLayout.LayoutParams(0, WRAP, 1f));
        }
        return nav;
    }

    private void selectPage(int i) {
        askPage.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
        browsePage.setVisibility(i == 1 ? View.VISIBLE : View.GONE);
        aboutPage.setVisibility(i == 2 ? View.VISIBLE : View.GONE);
        for (int k = 0; k < 3; k++) navButtons[k].setTextColor(k == i ? NAVY : MUTED);
        hideKeyboard();
    }

    private void hideKeyboard() {
        if (input == null) return;
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null) im.hideSoftInputFromWindow(input.getWindowToken(), 0);
    }

    // ---------------------------------------------------------------- ask page

    private View buildAskPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        chatScroll = new ScrollView(this);
        chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);
        chat.setPadding(dp(12), dp(12), dp(12), dp(12));
        chatScroll.addView(chat);
        page.addView(chatScroll, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setPadding(dp(8), dp(6), dp(8), dp(6));
        hs.addView(chipsRow);
        page.addView(hs, lp(MATCH, WRAP));
        refreshChips();

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(CARD);
        bar.setPadding(dp(10), dp(8), dp(10), dp(8));
        input = new EditText(this);
        input.setHint("اكتب سؤالك هنا…");
        input.setHintTextColor(0xFF8B9AA6);
        input.setTextColor(TEXT);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * fontScale);
        input.setTextDirection(View.TEXT_DIRECTION_RTL);
        input.setBackground(round(BG, 22, LINE));
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        input.setMaxLines(3);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        // OWASP M4: bound length and drop control characters at the source
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(ArabicText.MAX_QUERY_CHARS), new InputFilter() {
            public CharSequence filter(CharSequence src, int start, int end, Spanned dst, int ds, int de) {
                StringBuilder sb = null;
                for (int i = start; i < end; i++) {
                    char c = src.charAt(i);
                    if (Character.isISOControl(c)) { if (sb == null) { sb = new StringBuilder(src.subSequence(start, i)); } }
                    else if (sb != null) sb.append(c);
                }
                return sb;
            }
        }});
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent e) {
                if (actionId == EditorInfo.IME_ACTION_SEND || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN)) { send(); return true; }
                return false;
            }
        });
        bar.addView(input, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView sendBtn = text("إرسال", 15, NAVY_DARK, true);
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setBackground(round(AMBER, 22, 0));
        sendBtn.setPadding(dp(18), dp(11), dp(18), dp(11));
        sendBtn.setContentDescription("إرسال السؤال");
        sendBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { send(); } });
        LinearLayout.LayoutParams bp = lp(WRAP, WRAP);
        bp.setMarginStart(dp(8));
        bar.addView(sendBtn, bp);
        page.addView(bar, lp(MATCH, WRAP));
        return page;
    }

    private String[] examplesForRole() { return role == SearchEngine.Role.EMPLOYEE ? Examples.EMPLOYEE : Examples.SPECIALIST; }

    private void refreshChips() {
        if (chipsRow == null) return;
        chipsRow.removeAllViews();
        TextView more = chip("💡 أمثلة", new Runnable() { public void run() { showExamplesDialog(); } }, true);
        addChip(chipsRow, more);
        String[] ex = examplesForRole();
        for (int i = 0; i < 6 && i < ex.length; i++) {
            final String q = ex[i];
            addChip(chipsRow, chip(q, new Runnable() { public void run() { ask(q); } }, false));
        }
    }

    private void addChip(LinearLayout row, View c) {
        LinearLayout.LayoutParams p = lp(WRAP, WRAP);
        p.setMarginEnd(dp(6));
        row.addView(c, p);
    }

    private void showExamplesDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(18), dp(8), dp(18), dp(8));
        sv.addView(box);
        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle("أمثلة على أسئلة يمكنك طرحها").setView(sv)
                .setNegativeButton("إغلاق", null).create();
        addExampleSection(box, "👤 لكل الموظفين", Examples.EMPLOYEE, dlg);
        addExampleSection(box, "🛡️ لمختصي الأمن السيبراني وتقنية المعلومات", Examples.SPECIALIST, dlg);
        TextView tip = text("تستطيع الكتابة بالفصحى أو باللهجة العراقية، مثل: «اكدر استخدم فلاشة بالدائرة؟»", 13, MUTED, false);
        tip.setPadding(0, dp(12), 0, dp(6));
        box.addView(tip);
        dlg.show();
    }

    private void addExampleSection(LinearLayout box, String title, String[] qs, final AlertDialog dlg) {
        TextView h = text(title, 15, NAVY, true);
        h.setPadding(0, dp(12), 0, dp(6));
        box.addView(h);
        for (final String q : qs) {
            TextView t = text("• " + q, 15, TEXT, false);
            t.setPadding(dp(4), dp(9), dp(4), dp(9));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dlg.dismiss(); selectPage(0); ask(q); } });
            box.addView(t);
            View line = new View(this);
            line.setBackgroundColor(LINE);
            box.addView(line, lp(MATCH, dp(1)));
        }
    }

    private void welcome() {
        LinearLayout card = card();
        card.addView(text("أهلاً بك 👋", 18, NAVY, true));
        TextView body = text("أنا «حارس ميسان السيبراني»، أجيبك عن أسئلتك حول أمن المعلومات في الشركة اعتماداً على «وثيقة السياسات والمعايير لأمن المعلومات ومشاركة البيانات» فقط.\n\n"
                + "• اسأل بلغتك الطبيعية، بالفصحى أو العامية.\n"
                + "• كل إجابة تأتيك بنصّها من الوثيقة مع رقم السياسة والصفحة.\n"
                + "• إذا لم أجد الجواب في الوثيقة سأخبرك بذلك صراحة.\n"
                + "• أعمل دون إنترنت ولا أحفظ أسئلتك.", 15, TEXT, false);
        body.setPadding(0, dp(6), 0, dp(10));
        card.addView(body);
        card.addView(text("جرّب أحد هذه الأسئلة:", 14, MUTED, true));
        String[] ex = examplesForRole();
        for (int i = 0; i < 4 && i < ex.length; i++) {
            final String q = ex[i];
            TextView t = chip(q, new Runnable() { public void run() { ask(q); } }, false);
            LinearLayout.LayoutParams p = lp(WRAP, WRAP);
            p.topMargin = dp(6);
            card.addView(t, p);
        }
        TextView more = text("عرض كل الأمثلة ›", 14, NAVY, true);
        more.setPadding(0, dp(10), 0, 0);
        more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showExamplesDialog(); } });
        card.addView(more);
        addToChat(card, false);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(CARD, 16, LINE));
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        return c;
    }

    private void addToChat(View v, boolean user) {
        LinearLayout.LayoutParams p = lp(user ? WRAP : MATCH, WRAP);
        p.topMargin = dp(8);
        p.gravity = user ? Gravity.START : Gravity.CENTER_HORIZONTAL;
        if (user) p.setMarginEnd(dp(40));
        chat.addView(v, p);
        ui.post(new Runnable() { public void run() { chatScroll.smoothScrollTo(0, chat.getBottom()); } });
    }

    private void send() {
        String q = input.getText().toString().trim();
        if (q.length() == 0) { Toast.makeText(this, "اكتب سؤالك أولاً", Toast.LENGTH_SHORT).show(); return; }
        input.setText("");
        ask(q);
    }

    private void ask(final String rawQ) {
        hideKeyboard();
        final String q = sanitize(rawQ);
        if (q.length() == 0) return;
        TextView u = text(q, 15.5f, Color.WHITE, false);
        u.setBackground(round(NAVY, 18, 0));
        u.setPadding(dp(14), dp(10), dp(14), dp(10));
        u.setTextIsSelectable(true);
        addToChat(u, true);

        final TextView typing = text("🔎 أبحث في الوثيقة…", 14, MUTED, false);
        typing.setPadding(dp(6), dp(6), dp(6), dp(6));
        addToChat(typing, false);
        final SearchEngine.Role r = role;
        new Thread(new Runnable() {
            public void run() {
                final SearchEngine.Result res = engine.search(q, r, 3);
                ui.postDelayed(new Runnable() {
                    public void run() {
                        chat.removeView(typing);
                        showResult(q, res);
                    }
                }, 350);
            }
        }).start();
    }

    private static String sanitize(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length() && sb.length() < ArabicText.MAX_QUERY_CHARS; i++) {
            char c = s.charAt(i);
            if (!Character.isISOControl(c)) sb.append(c);
        }
        return sb.toString().trim();
    }

    private void showResult(String q, SearchEngine.Result res) {
        if (res.hits.isEmpty() || res.outOfScope) { showNotFound(res); return; }
        SearchEngine.Hit top = res.hits.get(0);
        showAnswer(top.unit, top.keyLines, res.confident, true);
        // other passages
        if (res.hits.size() > 1) {
            LinearLayout more = card();
            more.addView(text("مواضع أخرى ذات صلة في الوثيقة:", 14, MUTED, true));
            for (int i = 1; i < res.hits.size(); i++) {
                final SearchEngine.Hit h = res.hits.get(i);
                TextView t = text("📄 " + h.unit.title + "\n" + h.unit.policy + " • صفحة " + h.unit.page, 14, NAVY, false);
                t.setPadding(0, dp(8), 0, dp(8));
                t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showAnswer(h.unit, h.keyLines, true, false); } });
                more.addView(t);
            }
            addToChat(more, false);
        }
        // follow-up suggestions
        Set<String> seen = new HashSet<String>();
        seen.add(ArabicText.normalize(q).trim());
        List<String> sug = new ArrayList<String>();
        for (SearchEngine.Hit h : res.hits) {
            for (String s : h.unit.questions) {
                String n = ArabicText.normalize(s).trim();
                if (seen.add(n) && sug.size() < 3) sug.add(s);
            }
        }
        if (!sug.isEmpty()) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(text("أسئلة قد تهمّك:", 13, MUTED, true));
            for (final String s : sug) {
                LinearLayout.LayoutParams p = lp(WRAP, WRAP);
                p.topMargin = dp(5);
                box.addView(chip(s, new Runnable() { public void run() { ask(s); } }, false), p);
            }
            addToChat(box, false);
        }
    }

    private void showAnswer(final KnowledgeBase.Unit u, List<String> keyLines, boolean confident, boolean fromQuestion) {
        LinearLayout c = card();
        TextView badge = text(confident ? "✅ الإجابة من الوثيقة" : "🔎 أقرب ما وجدته في الوثيقة (تحقّق من مطابقته لسؤالك)", 12.5f, confident ? GREEN : ORANGE, true);
        badge.setBackground(round(confident ? GREEN_BG : ORANGE_BG, 12, 0));
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        c.addView(badge, lp(WRAP, WRAP));
        TextView title = text(u.title, 16.5f, NAVY, true);
        title.setPadding(0, dp(8), 0, dp(4));
        c.addView(title);

        final LinearLayout keyBox = new LinearLayout(this);
        keyBox.setOrientation(LinearLayout.VERTICAL);
        String lastHead = null;
        for (String raw : keyLines) {
            String line = raw;
            int sep = raw.indexOf(SearchEngine.CONTEXT_SEP);
            String head = null;
            if (sep >= 0) {
                head = raw.substring(0, sep);
                line = raw.substring(sep + SearchEngine.CONTEXT_SEP.length());
                if (head.equals(lastHead)) head = null; else lastHead = head;
            }
            if (head != null) {
                boolean forbidden = head.contains("ممنوع") || head.contains("الممنوعه");
                boolean allowed = head.contains("المقبول");
                TextView h = text((forbidden ? "⛔ " : allowed ? "✅ " : "▸ ") + head, 13, forbidden ? RED : allowed ? GREEN : NAVY, true);
                LinearLayout.LayoutParams hp = lp(WRAP, WRAP);
                hp.topMargin = dp(8);
                keyBox.addView(h, hp);
            }
            TextView t = text(line, 15.5f, TEXT, false);
            t.setTextIsSelectable(true);
            t.setPadding(dp(10), dp(6), dp(4), dp(6));
            t.setBackground(sideBar());
            LinearLayout.LayoutParams p = lp(MATCH, WRAP);
            p.topMargin = dp(4);
            keyBox.addView(t, p);
        }
        c.addView(keyBox);

        final TextView full = text(u.text, 15, TEXT, false);
        full.setTextIsSelectable(true);
        full.setVisibility(View.GONE);
        full.setPadding(0, dp(8), 0, 0);
        c.addView(full);

        TextView src = text("📄 المصدر: " + u.chapter + " — " + u.policy + " — صفحة " + u.page, 12.5f, MUTED, false);
        src.setPadding(0, dp(10), 0, dp(6));
        c.addView(src);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        final TextView toggle = chip("📖 النص الكامل للبند", null, false);
        toggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean show = full.getVisibility() != View.VISIBLE;
                full.setVisibility(show ? View.VISIBLE : View.GONE);
                keyBox.setVisibility(show ? View.GONE : View.VISIBLE);
                toggle.setText(show ? "📌 الخلاصة فقط" : "📖 النص الكامل للبند");
            }
        });
        addChip(actions, toggle);
        addChip(actions, chip("📋 نسخ", new Runnable() { public void run() { copy(u); } }, false));
        c.addView(actions);
        addToChat(c, false);
    }

    private GradientDrawable sideBar() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFFF6F9FC);
        g.setCornerRadius(dp(8));
        g.setStroke(dp(1), 0xFFE1E9F0);
        return g;
    }

    private void showNotFound(SearchEngine.Result res) {
        LinearLayout c = card();
        TextView badge = text("ℹ️ لم أجد الإجابة في الوثيقة", 13, RED, true);
        badge.setBackground(round(RED_BG, 12, 0));
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        c.addView(badge, lp(WRAP, WRAP));
        TextView body = text("لا يحتوي نص الوثيقة على ما يجيب عن هذا السؤال، ولن أجيب من خارجها.\n"
                + "الوثيقة تغطي: كلمات المرور، البريد الإلكتروني، الإنترنت والاستخدام المقبول، الأجهزة والفلاشات، الزوار والأمن المادي، تصنيف المعلومات وإتلافها، النسخ الاحتياطي، الشبكات والخوادم، التشفير، الحوادث الأمنية، التدقيق، التعاقد الخارجي، ومشاركة البيانات الحكومية.\n\n"
                + "جرّب إعادة صياغة سؤالك، أو اختر سؤالاً من الأمثلة. للأسئلة غير المغطاة راجع مدير أمن المعلومات في الشركة.", 14.5f, TEXT, false);
        body.setPadding(0, dp(8), 0, dp(8));
        c.addView(body);
        if (!res.hits.isEmpty() && !res.outOfScope) { /* unreachable, kept for clarity */ }
        String[] ex = examplesForRole();
        for (int i = 0; i < 3; i++) {
            final String q = ex[(int) (Math.random() * ex.length)];
            LinearLayout.LayoutParams p = lp(WRAP, WRAP);
            p.topMargin = dp(5);
            c.addView(chip(q, new Runnable() { public void run() { ask(q); } }, false), p);
        }
        addToChat(c, false);
    }

    private void copy(KnowledgeBase.Unit u) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) return;
        String s = u.title + "\n\n" + u.text + "\n\nالمصدر: وثيقة السياسات والمعايير لأمن المعلومات ومشاركة البيانات (الإصدار 0.9.2، نيسان 2020) — " + u.policy + " — صفحة " + u.page;
        cm.setPrimaryClip(ClipData.newPlainText("حارس ميسان السيبراني", s));
        Toast.makeText(this, "تم النسخ مع ذكر المصدر", Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- browse page

    private View buildBrowsePage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        final EditText filter = new EditText(this);
        filter.setHint("🔍 ابحث في عناوين البنود…");
        filter.setTextDirection(View.TEXT_DIRECTION_RTL);
        filter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * fontScale);
        filter.setBackground(round(CARD, 22, LINE));
        filter.setPadding(dp(16), dp(10), dp(16), dp(10));
        filter.setSingleLine(true);
        filter.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        LinearLayout.LayoutParams fp = lp(MATCH, WRAP);
        fp.setMargins(dp(12), dp(10), dp(12), dp(4));
        page.addView(filter, fp);
        ScrollView sv = new ScrollView(this);
        browseList = new LinearLayout(this);
        browseList.setOrientation(LinearLayout.VERTICAL);
        browseList.setPadding(dp(12), dp(4), dp(12), dp(12));
        sv.addView(browseList);
        page.addView(sv, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        fillBrowse("");
        filter.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) { fillBrowse(s.toString()); }
        });
        return page;
    }

    private void fillBrowse(String f) {
        browseList.removeAllViews();
        String nf = ArabicText.normalize(f).trim();
        Map<String, List<KnowledgeBase.Unit>> byChapter = new LinkedHashMap<String, List<KnowledgeBase.Unit>>();
        for (KnowledgeBase.Unit u : kb.units()) {
            if (nf.length() > 0 && !ArabicText.normalize(u.title + " " + u.policy + " " + u.keywords).contains(nf)) continue;
            List<KnowledgeBase.Unit> l = byChapter.get(u.chapter);
            if (l == null) { l = new ArrayList<KnowledgeBase.Unit>(); byChapter.put(u.chapter, l); }
            l.add(u);
        }
        if (byChapter.isEmpty()) {
            browseList.addView(text("لا توجد بنود مطابقة.", 14, MUTED, false));
            return;
        }
        for (Map.Entry<String, List<KnowledgeBase.Unit>> e : byChapter.entrySet()) {
            TextView h = text(e.getKey(), 15.5f, NAVY, true);
            h.setPadding(dp(4), dp(14), dp(4), dp(6));
            browseList.addView(h);
            LinearLayout c = card();
            c.setPadding(dp(12), dp(4), dp(12), dp(4));
            boolean first = true;
            for (final KnowledgeBase.Unit u : e.getValue()) {
                if (!first) { View line = new View(this); line.setBackgroundColor(LINE); c.addView(line, lp(MATCH, dp(1))); }
                first = false;
                TextView t = text(u.title, 14.5f, TEXT, false);
                t.setPadding(0, dp(10), 0, dp(2));
                TextView sub = text(u.policy + " • صفحة " + u.page, 12, MUTED, false);
                sub.setPadding(0, 0, 0, dp(10));
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.addView(t); row.addView(sub);
                row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openUnit(u); } });
                c.addView(row);
            }
            browseList.addView(c);
        }
    }

    private void openUnit(final KnowledgeBase.Unit u) {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));
        box.addView(text(u.chapter + "\n" + u.policy + " • صفحة " + u.page, 12.5f, MUTED, false));
        TextView body = text(u.text, 15.5f, TEXT, false);
        body.setTextIsSelectable(true);
        body.setPadding(0, dp(10), 0, 0);
        box.addView(body);
        sv.addView(box);
        new AlertDialog.Builder(this).setTitle(u.title).setView(sv)
                .setPositiveButton("نسخ", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { copy(u); }
                })
                .setNegativeButton("إغلاق", null).show();
    }

    // ---------------------------------------------------------------- about page

    private View buildAboutPage() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(16));
        sv.addView(box);

        LinearLayout c1 = card();
        c1.addView(text("حارس ميسان السيبراني", 18, NAVY, true));
        c1.addView(text("الإصدار " + versionName() + "\nمساعد إرشادي لموظفي شركة نفط ميسان ومختصي الأمن السيبراني فيها، يجيب من نص الوثيقة فقط.", 14.5f, TEXT, false));
        addAbout(box, c1);

        LinearLayout c2 = card();
        c2.addView(text("📘 مصدر المعرفة", 16, NAVY, true));
        c2.addView(text("وثيقة السياسات والمعايير لأمن المعلومات ومشاركة البيانات — الإصدار 0.9.2، نيسان 2020، المعدّة من اللجنة الفرعية المنبثقة عن لجنة تنسيق وإدارة النشاط الحكومي باتجاه إنشاء الحكومة الإلكترونية.\n"
                + "يضم التطبيق " + kb.units().size() + " بنداً تغطي فصول الوثيقة الأحد عشر وسياساتها السبع والعشرين وتعاريفها. النسخة المحدثة الرسمية للوثيقة على الموقع www.egov.iq.", 14, TEXT, false));
        addAbout(box, c2);

        LinearLayout c3 = card();
        c3.addView(text("⚙️ كيف يعمل؟", 16, NAVY, true));
        c3.addView(text("يحلّل التطبيق سؤالك بالعربية (فصحى أو عامية)، ويقارنه ببنود الوثيقة ومصطلحاتها، ثم يعرض لك أنسب البنود بنصّها الحرفي مع رقم السياسة والصفحة.\n"
                + "لا يؤلّف التطبيق إجابات ولا يستخدم الذكاء الاصطناعي التوليدي، لذلك لا يمكنه أن يخترع معلومة غير موجودة في الوثيقة.\n"
                + "• «الإجابة من الوثيقة»: البند يطابق سؤالك بدرجة عالية.\n"
                + "• «أقرب ما وجدته»: تطابق جزئي، فتحقّق من النص.\n"
                + "• «لم أجد الإجابة»: السؤال خارج نطاق الوثيقة.", 14, TEXT, false));
        addAbout(box, c3);

        Integrity.Report rep = Integrity.check(this);
        LinearLayout c4 = card();
        c4.addView(text("🔒 الأمان والخصوصية", 16, NAVY, true));
        c4.addView(text((rep.signatureOk ? "✅" : "⚠️") + " التطبيق موقّع بالتوقيع الرسمي ويتحقق من توقيعه عند كل تشغيل.\n"
                + (kbOk ? "✅" : "⚠️") + " محتوى الوثيقة داخل التطبيق سليم (بصمة SHA-256 مطابقة).\n"
                + "✅ لا يطلب التطبيق أي صلاحية، ولا يملك صلاحية الإنترنت أصلاً، فلا يمكنه إرسال أي بيانات.\n"
                + "✅ لا يحفظ أسئلتك؛ المحادثة تُمحى عند إغلاق التطبيق.\n"
                + "✅ لا مكتبات خارجية، ولا تتبّع ولا إعلانات، والنسخ الاحتياطي السحابي معطّل.\n"
                + "✅ صُمّم وفق متطلبات OWASP Mobile Top 10.", 14, TEXT, false));
        addAbout(box, c4);

        LinearLayout c5 = card();
        c5.addView(text("🔠 حجم الخط", 16, NAVY, true));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final float[] sizes = {0.9f, 1.0f, 1.15f, 1.3f};
        String[] names = {"صغير", "عادي", "كبير", "كبير جداً"};
        for (int i = 0; i < sizes.length; i++) {
            final float s = sizes[i];
            TextView b = chip(names[i], new Runnable() { public void run() { setFont(s); } }, Math.abs(fontScale - s) < 0.01f);
            LinearLayout.LayoutParams p = lp(WRAP, WRAP);
            p.setMarginEnd(dp(6)); p.topMargin = dp(8);
            row.addView(b, p);
        }
        c5.addView(row);
        addAbout(box, c5);

        LinearLayout c6 = card();
        c6.addView(text("⚖️ تنبيه", 16, NAVY, true));
        c6.addView(text("هذا التطبيق أداة إرشادية للتوعية ولا يغني عن النص الرسمي للوثيقة ولا عن التعليمات الداخلية للشركة. عند أي تعارض يُعتمد النص الرسمي وتوجيهات مدير أمن المعلومات.\n\n"
                + "إعداد: وحدة الذكاء الاصطناعي والبحث والتطوير — قسم الحاسبة وتقنية المعلومات، شركة نفط ميسان.", 14, TEXT, false));
        addAbout(box, c6);
        return sv;
    }

    private void addAbout(LinearLayout box, View v) {
        LinearLayout.LayoutParams p = lp(MATCH, WRAP);
        p.topMargin = dp(10);
        box.addView(v, p);
    }

    private void setFont(float s) {
        fontScale = s;
        prefs.edit().putFloat("font", s).apply();
        recreate();
    }

    private String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return ""; }
    }
}
