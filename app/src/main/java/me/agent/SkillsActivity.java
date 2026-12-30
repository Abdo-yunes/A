package me.agent;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class SkillsActivity extends Activity {
 private LinearLayout list; private SharedPreferences prefs; private static final String KEY="custom_skills_v1";
 private final String[][] skills={
 {"🎬 المونتاج وصناعة الفيديو","خطط للمونتاج: ترتيب اللقطات، القصّات، الانتقالات، النصوص، المؤثرات والصوت، واكتب خطوات تنفيذ واضحة. لا تدّعِ تعديل ملف فعلي إن لم تتوفر أداة تحرير."},
 {"📹 صناعة فيديو كامل","حوّل الفكرة إلى خطة فيديو تشمل المشاهد واللقطات والنص والصوت والإيقاع."},
 {"✍️ كتابة السيناريو","اكتب سيناريو ببداية قوية وتسلسل واضح ونهاية مناسبة مع وصف المشاهد والتوقيت."},
 {"🎙️ التعليق الصوتي","جهّز نص تعليق صوتي طبيعي مع الوقفات ونبرة الأداء."},
 {"🌍 الترجمة","ترجم النص مع الحفاظ على المعنى والسياق ونبّه إلى العبارات الملتبسة."},
 {"💬 الترجمة النصية","قسّم الحوار إلى مقاطع قصيرة للترجمة النصية مع توقيت تقريبي."},
 {"🖼️ الصورة المصغرة والعنوان","اقترح عنواناً واضحاً وصورة مصغرة جذابة دون تضليل، مع وصف التصميم."},
 {"📁 تنظيم الملفات","اقترح أسماء ومجلدات واضحة، ولا تحذف أو تنقل ملفات دون تأكيد."},
 {"🔎 البحث والتلخيص","لخّص المعلومات وافصل الحقائق المؤكدة عن غير المؤكدة."},
 {"📅 تنظيم المهام","حوّل الطلب إلى خطوات مرتبة وأولويات، وحدد ما يحتاج موافقة المستخدم."}
 };
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("musaedi_skills",MODE_PRIVATE);getWindow().setStatusBarColor(0xFF071329);getWindow().setNavigationBarColor(0xFF071329);ScrollView sc=new ScrollView(this);sc.setBackgroundColor(0xFF071329);list=new LinearLayout(this);list.setPadding(dp(18),dp(20),dp(18),dp(28));list.setOrientation(LinearLayout.VERTICAL);sc.addView(list);setContentView(sc);render();}
 private void render(){list.removeAllViews();list.addView(label("مركز المهارات",25,true,Color.WHITE));list.addView(label("اختر مهارة لتجهيز أمر مناسب، أو أضف مهارتك الخاصة.",13,false,0xFFB8C8DF));button("＋ إضافة مهارة جديدة",this::add);button("← العودة إلى مساعدي",this::finish);section("المهارات الجاهزة");for(String[] s:skills)card(s[0],s[1],false);section("مهاراتي الخاصة");JSONArray a=read();if(a.length()==0)list.addView(label("لم تضف مهارات خاصة بعد.",13,false,0xFF91A5C4));for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)card(o.optString("name"),o.optString("prompt"),true);}}
 private JSONArray read(){try{return new JSONArray(prefs.getString(KEY,"[]"));}catch(Exception e){return new JSONArray();}}
 private void add(){EditText n=field("اسم المهارة"),p=field("تعليمات المهارة...");p.setMinLines(4);LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.addView(n);box.addView(p);new AlertDialog.Builder(this).setTitle("إضافة مهارة").setView(box).setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{String name=n.getText().toString().trim(),prompt=p.getText().toString().trim();if(name.isEmpty()||prompt.isEmpty()){toast("اكتب الاسم والتعليمات");return;}JSONArray a=read();JSONObject o=new JSONObject();try{o.put("name",name);o.put("prompt",prompt);a.put(o);prefs.edit().putString(KEY,a.toString()).apply();render();}catch(Exception e){toast("تعذر الحفظ");}}).show();}
 private void card(String name,String prompt,boolean custom){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(13),dp(10),dp(13),dp(10));GradientDrawable bg=new GradientDrawable();bg.setColor(0xFF101F3B);bg.setCornerRadius(dp(15));bg.setStroke(dp(1),0xFF20385D);c.setBackground(bg);c.addView(label(name,16,true,Color.WHITE));c.addView(label(prompt,11,false,0xFF9FB2CD));Button use=new Button(this);use.setText("استخدام المهارة");use.setAllCaps(false);use.setOnClickListener(v->{Intent i=new Intent(this,MainActivity.class);i.putExtra("skill_prompt","استخدم المهارة التالية عند تنفيذ طلبي، وكن صريحاً بشأن ما تستطيع فعله فعلياً.\n"+name+"\nتعليمات: "+prompt+"\n\nطلبي: ");startActivity(i);finish();});c.addView(use);if(custom){Button del=new Button(this);del.setText("حذف المهارة");del.setOnClickListener(v->remove(name,prompt));c.addView(del);}LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(9);list.addView(c,lp);}
 private void remove(String n,String p){JSONArray old=read(),next=new JSONArray();for(int i=0;i<old.length();i++){JSONObject o=old.optJSONObject(i);if(o!=null&&!(n.equals(o.optString("name"))&&p.equals(o.optString("prompt"))))next.put(o);}prefs.edit().putString(KEY,next.toString()).apply();render();}
 private void section(String s){TextView t=label(s,17,true,0xFF76C9FF);t.setPadding(0,dp(16),0,dp(3));list.addView(t);}
 private TextView label(String s,int z,boolean b,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(color);t.setGravity(Gravity.RIGHT);t.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);if(b)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private EditText field(String s){EditText e=new EditText(this);e.setHint(s);e.setTextColor(Color.WHITE);e.setHintTextColor(0xFF91A5C4);e.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);return e;}
 private void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());list.addView(b);}
 private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+0.5f);} private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}