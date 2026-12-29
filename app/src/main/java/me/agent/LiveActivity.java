package me.agent;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class LiveActivity extends Activity {
  WebView web;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA}, 1);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.getSettings().setMediaPlaybackRequiresUserGesture(false);
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onPermissionRequest(PermissionRequest r) { r.grant(r.getResources()); }
    });
    web.addJavascriptInterface(this, "Phone");
    setContentView(web);
    try (InputStream in = getAssets().open("index.html")) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] chunk = new byte[8192];
      for (int len; (len = in.read(chunk)) > 0; ) out.write(chunk, 0, len);
      // only the bundled page is ever loaded, so the bridge is not exposed to websites
      web.loadDataWithBaseURL("https://app.local/", new String(out.toByteArray(), StandardCharsets.UTF_8), "text/html", "utf-8", null);
    } catch (IOException e) { finish(); }
  }

  @JavascriptInterface public void run(String key, String task) {
    runOnUiThread(() -> {
      if (Agent.instance == null) { Toast.makeText(this, "فعّل خدمة الوصول أولاً", Toast.LENGTH_LONG).show(); return; }
      moveTaskToBack(true);
      Agent.instance.run(key, task);
    });
  }

  @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
}
