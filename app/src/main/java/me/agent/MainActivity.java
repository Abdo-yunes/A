package me.agent;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.*;
import java.util.ArrayList;

public class MainActivity extends Activity {
  EditText key, task;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(36, 48, 36, 32);

    TextView title = new TextView(this);
    title.setText("مساعدي");
    title.setTextSize(30);
    title.setPadding(0, 0, 0, 18);
    l.addView(title);

    TextView notice = new TextView(this);
    notice.setText("نسخة تجريبية عبر الإنترنت وليست Offline. تحتاج مفتاح Gemini واتصال إنترنت. قد تُرسل صورة الشاشة أو النصوص الظاهرة إلى Google. لا تستخدمها مع الحسابات أو البيانات الخاصة أو كلمات المرور. سيطلب التطبيق موافقتك قبل كل إجراء على الهاتف.");
    notice.setTextSize(15);
    notice.setPadding(0, 0, 0, 18);
    l.addView(notice);

    key = field(l, "مفتاح Gemini API");
    key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    key.setText(getPreferences(0).getString("key", ""));
    task = field(l, "اكتب الأمر أو السؤال بالعربية");

    button(l, "فعّل خدمة الوصول", () ->
      startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

    button(l, "🎤 احكي الأمر", () -> {
      try {
        startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
          .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
          .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SY"), 1);
      } catch (Exception e) { toast("التعرف على الصوت غير متوفر على الجهاز"); }
    });

    button(l, "▶ ابدأ", () -> startTask());
    setContentView(l);
  }

  void startTask() {
    if (Agent.instance == null) {
      toast("فعّل خدمة الوصول أولاً ثم ارجع للتطبيق");
      return;
    }
    String k = key.getText().toString().trim();
    String g = task.getText().toString().trim();
    if (k.isEmpty()) { toast("أدخل مفتاح Gemini API أولاً"); return; }
    if (g.isEmpty()) { toast("اكتب الأمر أو احكه أولاً"); return; }

    new AlertDialog.Builder(this)
      .setTitle("تنبيه الخصوصية")
      .setMessage("سيتم إرسال وصف المهمة ومحتوى الشاشة إلى خدمة Gemini عبر الإنترنت، وقد ينفذ التطبيق نقرات أو كتابة على الشاشة. لا تتابع إذا كانت الشاشة تحتوي على معلومات خاصة. هل تريد المتابعة؟")
      .setNegativeButton("إلغاء", (d, w) -> {})
      .setPositiveButton("متابعة", (d, w) -> {
        getPreferences(0).edit().putString("key", k).apply();
        Agent.instance.run(k, g);
        moveTaskToBack(true);
      })
      .show();
  }

  EditText field(LinearLayout l, String hint) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setSingleLine(false);
    l.addView(e, new LinearLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return e;
  }

  void button(LinearLayout l, String text, Runnable r) {
    Button x = new Button(this);
    x.setText(text);
    x.setOnClickListener(v -> r.run());
    l.addView(x);
  }

  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

  @Override protected void onActivityResult(int q, int r, Intent d) {
    super.onActivityResult(q, r, d);
    if (r != RESULT_OK || d == null) return;
    ArrayList<String> words = d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
    if (words != null && !words.isEmpty()) task.setText(words.get(0));
  }
}
