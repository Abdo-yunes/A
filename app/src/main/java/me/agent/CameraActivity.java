package me.agent;

import android.Manifest;
import androidx.activity.ComponentActivity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraActivity extends ComponentActivity {
  private static final int REQUEST_CAMERA = 71;
  private PreviewView previewView;
  private ImageCapture imageCapture;
  private ExecutorService cameraExecutor;

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow().setStatusBarColor(Color.rgb(7,19,41));
    getWindow().setNavigationBarColor(Color.rgb(7,19,41));
    cameraExecutor = Executors.newSingleThreadExecutor();

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(18,18,18,18);
    root.setBackgroundColor(Color.rgb(7,19,41));

    TextView title = new TextView(this);
    title.setText("العين الذكية");
    title.setTextColor(Color.WHITE);
    title.setTextSize(24);
    title.setGravity(Gravity.CENTER);
    root.addView(title, new LinearLayout.LayoutParams(-1, 58));

    TextView note = new TextView(this);
    note.setText("معاينة مباشرة من كاميرتك. لا يبدأ التحليل أو حفظ الصورة إلا عندما تضغط زر الالتقاط.");
    note.setTextColor(0xFFBBD0E9);
    note.setTextSize(13);
    note.setGravity(Gravity.CENTER);
    root.addView(note, new LinearLayout.LayoutParams(-1, 54));

    previewView = new PreviewView(this);
    previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
    LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, 0, 1);
    previewParams.topMargin = 10;
    previewParams.bottomMargin = 12;
    root.addView(previewView, previewParams);

    Button capture = new Button(this);
    capture.setText("التقط صورة وحلّل النص الظاهر");
    capture.setAllCaps(false);
    capture.setOnClickListener(v -> captureAndRead());
    root.addView(capture, new LinearLayout.LayoutParams(-1, 58));

    Button close = new Button(this);
    close.setText("إغلاق الكاميرا");
    close.setAllCaps(false);
    close.setOnClickListener(v -> finish());
    root.addView(close, new LinearLayout.LayoutParams(-1, 52));

    setContentView(root);
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
      startCamera();
    } else {
      ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
    }
  }

  private void startCamera() {
    ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
    future.addListener(() -> {
      try {
        ProcessCameraProvider provider = future.get();
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        imageCapture = new ImageCapture.Builder()
          .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
          .build();
        provider.unbindAll();
        provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture);
      } catch (Exception e) {
        Toast.makeText(this, "تعذر تشغيل الكاميرا على هذا الجهاز", Toast.LENGTH_LONG).show();
        finish();
      }
    }, ContextCompat.getMainExecutor(this));
  }

  private void captureAndRead() {
    if (imageCapture == null) return;
    File photo = new File(getCacheDir(), "vision_capture.jpg");
    ImageCapture.OutputFileOptions options = new ImageCapture.OutputFileOptions.Builder(photo).build();
    imageCapture.takePicture(options, ContextCompat.getMainExecutor(this), new ImageCapture.OnImageSavedCallback() {
      @Override public void onImageSaved(ImageCapture.OutputFileResults result) {
        try {
          InputImage image = InputImage.fromFilePath(CameraActivity.this, android.net.Uri.fromFile(photo));
          com.google.mlkit.vision.text.TextRecognizer recognizer =
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
          Toast.makeText(CameraActivity.this, "جارٍ تحليل النص الظاهر بالصورة...", Toast.LENGTH_SHORT).show();
          recognizer.process(image)
            .addOnSuccessListener(text -> {
              recognizer.close();
              Intent data = new Intent();
              data.putExtra("recognized_text", text.getText());
              setResult(RESULT_OK, data);
              finish();
            })
            .addOnFailureListener(err -> {
              recognizer.close();
              Toast.makeText(CameraActivity.this, "تعذرت قراءة النص. جرّب لقطة أوضح.", Toast.LENGTH_LONG).show();
            });
        } catch (Exception e) {
          Toast.makeText(CameraActivity.this, "تعذر فتح الصورة للتحليل", Toast.LENGTH_LONG).show();
        }
      }
      @Override public void onError(ImageCaptureException error) {
        Toast.makeText(CameraActivity.this, "فشل التقاط الصورة", Toast.LENGTH_LONG).show();
      }
    });
  }

  @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(requestCode, permissions, results);
    if (requestCode == REQUEST_CAMERA) {
      if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startCamera();
      else { Toast.makeText(this, "يلزم إذن الكاميرا لتشغيل العين الذكية", Toast.LENGTH_LONG).show(); finish(); }
    }
  }

  @Override protected void onDestroy() {
    if (cameraExecutor != null) cameraExecutor.shutdown();
    super.onDestroy();
  }
}
