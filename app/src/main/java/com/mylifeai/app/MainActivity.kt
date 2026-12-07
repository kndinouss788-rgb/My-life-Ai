package com.mylifeai.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylifeai.app.alarm.AlarmScheduler
import com.mylifeai.app.memory.MemoryNote
import com.mylifeai.app.memory.MemoryStore

class MainActivity : ComponentActivity() {
    private lateinit var memoryStore: MemoryStore
    private lateinit var alarmScheduler: AlarmScheduler
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        memoryStore = MemoryStore(this)
        alarmScheduler = AlarmScheduler(this)
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFFF6FAFC)) {
                    CompanionHome(memoryStore, alarmScheduler, { onSaved -> chooseAlarm(onSaved) }, { requestExactAlarmPermission() })
                }
            }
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
        super.onDestroy()
    }
}

@Composable
private fun CompanionHome(memoryStore: MemoryStore, alarmScheduler: AlarmScheduler, onChooseAlarm: (((Int, Int) -> Unit) -> Unit), onEnableExactAlarm: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var savedAlarm by remember { mutableStateOf(alarmScheduler.savedTime()) }
    val notes = remember { mutableStateListOf<MemoryNote>().apply { addAll(memoryStore.all()) } }
    val transition = rememberInfiniteTransition(label = "companion")
    val bob by transition.animateFloat(-9f, 9f, infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val pulse by transition.animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(1700), RepeatMode.Reverse), label = "pulse")

    Column(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEAF6FA), Color(0xFFF6FAFC)))).padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("MY LIFE AI", color = Color(0xFF294858), fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Spacer(Modifier.height(18.dp))
        Box(Modifier.size(if (expanded) 220.dp else 176.dp).scale(pulse).clickable { expanded = !expanded }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f + bob
                val radius = size.minDimension * 0.39f
                drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFBCEBF4), Color(0xFF6BB6CC)), center = androidx.compose.ui.geometry.Offset(cx, cy), radius = radius * 1.55f), radius * 1.48f, androidx.compose.ui.geometry.Offset(cx, cy))
                drawCircle(Color(0xFF2D6075), radius, androidx.compose.ui.geometry.Offset(cx, cy))
                drawCircle(Color(0xFFB9EAF3), radius * 0.91f, androidx.compose.ui.geometry.Offset(cx - radius * 0.08f, cy - radius * 0.12f))
                drawCircle(Color.White.copy(alpha = 0.5f), radius * 0.22f, androidx.compose.ui.geometry.Offset(cx - radius * 0.35f, cy - radius * 0.42f))
                val eyeY = cy - radius * 0.05f
                drawCircle(Color(0xFF24485A), radius * 0.085f, androidx.compose.ui.geometry.Offset(cx - radius * 0.29f, eyeY))
                drawCircle(Color(0xFF24485A), radius * 0.085f, androidx.compose.ui.geometry.Offset(cx + radius * 0.29f, eyeY))
                drawArc(Color(0xFF24485A), 15f, 150f, false, androidx.compose.ui.geometry.Offset(cx - radius * 0.22f, cy + radius * 0.03f), androidx.compose.ui.geometry.Size(radius * 0.44f, radius * 0.27f), style = Stroke(width = radius * 0.045f, cap = StrokeCap.Round))
            }
        }
        Text(if (expanded) "Eh ! Tu voulais me parler ? 😏" else "Touche-moi pour me réveiller", color = Color(0xFF36596A), fontSize = 14.sp, textAlign = TextAlign.Center)
        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.92f)), shape = RoundedCornerShape(22.dp)) {
                Text("Je suis là. Pour l'instant, je sais garder tes petites notes et programmer ton réveil. Mon cerveau conversationnel complet viendra ensuite.", Modifier.padding(16.dp), color = Color(0xFF36515F), textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(18.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Ton réveil", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF294858))
                Spacer(Modifier.height(6.dp))
                Text(if (alarmScheduler.isEnabled()) "Programmé : %02d:%02d".format(savedAlarm.first, savedAlarm.second) else "Aucun réveil programmé", color = Color(0xFF607784))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { onChooseAlarm { h, m -> savedAlarm = h to m } }) { Text("Choisir l'heure") }
                    Button(onClick = { alarmScheduler.cancel(); savedAlarm = alarmScheduler.savedTime() }) { Text("Désactiver") }
                }
                Text("L'accès aux alarmes exactes peut être demandé par Android.", fontSize = 11.sp, color = Color(0xFF82949D), modifier = Modifier.clickable { onEnableExactAlarm() }.padding(top = 6.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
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
                LazyColumn(Modifier.height(112.dp)) {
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
