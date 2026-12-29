package me.agent;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.widget.*;
import java.util.ArrayList;

public class MainActivity extends Activity {
  EditText key, task;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(40, 80, 40, 40);
    key = field(l, "مفتاح Gemini API");
    key.setInputType(0x81);
    key.setText(getPreferences(0).getString("key", ""));
    task = field(l, "شو بدك أعمل؟");
    button(l, "فعّل خدمة الوصول", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    button(l, "🎤 احكي", () -> {
      try {
        startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
          .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
          .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SY"), 1);
      } catch (Exception e) { toast("التعرف على الصوت مو متوفر"); }
    });
    button(l, "▶ نفّذ", () -> {
      if (Agent.instance == null) { toast("فعّل خدمة الوصول أولاً"); return; }
      String k = key.getText().toString().trim();
      getPreferences(0).edit().putString("key", k).apply();
      moveTaskToBack(true);
      Agent.instance.run(k, task.getText().toString());
    });
    button(l, "📞 محادثة مباشرة وكاميرا", () -> startActivity(new Intent(this, LiveActivity.class)));
    setContentView(l);
  }

  EditText field(LinearLayout l, String hint) { EditText e = new EditText(this); e.setHint(hint); l.addView(e); return e; }
  void button(LinearLayout l, String text, Runnable r) { Button x = new Button(this); x.setText(text); x.setOnClickListener(v -> r.run()); l.addView(x); }
  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

  @Override protected void onActivityResult(int q, int r, Intent d) {
    if (r != RESULT_OK || d == null) return;
    ArrayList<String> words = d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
    if (words != null && !words.isEmpty()) task.setText(words.get(0));
  }
}
