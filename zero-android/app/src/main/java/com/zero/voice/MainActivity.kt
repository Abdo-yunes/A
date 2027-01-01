package com.zero.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var onCommandResult: ((String) -> Unit)? = null

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull().orEmpty()
        if (spoken.isNotBlank()) {
            onCommandResult?.invoke(spoken)
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        setContent {
            var status by remember { mutableStateOf("اضغط للتحدث مع زيرو") }
            var lastCommand by remember { mutableStateOf("—") }
            val logs = remember { mutableStateListOf<String>() }

            onCommandResult = { cmd ->
                lastCommand = cmd
                val reply = executeVoiceCommand(cmd)
                status = reply
                logs.add(0, "$cmd  ←  $reply")
                while (logs.size > 20) logs.removeAt(logs.lastIndex)
                speak(reply)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF050505))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ZERO",
                        color = Color(0xFFE5E7EB),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 6.sp
                    )

                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF27272A), Color(0xFF09090B))
                                )
                            )
                            .border(1.5.dp, Color(0xFFD4D4D8), CircleShape)
                            .clickable {
                                status = "جاري الاستماع..."
                                checkAudioAndListen()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "MIC",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111113))
                            .border(1.dp, Color(0xFF27272A), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("الأمر: $lastCommand", color = Color(0xFFA1A1AA), fontSize = 14.sp)
                        Text("الحالة: $status", color = Color(0xFFE5E7EB), fontSize = 15.sp)
                    }

                    if (logs.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0D0D0F))
                                .border(1.dp, Color(0xFF1F1F23), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("آخر الأوامر", color = Color(0xFFD4D4D8), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            logs.take(4).forEach { entry ->
                                Text(entry, color = Color(0xFFA1A1AA), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun checkAudioAndListen() {
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startListening() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
        }
        speechLauncher.launch(intent)
    }

    private fun executeVoiceCommand(command: String): String {
        val normalized = command.lowercase(Locale.getDefault())
        return when {
            "كاميرا" in normalized -> {
                startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                "تم فتح الكاميرا"
            }
            "صامت" in normalized -> {
                val audio = getSystemService(AUDIO_SERVICE) as AudioManager
                audio.ringerMode = AudioManager.RINGER_MODE_SILENT
                "تم تفعيل الوضع الصامت"
            }
            "عام" in normalized || "صوت" in normalized -> {
                val audio = getSystemService(AUDIO_SERVICE) as AudioManager
                audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
                "تم تفعيل الوضع العام"
            }
            "يوتيوب" in normalized -> {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")))
                "تم فتح يوتيوب"
            }
            "واتساب" in normalized -> {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/")))
                "تم فتح واتساب"
            }
            "ساعة" in normalized || "وقت" in normalized -> {
                val now = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date())
                "الساعة الآن $now"
            }
            else -> "لم أتعرف على الأمر: $command"
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "zero_utt")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("ar")
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
