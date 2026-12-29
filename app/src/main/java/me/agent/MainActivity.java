package me.agent;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.*;
import java.io.File;
import java.util.ArrayList;

public class MainActivity extends Activity {
  EditText task;
  TextView status;
  static final String MODEL_FILE = "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf";
  static final String MODEL_URL = "https://huggingface.co/bartowski/Qwen2.5-0.5B-Instruct-GGUF/resolve/d71b21e09fe053c278d73092a855b8a99684693a/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf";

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(32, 40, 32, 28);

    TextView title = new TextView(this);
    title.setText("مساعدي — الذكاء المحلي");
    title.setTextSize(26);
    title.setPadding(0, 0, 0, 14);
    l.addView(title);

    TextView notice = new TextView(this);
    notice.setText("بعد تنزيل النموذج لأول مرة، يعمل الذكاء الاصطناعي محلياً دون إنترنت أو مفتاح API، ولا تُرسل الشاشة إلى خادم ذكاء اصطناعي. حجم النموذج نحو 398 ميغابايت. تنزيل النموذج يحتاج إنترنت ومساحة تخزين. التعرف الصوتي الحالي يعتمد على خدمة الكلام المثبتة في الهاتف وقد لا يعمل دون إنترنت.");
    notice.setTextSize(14);
    l.addView(notice);

    status = new TextView(this);
    status.setTextSize(14);
    status.setPadding(0, 16, 0, 8);
    l.addView(status);
    refreshStatus();

    button(l, "تنزيل نموذج الذكاء المحلي (398 MB)", () -> downloadModel());
    button(l, "فعّل خدمة الوصول", () ->
      startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

    task = new EditText(this);
    task.setHint("اكتب الأمر أو السؤال بالعربية");
    task.setMinLines(2);
    task.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    l.addView(task, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    button(l, "🎤 إملاء صوتي", () -> {
      try {
        startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
          .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
          .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SY"), 1);
      } catch (Exception e) { toast("خدمة التعرف على الكلام غير متوفرة"); }
    });
    button(l, "▶ ابدأ المساعد المحلي", () -> startTask());
    setContentView(l);
  }

  void refreshStatus() {
    File f = new File(getExternalFilesDir("models"), MODEL_FILE);
    status.setText(f.isFile() && f.length() > 350_000_000L
      ? "حالة النموذج: تم تنزيله. يمكنك استخدام المساعد دون إنترنت."
      : "حالة النموذج: غير موجود. نزّله أولاً.");
  }

  void downloadModel() {
    File dir = getExternalFilesDir("models");
    if (dir == null) { toast("تعذر الوصول إلى مساحة التطبيق"); return; }
    dir.mkdirs();
    File target = new File(dir, MODEL_FILE);
    if (target.isFile() && target.length() > 350_000_000L) {
      toast("النموذج موجود مسبقاً");
      refreshStatus();
      return;
    }
    if (dir.getUsableSpace() < 600_000_000L) {
      toast("المساحة الحرة غير كافية. وفر 600 ميغابايت على الأقل");
      return;
    }
    new AlertDialog.Builder(this)
      .setTitle("تنزيل النموذج")
      .setMessage("سيتم تنزيل ملف حجمه نحو 398 ميغابايت من Hugging Face. بعد اكتمال التنزيل تستطيع تشغيل الذكاء المحلي دون إنترنت.")
      .setNegativeButton("إلغاء", null)
      .setPositiveButton("تنزيل", (d, w) -> {
        try {
          DownloadManager.Request req = new DownloadManager.Request(Uri.parse(MODEL_URL));
          req.setTitle("تنزيل نموذج مساعدي المحلي");
          req.setDescription("Qwen 0.5B — نحو 398 MB");
          req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
          req.setAllowedOverMetered(true);
          req.setAllowedOverRoaming(false);
          req.setDestinationInExternalFilesDir(this, "models", MODEL_FILE);
          ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
          toast("بدأ التنزيل. انتظر إشعار اكتماله ثم افتح مساعدي.");
        } catch (Exception e) { toast("تعذر بدء التنزيل: " + e.getMessage()); }
      }).show();
  }

  void startTask() {
    File model = new File(getExternalFilesDir("models"), MODEL_FILE);
    if (!model.isFile() || model.length() < 350_000_000L) {
      toast("نزّل النموذج المحلي أولاً");
      return;
    }
    if (Agent.instance == null) {
      toast("فعّل خدمة الوصول أولاً ثم ارجع للتطبيق");
      return;
    }
    String g = task.getText().toString().trim();
    if (g.isEmpty()) { toast("اكتب الأمر أو احكه أولاً"); return; }
    new AlertDialog.Builder(this)
      .setTitle("تأكيد تشغيل المساعد")
      .setMessage("سيحلل المساعد عناصر الشاشة محلياً. لن يرسل محتوى الشاشة إلى الإنترنت. سيطلب موافقتك قبل كل إجراء على الهاتف. هل تريد المتابعة؟")
      .setNegativeButton("إلغاء", null)
      .setPositiveButton("متابعة", (d, w) -> {
        Agent.instance.run(g);
        moveTaskToBack(true);
      }).show();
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
