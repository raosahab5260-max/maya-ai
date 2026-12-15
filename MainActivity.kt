package com.maya.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            MayaApp(onSpeak = { text ->
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "maya_tts")
            })
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}

data class ChatMsg(val isUser: Boolean, val text: String)

@Composable
fun MayaApp(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("maya_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf("home") }
    var drawerOpen by remember { mutableStateOf(false) }
    var apiKey by remember { mutableStateOf(prefs.getString("gemini_key", "") ?: "") }
    var persona by remember { mutableStateOf(prefs.getString("persona", "Friendly") ?: "Friendly") }
    var memories by remember {
        mutableStateOf(listOf("User ko Hinglish me baat karna pasand hai", "Maya AI Android app banana hai"))
    }
    val messages = remember {
        mutableStateListOf(ChatMsg(false, "Namaste dost! Main Maya hoon. Mic dabakar bolo ya neeche likho!"))
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            currentTab = "chat"
            messages.add(ChatMsg(true, spoken))
            scope.launch {
                val reply = askGemini(apiKey, persona, memories, spoken)
                messages.add(ChatMsg(false, reply))
                onSpeak(reply)
            }
        }
    }

    LaunchedEffect(Unit) {
        permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
    }

    val bgBrush = Brush.verticalGradient(listOf(Color(0xFFEEF4FC), Color(0xFFE1EBFA)))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { drawerOpen = !drawerOpen },
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFF3F7FE))
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color(0xFF1E293B))
                }
                Text(
                    text = currentTab.replaceFirstChar { it.uppercase() },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Light,
                    color = Color(0xFF1E293B)
                )
                IconButton(
                    onClick = { currentTab = "accessibility" },
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFF3F7FE))
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = "Alerts", tint = Color(0xFF1E293B))
                }
            }

            // Screen Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                when (currentTab) {
                    "home" -> HomeScreen(
                        onQuickAsk = { q ->
                            currentTab = "chat"
                            messages.add(ChatMsg(true, q))
                            scope.launch {
                                val r = askGemini(apiKey, persona, memories, q)
                                messages.add(ChatMsg(false, r))
                                onSpeak(r)
                            }
                        }
                    )
                    "chat" -> ChatScreen(
                        messages = messages,
                        onSend = { text ->
                            messages.add(ChatMsg(true, text))
                            scope.launch {
                                val r = askGemini(apiKey, persona, memories, text)
                                messages.add(ChatMsg(false, r))
                                onSpeak(r)
                            }
                        }
                    )
                    "yaadein" -> YaadeinScreen(
                        memories = memories,
                        onAdd = { memories = listOf(it) + memories }
                    )
                    "scan" -> ScanScreen()
                    "accessibility" -> AccessibilityScreen(context)
                    "settings" -> SettingsScreen(
                        apiKey = apiKey,
                        persona = persona,
                        onSaveKey = {
                            apiKey = it
                            prefs.edit().putString("gemini_key", it).apply()
                        },
                        onSetPersona = {
                            persona = it
                            prefs.edit().putString("persona", it).apply()
                        }
                    )
                }
            }

            // Bottom 5-Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .shadow(10.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFFF3F7FE))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavBtn("Home", Icons.Default.Home, currentTab == "home") { currentTab = "home" }
                NavBtn("Scan", Icons.Default.QrCodeScanner, currentTab == "scan") { currentTab = "scan" }
                FloatingActionButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                        }
                        try { voiceLauncher.launch(intent) } catch (_: Exception) {}
                    },
                    containerColor = Color(0xFF3B82F6),
                    shape = CircleShape,
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak", tint = Color.White)
                }
                NavBtn("Yaadein", Icons.Default.Psychology, currentTab == "yaadein") { currentTab = "yaadein" }
                NavBtn("Chat", Icons.Default.Chat, currentTab == "chat") { currentTab = "chat" }
            }
        }

        // Slide-Out Side Drawer
        if (drawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x550F172A))
                    .clickable { drawerOpen = false }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(260.dp)
                        .background(Color(0xFFEDF3FC))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Maya AI", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    Text("by The Hunter AI", fontSize = 12.sp, color = Color(0xFF64748B))
                    Spacer(Modifier.height(8.dp))
                    DrawerItem("Home") { currentTab = "home"; drawerOpen = false }
                    DrawerItem("Accessibility") { currentTab = "accessibility"; drawerOpen = false }
                    DrawerItem("Settings (API & Persona)") { currentTab = "settings"; drawerOpen = false }
                    DrawerItem("Yaadein (Memory)") { currentTab = "yaadein"; drawerOpen = false }
                }
            }
        }
    }
}

@Composable
fun NavBtn(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Color(0xFF3B82F6) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) Color.White else Color(0xFF475569), modifier = Modifier.size(20.dp))
        Text(label, fontSize = 10.sp, color = if (active) Color.White else Color(0xFF475569))
    }
}

@Composable
fun DrawerItem(title: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF6F9FF),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(title, modifier = Modifier.padding(14.dp), fontSize = 14.sp, color = Color(0xFF1E293B))
    }
}

@Composable
fun HomeScreen(onQuickAsk: (String) -> Unit) {
    val infinite = rememberInfiniteTransition(label = "orb")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "phase"
    )
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Good afternoon,", fontSize = 14.sp, color = Color(0xFF64748B))
                Text("dost", fontSize = 30.sp, fontWeight = FontWeight.Light, color = Color(0xFF1E293B))
                Text("Sun rahi hai...", fontSize = 12.sp, color = Color(0xFF64748B))
            }
            Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), shadowElevation = 4.dp) {
                Text("⚡ 1 Energy", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
            }
        }

        // Neural Orb Canvas
        Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                for (i in 0 until 36) {
                    val ang = (i / 36f) * 6.283f
                    val len = 64f + sin(phase * 2 + i) * 10f
                    drawLine(
                        color = Color(0x66F43F5E),
                        start = Offset(cx + cos(ang) * 48f, cy + sin(ang) * 48f),
                        end = Offset(cx + cos(ang) * len, cy + sin(ang) * len),
                        strokeWidth = 3f
                    )
                }
                drawCircle(color = Color(0xFF0B0A12), radius = 46f, center = Offset(cx, cy))
                for (j in 0 until 14) {
                    val a = phase + j * 1.1f
                    val r = 12f + (j % 4) * 7f
                    drawCircle(color = Color(0xFFFBBF24), radius = 3f, center = Offset(cx + cos(a) * r, cy + sin(a * 1.2f) * r))
                }
            }
        }

        // Quick Chips
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Gaane", "Padhai", "Journal").forEach { chip ->
                Surface(
                    onClick = { onQuickAsk("$chip ke baare me batao") },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF6F9FF),
                    shadowElevation = 4.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(chip, modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp), fontSize = 12.sp, color = Color(0xFF1E293B))
                }
            }
        }

        // 3 Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoCard("Mausam", "19°", "Clear", Modifier.weight(1f))
            InfoCard("Aaj", "15", "Tue, Dec", Modifier.weight(1f))
            InfoCard("Mood", "Khush", "Josh me", Modifier.weight(1f))
        }

        // Input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFE6EEF9))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Maya se kuchh bhi poochho...", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                singleLine = true
            )
            IconButton(onClick = {
                if (input.isNotBlank()) {
                    onQuickAsk(input.trim())
                    input = ""
                }
            }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFF3B82F6))
            }
        }
    }
}

@Composable
fun InfoCard(title: String, big: String, sub: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFF6F9FF), shadowElevation = 4.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontSize = 10.sp, color = Color(0xFF64748B))
            Text(big, fontSize = 18.sp, fontWeight = FontWeight.Light, color = Color(0xFF1E293B))
            Text(sub, fontSize = 10.sp, color = Color(0xFF64748B))
        }
    }
}

@Composable
fun ChatScreen(messages: List<ChatMsg>, onSend: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.isUser) Color(0xFF3B82F6) else Color(0xFFF6F9FF),
                        shadowElevation = 3.dp,
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.isUser) Color.White else Color(0xFF1E293B),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFE6EEF9))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Maya se kuchh bhi poochho...", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                singleLine = true
            )
            IconButton(onClick = { if (text.isNotBlank()) { onSend(text.trim()); text = "" } }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFF3B82F6))
            }
        }
    }
}

@Composable
fun YaadeinScreen(memories: List<String>, onAdd: (String) -> Unit) {
    var note by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Mere baare me", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = note, onValueChange = { note = it }, placeholder = { Text("Memory likhein") }, modifier = Modifier.weight(1f))
            Button(onClick = { if (note.isNotBlank()) { onAdd(note.trim()); note = "" } }) { Text("Save") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(memories) { m ->
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF6F9FF), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(m, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun ScanScreen() {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0F172A),
        modifier = Modifier.fillMaxSize().padding(bottom = 8.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("MAYA VISION\nCameraX module yahan connect hoga", color = Color(0xFF22D3EE), fontSize = 14.sp)
        }
    }
}

@Composable
fun AccessibilityScreen(context: Context) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFF6F9FF), shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Accessibility Service", fontWeight = FontWeight.SemiBold)
                Text("Maya ko screen padhne aur tap karne ke liye Settings me Accessibility ON karein.", fontSize = 12.sp, color = Color(0xFF64748B))
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                    Text("Accessibility ON karo")
                }
            }
        }
        Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFF6F9FF), shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Battery Optimization", fontWeight = FontWeight.SemiBold)
                Button(onClick = {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
                        val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:" + context.packageName)
                        }
                        context.startActivity(i)
                    }
                }) {
                    Text("Battery Saver se bahar rakhein")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(apiKey: String, persona: String, onSaveKey: (String) -> Unit, onSetPersona: (String) -> Unit) {
    var keyInput by remember { mutableStateOf(apiKey) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Gemini API Key", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value = keyInput, onValueChange = { keyInput = it }, placeholder = { Text("AIzaSy...") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSaveKey(keyInput.trim()) }) { Text("Save Key") }
        Text("Persona: $persona", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onSetPersona("Friendly") }) { Text("Friendly") }
            Button(onClick = { onSetPersona("Caring Dost") }) { Text("Caring Dost") }
        }
    }
}

suspend fun askGemini(apiKey: String, persona: String, memories: List<String>, prompt: String): String =
    withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "Demo mode: Settings me apni free Gemini API key daalein."
        }
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            val sysPrompt = "You are Maya, a warm Hinglish AI assistant ($persona tone). Memories: ${memories.joinToString("; ")}. User: $prompt"
            val body = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sysPrompt)))
                )
            )
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val resp = conn.inputStream.bufferedReader().readText()
            val json = JSONObject(resp)
            json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        } catch (e: Exception) {
            "Network/API error: ${e.localizedMessage ?: "Unknown"}"
        }
    }
