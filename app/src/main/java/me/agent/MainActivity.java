package me.agent;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.*;
import java.io.File;

public class MainActivity extends Activity {
  EditText task;
  TextView status;
  boolean listening = false;
  static final int MIC_PERMISSION = 41;
  static final String MODEL_FILE = "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf";
  static final String MODEL_URL = "https://huggingface.co/bartowski/Qwen2.5-0.5B-Instruct-GGUF/resolve/d71b21e09fe053c278d73092a855b8a99684693a/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf";
  static final String VOICE_ZIP = "vosk-model-ar-mgb2-0.4.zip";
  static final String VOICE_URL = "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip";

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(32, 36, 32, 28);

    TextView title = new TextView(this);
    title.setText("مساعدي — ذكاء محلي");
    title.setTextSize(26);
    title.setPadding(0, 0, 0, 14);
    l.addView(title);

    TextView notice = new TextView(this);
    notice.setText("بعد تنزيل النماذج مرة واحدة، يعمل الذكاء الاصطناعي والتعرف على الكلام بالعربية محلياً دون إنترنت. نموذج الذكاء نحو 398 MB، ونموذج الصوت نحو 333 MB. التنزيل يحتاج إنترنت ومساحة تخزين. لا تُرسل المحادثة أو الشاشة إلى خادم ذكاء اصطناعي. النطق يعتمد على صوت Android المثبت وقد يحتاج تنزيل صوت عربي من إعدادات النظام.");
    notice.setTextSize(14);
    l.addView(notice);

    status = new TextView(this);
    status.setTextSize(14);
    status.setPadding(0, 14, 0, 8);
    l.addView(status);
    refreshStatus();

    button(l, "تنزيل نموذج الذكاء المحلي (398 MB)", () -> downloadModel());
    button(l, "تنزيل نموذج الصوت العربي دون إنترنت (333 MB)", () -> downloadVoiceModel());
    button(l, "تجهيز نموذج الصوت بعد التنزيل", () -> prepareVoiceModel());
    button(l, "فعّل خدمة الوصول للتحكم بالهاتف", () ->
      startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

    task = new EditText(this);
    task.setHint("اكتب الأمر أو السؤال بالعربية");
    task.setMinLines(2);
    task.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    l.addView(task, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    button(l, "🎙️ ابدأ / أوقف الاستماع المحلي", () -> toggleVoice());
    button(l, "▶ ابدأ المساعد المحلي", () -> startTask());
    ScrollView scroll = new ScrollView(this);
    scroll.addView(l);
    setContentView(scroll);
  }

  @Override protected void onResume() {
    super.onResume();
    refreshStatus();
  }

  void refreshStatus() {
    if (status == null) return;
    File f = new File(getExternalFilesDir("models"), MODEL_FILE);
    File v = new File(getExternalFilesDir("models"), VOICE_ZIP);
    File readyVoice = new File(getFilesDir(), "vosk-ar/am/final.mdl");
    status.setText("الذكاء المحلي: " + (f.isFile() && f.length() > 350_000_000L ? "تم التنزيل" : "غير موجود")
      + "\nالصوت العربي المحلي: " + (readyVoice.isFile() ? "جاهز أو يحتاج تحميله للذاكرة" : (v.isFile() && v.length() > 250_000_000L ? "تم تنزيله — اضغط تجهيز" : "غير موجود")));
  }

  void downloadModel() {
    File dir = getExternalFilesDir("models");
    if (dir == null) { toast("تعذر الوصول إلى مساحة التطبيق"); return; }
    dir.mkdirs();
    File target = new File(dir, MODEL_FILE);
    if (target.isFile() && target.length() > 350_000_000L) { toast("نموذج الذكاء موجود مسبقاً"); return; }
    if (dir.getUsableSpace() < 600_000_000L) { toast("المساحة الحرة غير كافية. وفر 600 MB على الأقل"); return; }
    new AlertDialog.Builder(this)
      .setTitle("تنزيل نموذج الذكاء")
      .setMessage("سيتم تنزيل ملف حجمه نحو 398 MB. بعد اكتماله يمكنك استخدام الذكاء المحلي دون إنترنت.")
      .setNegativeButton("إلغاء", null)
      .setPositiveButton("تنزيل", (d, w) -> {
        try {
          DownloadManager.Request req = new DownloadManager.Request(Uri.parse(MODEL_URL));
          req.setTitle("تنزيل نموذج مساعدي المحلي");
          req.setDescription("Qwen 0.5B — 398 MB");
          req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
          req.setAllowedOverMetered(true);
          req.setAllowedOverRoaming(false);
          req.setDestinationInExternalFilesDir(this, "models", MODEL_FILE);
          ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
          toast("بدأ التنزيل. انتظر إشعار اكتماله.");
        } catch (Exception e) { toast("تعذر بدء التنزيل: " + e.getMessage()); }
      }).show();
  }

  void downloadVoiceModel() {
    File dir = getExternalFilesDir("models");
    if (dir == null) { toast("تعذر الوصول إلى مساحة التطبيق"); return; }
    dir.mkdirs();
    File target = new File(dir, VOICE_ZIP);
    if (target.isFile() && target.length() > 250_000_000L) { toast("نموذج الصوت موجود مسبقاً"); return; }
    if (dir.getUsableSpace() < 400_000_000L || getFilesDir().getUsableSpace() < 800_000_000L) { toast("لتنزيل وفك ضغط نموذج الصوت وفر 800 MB على الأقل في ذاكرة الهاتف"); return; }
    new AlertDialog.Builder(this)
      .setTitle("تنزيل نموذج الصوت العربي")
      .setMessage("سيتم تنزيل نموذج عربي حجمه نحو 333 MB. التنزيل مرة واحدة، وبعد تجهيزه يعمل التعرف على الكلام دون إنترنت.")
      .setNegativeButton("إلغاء", null)
      .setPositiveButton("تنزيل", (d, w) -> {
        try {
          DownloadManager.Request req = new DownloadManager.Request(Uri.parse(VOICE_URL));
          req.setTitle("تنزيل نموذج التعرف على الكلام العربي");
          req.setDescription("Vosk Arabic — 333 MB");
          req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
          req.setAllowedOverMetered(true);
          req.setAllowedOverRoaming(false);
          req.setDestinationInExternalFilesDir(this, "models", VOICE_ZIP);
          ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
          toast("بدأ تنزيل نموذج الصوت. انتظر إشعار اكتماله.");
        } catch (Exception e) { toast("تعذر بدء التنزيل: " + e.getMessage()); }
      }).show();
  }

  void prepareVoiceModel() {
    File destination = new File(getFilesDir(), "vosk-ar");
    File installed = new File(destination, "am/final.mdl");
    VoiceEngine.Callback callback = new VoiceEngine.Callback() {
      @Override public void done(String text, String error) {
        if (error != null) toast("تعذر تجهيز الصوت: " + error);
        else toast("أصبح التعرف على الكلام العربي جاهزاً دون إنترنت");
        refreshStatus();
      }
    };
    if (installed.isFile()) {
      toast("جارٍ تحميل نموذج الصوت من ذاكرة الهاتف...");
      VoiceEngine.loadExisting(destination.getAbsolutePath(), callback);
      return;
    }
    File zip = new File(getExternalFilesDir("models"), VOICE_ZIP);
    if (!zip.isFile() || zip.length() < 250_000_000L) { toast("نزّل نموذج الصوت أولاً"); return; }
    toast("جارٍ فك ضغط نموذج الصوت وتحضيره...");
    VoiceEngine.prepare(zip.getAbsolutePath(), destination.getAbsolutePath(), callback);
  }

  void toggleVoice() {
    if (listening) {
      VoiceEngine.stop();
      listening = false;
      toast("تم إيقاف الاستماع");
      return;
    }
    if (!VoiceEngine.isLoaded()) {
      toast("جهّز نموذج الصوت أولاً. إذا جهزته للتو أعد فتح التطبيق.");
      return;
    }
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC_PERMISSION);
      return;
    }
    startVoiceNow();
  }

  void startVoiceNow() {
    listening = true;
    toast("أنا أستمع الآن — اضغط الزر نفسه للإيقاف");
    VoiceEngine.start(new VoiceEngine.Callback() {
      @Override public void done(String text, String error) {
        if (error != null) { listening = false; toast("خطأ بالصوت: " + error); return; }
        if (text != null && !text.trim().isEmpty()) {
          String old = task.getText().toString().trim();
          task.setText(old.isEmpty() ? text : old + " " + text);
          task.setSelection(task.getText().length());
        }
      }
    });
  }

  @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(requestCode, permissions, results);
    if (requestCode == MIC_PERMISSION) {
      if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startVoiceNow();
      else toast("يلزم إذن الميكروفون للتعرف على الكلام محلياً");
    }
  }

  void startTask() {
    File model = new File(getExternalFilesDir("models"), MODEL_FILE);
    if (!model.isFile() || model.length() < 350_000_000L) { toast("نزّل نموذج الذكاء المحلي أولاً"); return; }
    if (Agent.instance == null) { toast("فعّل خدمة الوصول أولاً ثم ارجع للتطبيق"); return; }
    String g = task.getText().toString().trim();
    if (g.isEmpty()) { toast("اكتب الأمر أو احكه أولاً"); return; }
    new AlertDialog.Builder(this)
      .setTitle("تأكيد تشغيل المساعد")
      .setMessage("سيحلل المساعد نصوص عناصر الشاشة محلياً. لن يرسل محتوى الشاشة إلى الإنترنت. سيطلب موافقتك قبل كل إجراء. النموذج صغير وقد يخطئ؛ لا تستخدمه مع الحسابات أو البيانات الحساسة. هل تريد المتابعة؟")
      .setNegativeButton("إلغاء", null)
      .setPositiveButton("متابعة", (d, w) -> {
        VoiceEngine.stop();
        listening = false;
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

  @Override protected void onDestroy() {
    VoiceEngine.stop();
    super.onDestroy();
  }
}
