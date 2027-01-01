package me.agent;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import android.graphics.Typeface;

public class AiSettingsActivity extends Activity {
  EditText keyInput, modelInput;
  Spinner providerSpinner;
  CheckBox shareScreen;

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    AiConfig.init(this);
    getWindow().setStatusBarColor(Color.rgb(7,19,41));
    getWindow().setNavigationBarColor(Color.rgb(7,19,41));
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(Color.rgb(7,19,41));
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(dp(20),dp(24),dp(20),dp(24));

    TextView title = label("إعدادات الذكاء السحابي",24,true);
    page.addView(title);
    page.addView(label("اربط مساعدي بمزود ذكاء اصطناعي ليحلّل الأوامر بشكل أقوى. المفتاح يبقى مشفّراً على الجهاز، لكنه يُستخدم للاتصال بالخدمة المختارة.",14,false));
    page.addView(label("مزود الذكاء",16,true));
    providerSpinner = new Spinner(this);
    String[] providers = {"Gemini","OpenRouter"};
    providerSpinner.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, providers));
    providerSpinner.setSelection(AiConfig.getProvider().equals("openrouter") ? 1 : 0);
    page.addView(providerSpinner);

    page.addView(label("اسم النموذج (Model ID)",16,true));
    modelInput = new EditText(this);
    modelInput.setSingleLine(true);
    modelInput.setTextColor(Color.WHITE);
    modelInput.setHintTextColor(0xFF91A5C4);
    modelInput.setHint("Gemini: gemini-4-neon | OpenRouter: openrouter/free");
    modelInput.setText(AiConfig.getModel());
    modelInput.setBackgroundColor(0xFF152744);
    modelInput.setPadding(dp(12),dp(12),dp(12),dp(12));
    page.addView(modelInput);

    page.addView(label("مفتاح API",16,true));
    keyInput = new EditText(this);
    keyInput.setSingleLine(true);
    keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    keyInput.setTextColor(Color.WHITE);
    keyInput.setHintTextColor(0xFF91A5C4);
    keyInput.setHint(AiConfig.hasApiKey() ? "يوجد مفتاح محفوظ — اتركه فارغاً للإبقاء عليه" : "الصق مفتاح API هنا");
    keyInput.setBackgroundColor(0xFF152744);
    keyInput.setPadding(dp(12),dp(12),dp(12),dp(12));
    page.addView(keyInput);

    shareScreen = new CheckBox(this);
    shareScreen.setText("أوافق على إرسال نص عناصر الشاشة إلى مزود الذكاء عند طلب التحكم بالشاشة");
    shareScreen.setTextColor(Color.WHITE);
    shareScreen.setButtonTintList(android.content.res.ColorStateList.valueOf(0xFF52B8F5));
    shareScreen.setChecked(AiConfig.isScreenContextEnabled());
    page.addView(shareScreen);

    TextView warning = label("تنبيه خصوصية: عند تفعيل الخيار أعلاه قد تُرسل أسماء التطبيقات والنصوص الظاهرة على الشاشة إلى Gemini أو OpenRouter لتحليلها. لا تُدخل كلمات مرور أو معلومات حساسة. يمكنك إبقاء الخيار مغلقاً.",13,false);
    warning.setTextColor(0xFFFFD08A);
    page.addView(warning);

    addButton(page,"حفظ الإعدادات",() -> save());
    addButton(page,"اختبار الاتصال",() -> test());
    addButton(page,"حذف المفتاح المحفوظ",() -> new AlertDialog.Builder(this)
      .setMessage("هل تريد حذف مفتاح API من هذا الهاتف؟")
      .setNegativeButton("إلغاء",null)
      .setPositiveButton("حذف",(d,w) -> { AiConfig.clearApiKey(); keyInput.setText(""); keyInput.setHint("لا يوجد مفتاح محفوظ"); Toast.makeText(this,"تم حذف المفتاح",Toast.LENGTH_SHORT).show(); }).show());
    addButton(page,"العودة",this::finish);
    scroll.addView(page);
    setContentView(scroll);
  }

  void save() {
    String provider = providerSpinner.getSelectedItemPosition()==1 ? "openrouter" : "gemini";
    String model = modelInput.getText().toString().trim();
    AiConfig.saveSettings(provider,model,shareScreen.isChecked());
    String key = keyInput.getText().toString().trim();
    if (!key.isEmpty()) {
      try { AiConfig.saveApiKey(key); keyInput.setText(""); }
      catch (Exception e) { Toast.makeText(this,"تعذر حفظ المفتاح المشفّر: "+e.getMessage(),Toast.LENGTH_LONG).show(); return; }
    }
    Toast.makeText(this,"تم حفظ الإعدادات",Toast.LENGTH_SHORT).show();
  }

  void test() {
    save();
    if (!AiConfig.hasApiKey()) { Toast.makeText(this,"أضف مفتاح API أولاً",Toast.LENGTH_LONG).show(); return; }
    Toast.makeText(this,"جارٍ اختبار الاتصال...",Toast.LENGTH_SHORT).show();
    CloudEngine.generate("أجب بكلمة عربية واحدة فقط: جاهز",new CloudEngine.Callback(){
      @Override public void done(String text,String error) {
        new AlertDialog.Builder(AiSettingsActivity.this)
          .setTitle(error==null ? "نجح الاتصال" : "تعذر الاتصال")
          .setMessage(error==null ? text : error)
          .setPositiveButton("حسناً",null).show();
      }
    });
  }

  void addButton(LinearLayout parent,String value,Runnable action) {
    Button b=new Button(this); b.setText(value); b.setAllCaps(false);
    b.setTextColor(Color.WHITE); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
    b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF176B9B));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(12);
    parent.addView(b,p); b.setOnClickListener(v->action.run());
  }
  TextView label(String value,int size,boolean bold) {
    TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(Color.WHITE);
    t.setGravity(Gravity.RIGHT); t.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
    if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
    t.setPadding(0,dp(10),0,dp(6)); return t;
  }
  int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
}
