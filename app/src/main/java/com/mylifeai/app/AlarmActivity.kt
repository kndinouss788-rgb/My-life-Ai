package com.mylifeai.app

import android.app.Activity
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylifeai.app.alarm.AlarmScheduler
import com.mylifeai.app.voice.CompanionVoiceEngine

class AlarmActivity : ComponentActivity() {
    private lateinit var voiceEngine: CompanionVoiceEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        voiceEngine = CompanionVoiceEngine(this, BuildConfig.VOICE_API_URL)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme {
                var answer by remember { mutableStateOf("") }
                var error by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier.fillMaxSize().background(Color(0xFFF1FAFC)).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("DEBOUUUUT !", fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color(0xFF24556A))
                    Spacer(Modifier.height(18.dp))
                    Text("Hé, dormeur… 😏\nPetit calcul avant de repartir dans tes rêves :", fontSize = 19.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(22.dp))
                    Text("7 + 5 = ?", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(value = answer, onValueChange = { answer = it; error = false }, label = { Text("Ta réponse") })
                    if (error) Text("Même les oreillers savent répondre à ça 😂", color = Color(0xFFB33B3B))
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = { if (answer.trim() == "12") dismissAlarm() else error = true }) { Text("Valider et me réveiller") }
                    Spacer(Modifier.height(28.dp))
                    Text("En cas de bug ou d'urgence, l'arrêt forcé reste disponible depuis Android.", fontSize = 12.sp, color = Color(0xFF667D88), textAlign = TextAlign.Center)
                }
            }
        }
        voiceEngine.speak("Debout, dormeur ! Ton compagnon t'attend. Allez, ouvre les yeux !")
    }

    override fun onDestroy() {
        if (::voiceEngine.isInitialized) voiceEngine.close()
        super.onDestroy()
    }

    private fun dismissAlarm() {
        getSystemService(NotificationManager::class.java).cancel(1909)
        AlarmScheduler(this).cancel()
        setResult(Activity.RESULT_OK)
        finish()
    }

    @Deprecated("Deprecated by Android")
    override fun onBackPressed() {
        // The app keeps the alarm challenge visible; system-level emergency controls remain available.
    }
}
