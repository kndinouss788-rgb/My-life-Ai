package com.mylifeai.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylifeai.app.alarm.AlarmScheduler
import com.mylifeai.app.companion.CompanionMood
import com.mylifeai.app.companion.CompanionOverlayService
import com.mylifeai.app.companion.RoamingCompanion
import com.mylifeai.app.memory.MemoryNote
import com.mylifeai.app.memory.MemoryStore
import com.mylifeai.app.voice.CompanionVoiceEngine
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var memoryStore: MemoryStore
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var voiceEngine: CompanionVoiceEngine
    private var voiceResultCallback: ((String) -> Unit)? = null
    private var overlayPermissionGranted by mutableStateOf(false)

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val audioPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchSpeechRecognition()
    }
    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {
                voiceResultCallback?.invoke(it)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        memoryStore = MemoryStore(this)
        alarmScheduler = AlarmScheduler(this)
        voiceEngine = CompanionVoiceEngine(this, BuildConfig.VOICE_API_URL)
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFFF6FAFC)) {
                    CompanionHome(
                        memoryStore,
                        alarmScheduler,
                        { onSaved -> chooseAlarm(onSaved) },
                        { requestExactAlarmPermission() },
                        { speak(it) },
                        voiceEngine.isConfigured(),
                        { callback -> listen(callback) },
                        overlayPermissionGranted,
                        { enabled -> toggleOverlay(enabled) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        overlayPermissionGranted = Settings.canDrawOverlays(this)
    }

    private fun toggleOverlay(enabled: Boolean): Boolean {
        val serviceIntent = Intent(this, CompanionOverlayService::class.java)
        if (enabled) {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                return false
            }
            startForegroundService(serviceIntent.setAction(CompanionOverlayService.ACTION_START))
            return true
        }
        stopService(serviceIntent.setAction(CompanionOverlayService.ACTION_STOP))
        return true
    }

    private fun speak(message: String) {
        voiceEngine.speak(message)
    }

    private fun listen(onResult: (String) -> Unit) {
        voiceResultCallback = onResult
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchSpeechRecognition()
        } else {
            audioPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Je t'écoute…")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            speak("Je n'ai pas trouvé de service de reconnaissance vocale sur ce téléphone.")
        }
    }

    private fun chooseAlarm(onSaved: (Int, Int) -> Unit) {
        val (hour, minute) = alarmScheduler.savedTime()
        TimePickerDialog(this, { _, h, m ->
            if (alarmScheduler.schedule(h, m)) onSaved(h, m) else requestExactAlarmPermission()
        }, hour, minute, true).show()
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply { data = Uri.parse("package:$packageName") })
        }
    }

    override fun onDestroy() {
        if (::memoryStore.isInitialized) memoryStore.close()
        if (::voiceEngine.isInitialized) voiceEngine.close()
        super.onDestroy()
    }
}

@Composable
private fun CompanionHome(
    memoryStore: MemoryStore,
    alarmScheduler: AlarmScheduler,
    onChooseAlarm: (((Int, Int) -> Unit) -> Unit),
    onEnableExactAlarm: () -> Unit,
    onSpeak: (String) -> Unit,
    voiceConfigured: Boolean,
    onListen: ((String) -> Unit) -> Unit,
    overlayPermissionGranted: Boolean,
    onToggleOverlay: (Boolean) -> Boolean
) {
    var overlayRunning by remember { mutableStateOf(CompanionOverlayService.isRunning) }
    var noteText by remember { mutableStateOf("") }
    var chatText by remember { mutableStateOf("") }
    var lastHeard by remember { mutableStateOf("Touche le compagnon pour le découvrir.") }
    var mood by remember { mutableStateOf(CompanionMood.IDLE) }
    var savedAlarm by remember { mutableStateOf(alarmScheduler.savedTime()) }
    val notes = remember { mutableStateListOf<MemoryNote>().apply { addAll(memoryStore.all()) } }

    fun reactTo(message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        lastHeard = "Toi : $clean"
        val normalized = clean.lowercase(Locale.ROOT)
        val reply = when {
            listOf("bonjour", "salut", "coucou", "hello").any { normalized.contains(it) } ->
                "Hééé ! Enfin quelqu'un qui vient me voir. Ça va ?"
            normalized.contains("ça va") || normalized.contains("comment vas") ->
                "Je vais bien, je suis littéralement en train de flotter. Et toi ?"
            normalized.contains("merci") ->
                "Avec plaisir ! Mais ne prends pas trop l'habitude, je vais devenir insupportable."
            normalized.contains("ton nom") || normalized.contains("tu t'appelles") ->
                "Pour le moment, je suis ton petit compagnon de MY LIFE AI. Mon nom définitif reste à choisir."
            normalized.contains("fatigu") || normalized.contains("triste") ->
                "Oh… viens, on ralentit un peu. Tu veux me raconter ce qui se passe ?"
            else ->
                "J'ai bien reçu : $clean. Je peux déjà écouter et parler, mais mon intelligence conversationnelle complète est encore en construction."
        }
        lastHeard = "Compagnon : $reply"
        mood = if (normalized.contains("fatigu") || normalized.contains("triste")) CompanionMood.CURIOUS else CompanionMood.TALKING
        onSpeak(reply)
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEAF6FA), Color(0xFFF6FAFC))))
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("MY LIFE AI", color = Color(0xFF294858), fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Spacer(Modifier.height(10.dp))
        RoamingCompanion(
            mood = mood,
            modifier = Modifier.height(190.dp),
            onTap = {
                mood = CompanionMood.HAPPY
                lastHeard = "Compagnon : Hé ! Tu voulais me voir ? 😄"
                onSpeak("Hé ! Tu voulais me voir ?")
            }
        )
        Text(
            when (mood) {
                CompanionMood.HAPPY -> "Oh ! Tu m'as touché 😄"
                CompanionMood.CURIOUS -> "Hmm ? Je t'écoute…"
                CompanionMood.TALKING -> "Attends, je te réponds…"
                CompanionMood.WALKING -> "Je me promène…"
                CompanionMood.SLEEPY -> "Je piquais un petit somme…"
                CompanionMood.SURPRISED -> "Hé ! Doucement !"
                CompanionMood.IDLE -> "Touche-moi, je suis là."
            },
            color = Color(0xFF36596A), fontSize = 14.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(13.dp)) {
                Text(lastHeard, color = Color(0xFF36515F), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = chatText,
                    onValueChange = { chatText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Écris-lui quelque chose…") },
                    maxLines = 2
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { reactTo(chatText); chatText = "" }, enabled = chatText.isNotBlank()) { Text("Envoyer") }
                    Button(onClick = {
                        mood = CompanionMood.CURIOUS
                        onListen { heard -> reactTo(heard) }
                    }) { Text("🎙 Écouter") }
                }
                Text(if (voiceConfigured) "Voix dédiée MY LIFE AI configurée. Conversation IA complète encore en construction." else "Voix dédiée préparée, mais son serveur audio doit encore être raccordé. Aucun TTS du téléphone ne sera utilisé.", fontSize = 10.sp, color = Color(0xFF82949D))
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Ton réveil", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF294858))
                Spacer(Modifier.height(6.dp))
                Text(if (alarmScheduler.isEnabled()) "Programmé : %02d:%02d".format(savedAlarm.first, savedAlarm.second) else "Aucun réveil programmé", color = Color(0xFF607784))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { onChooseAlarm { h, m -> savedAlarm = h to m } }) { Text("Choisir l'heure") }
                    Button(onClick = { alarmScheduler.cancel(); savedAlarm = alarmScheduler.savedTime() }) { Text("Désactiver") }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val desiredState = !overlayRunning
                        if (onToggleOverlay(desiredState)) overlayRunning = desiredState
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            overlayRunning -> "Ranger le compagnon"
                            overlayPermissionGranted -> "Faire vivre le compagnon sur l'écran"
                            else -> "Autoriser le compagnon à flotter"
                        }
                    )
                }
                Text(
                    if (overlayPermissionGranted) "Il se promène au-dessus des applications. Tu peux le toucher ou le faire glisser." else "Android demandera une autorisation spéciale avant d'afficher le compagnon sur les autres applications.",
                    fontSize = 11.sp,
                    color = Color(0xFF82949D)
                )
                Text("L'accès aux alarmes exactes peut être demandé par Android.", fontSize = 11.sp, color = Color(0xFF82949D), modifier = Modifier.clickable { onEnableExactAlarm() }.padding(top = 6.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth().weight(1f, fill = false), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Ma mémoire", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF294858))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(noteText, { noteText = it }, Modifier.fillMaxWidth(), label = { Text("Une chose à retenir…") }, maxLines = 2)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    if (noteText.isNotBlank()) {
                        memoryStore.add(noteText)
                        notes.clear()
                        notes.addAll(memoryStore.all())
                        noteText = ""
                    }
                }, enabled = noteText.isNotBlank()) { Text("Enregistrer dans ma mémoire") }
                LazyColumn(Modifier.height(86.dp)) {
                    items(notes, key = { it.id }) { note ->
                        Row(Modifier.fillMaxWidth().clickable { memoryStore.delete(note.id); notes.remove(note) }.padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(note.text, Modifier.weight(1f), color = Color(0xFF405C69))
                            Text("×", color = Color(0xFFB05A5A), fontSize = 20.sp)
                        }
                    }
                }
                Text("Appuie sur une note pour la supprimer. Données stockées sur ce téléphone.", fontSize = 11.sp, color = Color(0xFF82949D))
            }
        }
    }
}
