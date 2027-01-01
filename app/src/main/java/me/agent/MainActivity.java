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
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.speech.SpeechRecognizer;
import android.speech.RecognizerIntent;
import android.speech.RecognitionListener;
import android.os.Bundle;
import java.io.File;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class MainActivity extends Activity {
  EditText task;
  TextView status;
  boolean listening = false;
  boolean pendingSystemVoice = false;
  SpeechRecognizer systemRecognizer;
  static final int MIC_PERMISSION = 41;
  static final int PICK_QUESTION_IMAGE = 42;
  static final String MODEL_FILE = "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf";
  static final String MODEL_URL = "https://huggingface.co/bartowski/Qwen2.5-0.5B-Instruct-GGUF/resolve/d71b21e09fe053c278d73092a855b8a99684693a/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf";
  static final String VOICE_ZIP = "vosk-model-ar-mgb2-0.4.zip";
  static final String VOICE_URL = "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip";

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    AiConfig.init(this);
    getWindow().setStatusBarColor(Color.rgb(7,19,41));
    getWindow().setNavigationBarColor(Color.rgb(7,19,41));

    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(Color.rgb(7,19,41));
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(dp(20), dp(22), dp(20), dp(24));

    LinearLayout hero = panel();
    hero.setOrientation(LinearLayout.VERTICAL);
    hero.setPadding(dp(20), dp(20), dp(20), dp(22));
    hero.setBackground(gradient(0xFF142D58, 0xFF0B1934, 24));
    LinearLayout brand = new LinearLayout(this);
    brand.setGravity(Gravity.CENTER_VERTICAL);
    ImageView logo = new ImageView(this);
    logo.setImageResource(me.agent.R.drawable.ic_launcher);
    brand.addView(logo, new LinearLayout.LayoutParams(dp(76), dp(76)));
    LinearLayout brandText = new LinearLayout(this);
    brandText.setOrientation(LinearLayout.VERTICAL);
    brandText.setPadding(dp(14), 0, 0, 0);
    TextView name = text("مساعدي", 28, 0xFFFFFFFF, true);
    TextView tag = text("مساعد صوتي ذكي • محلي وسحابي", 13, 0xFFBBD5F5, false);
    brandText.addView(name);
    brandText.addView(tag);
    brand.addView(brandText, new LinearLayout.LayoutParams(0, -2, 1));
    hero.addView(brand);
    TextView intro = text("تحكّم أسهل. خصوصية أعلى.\nأوامرك تبقى على هاتفك.", 18, 0xFFFFFFFF, true);
    intro.setPadding(0, dp(18), 0, dp(4));
    hero.addView(intro);
    TextView introSub = text("اربط Gemini أو OpenRouter للذكاء السحابي، أو استخدم النموذج المحلي عند عدم توفر الإنترنت.", 13, 0xFFB8C8DF, false);
    hero.addView(introSub);
    page.addView(hero, marginBottom(16));

    LinearLayout statusCard = panel();
    statusCard.addView(text("حالة المساعد", 17, 0xFFFFFFFF, true));
    status = text("", 14, 0xFFBBD0E9, false);
    status.setPadding(0, dp(10), 0, 0);
    statusCard.addView(status);
    page.addView(statusCard, marginBottom(16));
    refreshStatus();

    LinearLayout downloads = panel();
    downloads.addView(text("١. تجهيز المساعد", 17, 0xFFFFFFFF, true));
    downloads.addView(text("الأوامر السريعة مثل فتح التطبيقات والرجوع تعمل دون نموذج الذكاء. نزّل النموذج للمهام المعقدة فقط.", 12, 0xFFA9B8D0, false));
    button(downloads, "تنزيل نموذج الذكاء المحلي · 398 MB", () -> downloadModel());
    button(downloads, "تنزيل نموذج الصوت العربي · 333 MB", () -> downloadVoiceModel());
    button(downloads, "تجهيز نموذج الصوت بعد التنزيل", () -> prepareVoiceModel());
    page.addView(downloads, marginBottom(16));

    LinearLayout controls = panel();
    controls.addView(text("٢. تشغيل المساعد", 17, 0xFFFFFFFF, true));
    controls.addView(text("للسماح بالتحكم بالعناصر الظاهرة، فعّل خدمة الوصول. سيطلب المساعد موافقتك قبل كل إجراء.", 12, 0xFFA9B8D0, false));
    button(controls, "⚙  إعدادات الذكاء السحابي — Gemini / OpenRouter", () ->
      startActivity(new Intent(this, AiSettingsActivity.class)));
    button(controls, "فتح إعدادات خدمة الوصول", () ->
      startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    task = new EditText(this);
    task.setTextColor(0xFFFFFFFF);
    task.setHintTextColor(0xFF91A5C4);
    task.setHint("اكتب سؤالك أو الأمر الذي تريده...");
    task.setTextSize(15);
    task.setGravity(Gravity.TOP | Gravity.RIGHT);
    task.setMinLines(3);
    task.setPadding(dp(14), dp(12), dp(14), dp(12));
    task.setBackground(gradient(0xFF0A1730, 0xFF0A1730, 14));
    task.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    controls.addView(task, new LinearLayout.LayoutParams(-1, dp(112)));
    button(controls, "👁  افتح العين الذكية — الكاميرا", () -> openCamera());
    button(controls, "📷  اختيار صورة مسألة", () -> pickQuestionImage());
    button(controls, "🎙  تحدث بسرعة — التعرف الصوتي في Android", () -> startSystemVoice());
    button(controls, "🎙  التعرف الصوتي دون إنترنت (Vosk)", () -> toggleVoice());
    button(controls, "▶  تنفيذ الأمر", () -> startTask());
    button(controls, "🧩  مركز المهارات — إضافة وإدارة", () -> startActivity(new Intent(this, SkillsActivity.class)));
    button(controls, "🔎  البحث عن أكواد ومكتبات خارجية", () -> startActivity(new Intent(this, CodeSearchActivity.class)));
    page.addView(controls, marginBottom(18));

    TextView footer = text("تطوير عبد الرزاق", 13, 0xFF91A8C8, true);
    footer.setGravity(Gravity.CENTER);
    footer.setPadding(0, dp(8), 0, dp(10));
    page.addView(footer);
    TextView version = text("مساعدي  •  إصدار 2.0", 11, 0xFF607795, false);
    version.setGravity(Gravity.CENTER);
    page.addView(version);

    scroll.addView(page);
    setContentView(scroll);
    String skillPrompt = getIntent().getStringExtra("skill_prompt");
    if (skillPrompt != null && !skillPrompt.trim().isEmpty()) {
      task.setText(skillPrompt);
      task.setSelection(task.getText().length());
    }
    if (getIntent().getBooleanExtra("start_voice_from_bubble", false)) {
      task.postDelayed(() -> startSystemVoice(), 450);
    }
  }

  int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

  LinearLayout panel() {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(dp(16), dp(16), dp(16), dp(16));
    box.setBackground(gradient(0xFF101F3B, 0xFF101F3B, 20));
    return box;
  }

  GradientDrawable gradient(int a, int b, int radius) {
    GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{a,b});
    d.setCornerRadius(dp(radius));
    d.setStroke(dp(1), 0xFF20385D);
    return d;
  }

  TextView text(String value, int size, int color, boolean bold) {
    TextView t = new TextView(this);
    t.setText(value);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setGravity(Gravity.RIGHT);
    t.setTextDirection(View.TEXT_DIRECTION_RTL);
    if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    return t;
  }

  LinearLayout.LayoutParams marginBottom(int bottom) {
    return new LinearLayout.LayoutParams(-1, -2) {{ bottomMargin = dp(bottom); }};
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
    status.setText("الذكاء السحابي: " + (CloudEngine.isConfigured() ? "مربوط" : "غير مربوط")
      + "\nالذكاء المحلي: " + (f.isFile() && f.length() > 350_000_000L ? "تم التنزيل" : "غير موجود")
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

  void startSystemVoice() {
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      pendingSystemVoice = true;
      requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC_PERMISSION);
      return;
    }
    if (!SpeechRecognizer.isRecognitionAvailable(this)) {
      toast("خدمة التعرف الصوتي غير متاحة؛ جرّب التعرف دون إنترنت إذا كان مجهزاً.");
      if (VoiceEngine.isLoaded()) startVoiceNow();
      return;
    }
    try {
      if (systemRecognizer != null) {
        try { systemRecognizer.cancel(); systemRecognizer.destroy(); } catch (Exception ignored) {}
      }
      systemRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
      systemRecognizer.setRecognitionListener(new RecognitionListener() {
        @Override public void onReadyForSpeech(Bundle params) { toast("أنا أستمع... قل أمرك الآن"); }
        @Override public void onBeginningOfSpeech() {}
        @Override public void onRmsChanged(float rmsdB) {}
        @Override public void onBufferReceived(byte[] buffer) {}
        @Override public void onEndOfSpeech() { listening = false; }
        @Override public void onError(int error) {
          listening = false;
          if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
            toast("لم ألتقط أمراً واضحاً. اضغط الزر وحاول مجدداً.");
          else toast("تعذر التعرف الصوتي (" + error + "). تحقق من خدمة الصوت والإنترنت.");
        }
        @Override public void onResults(Bundle results) {
          listening = false;
          java.util.ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
          if (matches != null && !matches.isEmpty() && !matches.get(0).trim().isEmpty()) {
            String spoken = matches.get(0).trim();
            task.setText(spoken);
            task.setSelection(task.getText().length());
            toast("فهمت: " + spoken);
            task.postDelayed(() -> startTask(), 250);
          } else toast("لم أتعرف على الكلام. حاول مرة أخرى.");
        }
        @Override public void onPartialResults(Bundle partialResults) {}
        @Override public void onEvent(int eventType, Bundle params) {}
      });
      Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
      intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
      intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar");
      intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar");
      intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
      intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
      intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false);
      listening = true;
      systemRecognizer.startListening(intent);
    } catch (Exception e) {
      listening = false;
      toast("تعذر بدء التعرف الصوتي: " + e.getMessage());
    }
  }

  void stopSystemVoice() {
    listening = false;
    if (systemRecognizer != null) {
      try { systemRecognizer.cancel(); } catch (Exception ignored) {}
      try { systemRecognizer.destroy(); } catch (Exception ignored) {}
      systemRecognizer = null;
    }
  }

  void startVoiceNow() {
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      listening = false;
      requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC_PERMISSION);
      return;
    }
    if (!VoiceEngine.isLoaded()) {
      listening = false;
      toast("نموذج الصوت العربي غير جاهز. نزّله وجهّزه أولاً.");
      return;
    }
    listening = true;
    toast("أنا أستمع الآن. قل أمرك بوضوح.");
    VoiceEngine.start(new VoiceEngine.Callback() {
      @Override public void done(String text, String error) {
        if (error != null) {
          listening = false;
          toast("خطأ بالصوت: " + error);
          return;
        }
        if (text != null && !text.trim().isEmpty() && listening) {
          listening = false;
          VoiceEngine.stop();
          task.setText(text.trim());
          task.setSelection(task.getText().length());
          toast("فهمت أمرك: " + text.trim());
          task.postDelayed(() -> startTask(), 250);
        }
      }
    });
  }

  @Override protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    if (intent != null && intent.getBooleanExtra("start_voice_from_bubble", false)) {
      task.postDelayed(() -> startSystemVoice(), 250);
    }
  }

  @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(requestCode, permissions, results);
    if (requestCode == MIC_PERMISSION) {
      if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
        if (pendingSystemVoice) { pendingSystemVoice = false; startSystemVoice(); }
        else startVoiceNow();
      } else toast("يلزم إذن الميكروفون للتعرف على الكلام");
    }
  }



  static final int CAMERA_ANALYSIS = 43;
  void openCamera() {
    Intent i = new Intent(this, CameraActivity.class);
    startActivityForResult(i, CAMERA_ANALYSIS);
  }

  void pickQuestionImage() {
    try {
      Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
      pick.setType("image/*");
      pick.addCategory(Intent.CATEGORY_OPENABLE);
      startActivityForResult(Intent.createChooser(pick, "اختر صورة المسألة"), PICK_QUESTION_IMAGE);
    } catch (Exception e) { toast("تعذر فتح الصور"); }
  }

  @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == CAMERA_ANALYSIS && resultCode == RESULT_OK && data != null) {
      String recognized = data.getStringExtra("recognized_text");
      if (recognized != null && !recognized.trim().isEmpty()) {
        task.setText("حلّل ما التقطته الكاميرا، واشرح ما يظهر بوضوح. إذا كانت الصورة مسألة فحلّها خطوة بخطوة. لا تخمّن إذا كان النص غير واضح:\\n" + recognized);
        task.setSelection(task.getText().length());
        toast("وصل النص المستخرج من الكاميرا. راجعه قبل المتابعة.");
      }
      return;
    }
    if (requestCode != PICK_QUESTION_IMAGE || resultCode != RESULT_OK || data == null || data.getData() == null) return;
    try {
      InputImage image = InputImage.fromFilePath(this, data.getData());
      com.google.mlkit.vision.text.TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
      toast("جارٍ قراءة المسألة من الصورة...");
      recognizer.process(image)
        .addOnSuccessListener(result -> {
          recognizer.close();
          String extracted = result.getText().trim();
          if (extracted.isEmpty()) {
            toast("لم أستطع قراءة النص. جرّب صورة أوضح وإضاءة أفضل.");
            return;
          }
          String prompt = "حل المسألة التالية خطوة بخطوة، واكتب القانون والتعويض والنتيجة النهائية، وإذا كان النص غير واضح فاسألني ولا تخمّن:\\n" + extracted;
          task.setText(prompt);
          task.setSelection(task.getText().length());
          toast("قرأت النص. راجعه وصحح أي خطأ قبل الضغط على تنفيذ الأمر.");
        })
        .addOnFailureListener(error -> {
          recognizer.close();
          toast("تعذرت قراءة الصورة. جرّب صورة أوضح.");
        });
    } catch (Exception e) { toast("تعذر فتح الصورة أو قراءتها"); }
  }

  void startTask() {
    if (Agent.instance == null) { toast("فعّل خدمة الوصول أولاً ثم ارجع للتطبيق"); return; }
    String g = task.getText().toString().trim();
    if (g.isEmpty()) { toast("اكتب الأمر أو احكه أولاً"); return; }
    VoiceEngine.stop();
    stopSystemVoice();
    listening = false;
    // The user's tap on Execute authorizes simple local shortcuts.
    // Complex screen actions still require the Agent's per-action confirmation.
    Agent.instance.run(g);
    moveTaskToBack(true);
  }

  void button(LinearLayout l, String label, Runnable r) {
    Button x = new Button(this);
    x.setText(label);
    x.setTextSize(14);
    x.setTextColor(0xFFFFFFFF);
    x.setAllCaps(false);
    x.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    x.setPadding(dp(12), dp(9), dp(12), dp(9));
    x.setBackground(gradient(0xFF176B9B, 0xFF174A78, 14));
    x.setOnClickListener(v -> r.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = dp(10);
    l.addView(x, p);
  }

  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

  @Override protected void onDestroy() {
    VoiceEngine.stop();
    stopSystemVoice();
    super.onDestroy();
  }
}
