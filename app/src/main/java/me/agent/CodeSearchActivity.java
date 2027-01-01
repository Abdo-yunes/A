package me.agent;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CodeSearchActivity extends Activity {
  private EditText queryInput;
  private LinearLayout results;
  private TextView status;
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private static final int BG = Color.rgb(7,19,41);
  private static final int CARD = Color.rgb(16,31,59);

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow().setStatusBarColor(BG);
    getWindow().setNavigationBarColor(BG);
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(BG);
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(dp(18),dp(20),dp(18),dp(24));
    TextView title = label("البحث عن الأكواد والمكتبات",24,Color.WHITE,true);
    page.addView(title);
    TextView desc = label("ابحث في مقتطفات أكواد عامة مفهرسة من GitHub عبر grep.app. النتائج للاستكشاف والمراجعة وليست أمراً بالتنفيذ.",13,0xFFB7C9E2,false);
    desc.setPadding(0,dp(8),0,dp(14));
    page.addView(desc);
    queryInput = new EditText(this);
    queryInput.setSingleLine(true);
    queryInput.setTextColor(Color.WHITE);
    queryInput.setHintTextColor(0xFF91A5C4);
    queryInput.setHint("مثال: Android accessibility service");
    queryInput.setTextSize(15);
    queryInput.setPadding(dp(14),dp(12),dp(14),dp(12));
    queryInput.setBackgroundColor(CARD);
    page.addView(queryInput,new LinearLayout.LayoutParams(-1,dp(54)));
    Button search = button("بحث في الأكواد");
    page.addView(search,paramsTop(10));
    search.setOnClickListener(v -> search());
    status = label("اكتب اسم مكتبة أو دالة أو جزءاً من الكود.",14,0xFFB7C9E2,false);
    status.setPadding(0,dp(14),0,dp(10));
    page.addView(status);
    results = new LinearLayout(this);
    results.setOrientation(LinearLayout.VERTICAL);
    page.addView(results);
    scroll.addView(page);
    setContentView(scroll);
    String initial = getIntent().getStringExtra("query");
    if (initial != null && !initial.trim().isEmpty()) {
      queryInput.setText(initial);
      queryInput.setSelection(queryInput.length());
      queryInput.postDelayed(this::search,250);
    }
  }

  private void search() {
    String q = queryInput.getText().toString().trim();
    if (q.isEmpty()) { status.setText("اكتب عبارة البحث أولاً."); return; }
    results.removeAllViews();
    status.setText("جارٍ البحث في فهرس الأكواد العامة...");
    worker.execute(() -> {
      HttpURLConnection connection = null;
      try {
        String endpoint = "https://grep.app/api/search?q=" + URLEncoder.encode(q, "UTF-8") + "&page=1";
        connection = (HttpURLConnection)new URL(endpoint).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept","application/json");
        connection.setRequestProperty("User-Agent","Musaedi-Android/2.1");
        int response = connection.getResponseCode();
        InputStream stream = response >= 200 && response < 300 ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
          String line;
          while ((line = reader.readLine()) != null && body.length() < 2_000_000) body.append(line);
        }
        if (response < 200 || response >= 300) throw new Exception("خدمة البحث أعادت رمزاً: " + response);
        JSONObject root = new JSONObject(body.toString());
        JSONObject hitsObject = root.optJSONObject("hits");
        JSONArray hits = hitsObject == null ? new JSONArray() : hitsObject.optJSONArray("hits");
        runOnUiThread(() -> showResults(hits));
      } catch (Exception error) {
        runOnUiThread(() -> status.setText("تعذر جلب النتائج. تحقق من الإنترنت وحاول لاحقاً. (" + safe(error.getMessage()) + ")"));
      } finally {
        if (connection != null) connection.disconnect();
      }
    });
  }

  private void showResults(JSONArray hits) {
    results.removeAllViews();
    if (hits == null || hits.length() == 0) {
      status.setText("لم تظهر نتائج. جرّب اسم الدالة بالإنجليزية أو عبارة أقصر.");
      return;
    }
    status.setText("عُثر على " + hits.length() + " نتيجة. اضغط على أي نتيجة لفتح ملفها الأصلي.");
    for (int i=0; i<hits.length(); i++) {
      JSONObject hit = hits.optJSONObject(i);
      if (hit == null) continue;
      String repo = hit.optString("repo","مستودع غير معروف");
      String path = hit.optString("path","");
      JSONObject content = hit.optJSONObject("content");
      String snippet = content == null ? "" : content.optString("snippet","");
      LinearLayout card = new LinearLayout(this);
      card.setOrientation(LinearLayout.VERTICAL);
      card.setPadding(dp(14),dp(13),dp(14),dp(13));
      card.setBackgroundColor(CARD);
      TextView source = label(repo,15,Color.WHITE,true);
      card.addView(source);
      TextView file = label(path,12,0xFF80C8FF,false);
      file.setPadding(0,dp(4),0,dp(7));
      card.addView(file);
      TextView code = label("",12,0xFFE0EAF7,false);
      if (!snippet.isEmpty()) {
        CharSequence parsed = Html.fromHtml(snippet,Html.FROM_HTML_MODE_LEGACY);
        code.setText(parsed);
        code.setTextIsSelectable(true);
        code.setTypeface(Typeface.MONOSPACE);
        code.setBackgroundColor(0xFF091326);
        code.setPadding(dp(8),dp(8),dp(8),dp(8));
        card.addView(code);
      }
      card.setOnClickListener(v -> {
        try {
          String url = "https://github.com/" + repo + "/blob/HEAD/" + path;
          startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) { status.setText("تعذر فتح المصدر."); }
      });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
      lp.topMargin = dp(9);
      results.addView(card,lp);
    }
    TextView note = label("تنبيه: افحص المصدر والترخيص والتوافق مع إصدار مشروعك قبل نسخ أي كود. مساعدي لا يشغّل نتائج البحث تلقائياً.",12,0xFFFFD18A,false);
    note.setPadding(0,dp(14),0,0);
    results.addView(note);
  }

  private Button button(String text) {
    Button b = new Button(this);
    b.setText(text);
    b.setTextColor(Color.WHITE);
    b.setAllCaps(false);
    b.setTextSize(14);
    b.setBackgroundColor(0xFF176B9B);
    return b;
  }
  private TextView label(String text,int size,int color,boolean bold) {
    TextView t = new TextView(this);
    t.setText(text);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
    if (bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
    return t;
  }
  private LinearLayout.LayoutParams paramsTop(int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
    p.topMargin = dp(top);
    return p;
  }
  private int dp(float value) { return (int)(value*getResources().getDisplayMetrics().density+0.5f); }
  private String safe(String value) { return value == null ? "خطأ اتصال" : value.replaceAll("[\\r\\n]"," "); }

  @Override protected void onDestroy() {
    worker.shutdownNow();
    super.onDestroy();
  }
}
