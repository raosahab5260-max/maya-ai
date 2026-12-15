package com.maya.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            MayaAppV2(onSpeak = { text ->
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
data class SmartDevice(val id: String, val name: String, val room: String, val on: Boolean)

@Composable
fun MayaAppV2(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("maya_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf("home") }
    var drawerOpen by remember { mutableStateOf(false) }
    var apiKey by remember { mutableStateOf(prefs.getString("gemini_key", "") ?: "") }
    var persona by remember { mutableStateOf(prefs.getString("persona", "Friendly") ?: "Friendly") }
    var appPin by remember { mutableStateOf(prefs.getString("app_pin", "") ?: "") }
    var isLocked by remember { mutableStateOf(appPin.isNotBlank()) }
    var pinEntry by remember { mutableStateOf("") }

    var memories by remember {
        mutableStateOf(listOf("User ko Hindi aur Hinglish me baat karna pasand hai", "Maya AI app banana hai"))
    }
    var devices by remember {
        mutableStateOf(
            listOf(
                SmartDevice("bed_light", "Bedroom Light", "Bedroom", false),
                SmartDevice("bed_fan", "Bedroom Fan", "Bedroom", true),
                SmartDevice("living_light", "Living Room Light", "Hall", false),
                SmartDevice("ac", "Room AC", "Bedroom", false)
            )
        )
    }
    val messages = remember {
        mutableStateListOf(ChatMsg(false, "Namaste dost! Main Maya hoon. Mic dabakar bolo ya neeche likho!"))
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    fun handleCommand(prompt: String) {
        val low = prompt.lowercase()
        var localReply: String? = null
        if (low.contains("bedroom light") && (low.contains("on") || low.contains("chalu"))) {
            devices = devices.map { if (it.id == "bed_light") it.copy(on = true) else it }
            localReply = "Done! Bedroom Light ON kar di hai."
        } else if (low.contains("bedroom light") && (low.contains("off") || low.contains("band"))) {
            devices = devices.map { if (it.id == "bed_light") it.copy(on = false) else it }
            localReply = "Theek hai, Bedroom Light OFF kar di hai."
        } else if (low.contains("good night") || low.contains("sab band")) {
            devices = devices.map { it.copy(on = false) }
            localReply = "Good Night! Sabhi devices band kar diye gaye hain."
        }

        if (localReply != null) {
            messages.add(ChatMsg(false, localReply))
            onSpeak(localReply)
            return
        }

        scope.launch {
            val reply = askGeminiText(apiKey, persona, memories, prompt)
            messages.add(ChatMsg(false, reply))
            onSpeak(reply)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            currentTab = "chat"
            messages.add(ChatMsg(true, spoken))
            handleCommand(spoken)
        }
    }

    LaunchedEffect(Unit) {
        permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
    }

    if (isLocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFEEF4FC), Color(0xFFDCE8FA)))),
            contentAlignment = Alignment.Center
        ) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFFF6F9FF), shadowElevation = 8.dp, modifier = Modifier.padding(24.dp)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(40.dp))
                    Text("Maya App Lock", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = pinEntry, onValueChange = { pinEntry = it }, label = { Text("PIN daalein") }, singleLine = true)
                    Button(onClick = { if (pinEntry == appPin) isLocked = false }) { Text("Unlock") }
                }
            }
        }
        return
    }

    val rainbowBorder = Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFFC084FC), Color(0xFFF472B6), Color(0xFF34D399)))
    val bgBrush = Brush.verticalGradient(listOf(Color(0xFFEEF4FC), Color(0xFFE1EBFA)))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .border(3.dp, rainbowBorder, RoundedCornerShape(0.dp))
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
                    modifier = Modifier.size(42.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Color(0xFFF3F7FE))
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color(0xFF1E293B))
                }
                Text(
                    text = when (currentTab) {
                        "home" -> "Maya"
                        "scan" -> "Scanner"
                        "smarthome" -> "Maya Home"
                        "games" -> "Games with Maya"
                        "whatsapp" -> "Messages & WhatsApp"
                        "rules" -> "Maya ke rules"
                        else -> currentTab.replaceFirstChar { it.uppercase() }
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Light,
                    color = Color(0xFF1E293B)
                )
                IconButton(
                    onClick = { currentTab = "whatsapp" },
                    modifier = Modifier.size(42.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Color(0xFFF3F7FE))
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = "Alerts", tint = Color(0xFF1E293B))
                }
            }

            // Screen Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                when (currentTab) {
                    "home" -> HomeScreenV2(
                        hasApiKey = apiKey.isNotBlank(),
                        onOpenSettings = { currentTab = "settings" },
                        onQuickAsk = { q ->
                            currentTab = "chat"
                            messages.add(ChatMsg(true, q))
                            handleCommand(q)
                        }
                    )
                    "chat" -> ChatScreenV2(
                        messages = messages,
                        onClear = { messages.clear(); messages.add(ChatMsg(false, "Chat clear ho gayi!")) },
                        onSend = { text ->
                            messages.add(ChatMsg(true, text))
                            handleCommand(text)
                        }
                    )
                    "scan" -> CameraVisionScreen(apiKey = apiKey, onResult = { visionText ->
                        currentTab = "chat"
                        messages.add(ChatMsg(true, "Camera Scan: Kya dikh raha hai?"))
                        messages.add(ChatMsg(false, visionText))
                        onSpeak(visionText)
                    })
                    "yaadein" -> YaadeinScreenV2(
                        memories = memories,
                        onAdd = { memories = listOf(it) + memories },
                        onRunSkill = { skill ->
                            currentTab = "chat"
                            messages.add(ChatMsg(true, "$skill chalao"))
                            handleCommand(skill)
                        }
                    )
                    "smarthome" -> SmartHomeScreen(
                        devices = devices,
                        onToggle = { id -> devices = devices.map { if (it.id == id) it.copy(on = !it.on) else it } },
                        onAllOff = { devices = devices.map { it.copy(on = false) } }
                    )
                    "games" -> GamesScreen()
                    "terminal" -> TerminalScreen()
                    "whatsapp" -> WhatsAppAlertsScreen()
                    "connectors" -> ConnectorsScreen(prefs)
                    "accessibility" -> AccessibilityScreenV2(context)
                    "rules" -> RulesScreen()
                    "settings" -> SettingsScreenV2(
                        apiKey = apiKey,
                        persona = persona,
                        appPin = appPin,
                        onSaveKey = { apiKey = it; prefs.edit().putString("gemini_key", it).apply() },
                        onSetPersona = { persona = it; prefs.edit().putString("persona", it).apply() },
                        onSavePin = { appPin = it; prefs.edit().putString("app_pin", it).apply() }
                    )
                    "about" -> AboutScreenV2()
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
                NavBtnV2("Home", Icons.Default.Home, currentTab == "home") { currentTab = "home" }
                NavBtnV2("Scan", Icons.Default.QrCodeScanner, currentTab == "scan") { currentTab = "scan" }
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
                NavBtnV2("Yaadein", Icons.Default.Psychology, currentTab == "yaadein") { currentTab = "yaadein" }
                NavBtnV2("Chat", Icons.Default.Chat, currentTab == "chat") { currentTab = "chat" }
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
                        .width(270.dp)
                        .background(Color(0xFFEDF3FC))
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Maya", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    Text("by The Hunter AI · v2.0", fontSize = 11.sp, color = Color(0xFF64748B))
                    Spacer(Modifier.height(4.dp))
                    DrawerBtn("Home", Icons.Default.Home) { currentTab = "home"; drawerOpen = false }
                    DrawerBtn("Maya Home (Smart Home)", Icons.Default.Lightbulb) { currentTab = "smarthome"; drawerOpen = false }
                    DrawerBtn("Games with Maya", Icons.Default.SportsEsports) { currentTab = "games"; drawerOpen = false }
                    DrawerBtn("Terminal (maya@termux)", Icons.Default.Terminal) { currentTab = "terminal"; drawerOpen = false }
                    DrawerBtn("Messages & WhatsApp", Icons.Default.Message) { currentTab = "whatsapp"; drawerOpen = false }
                    DrawerBtn("Connectors (GitHub, Drive)", Icons.Default.Hub) { currentTab = "connectors"; drawerOpen = false }
                    DrawerBtn("Accessibility & Battery", Icons.Default.Accessibility) { currentTab = "accessibility"; drawerOpen = false }
                    DrawerBtn("Maya ke rules", Icons.Default.Shield) { currentTab = "rules"; drawerOpen = false }
                    DrawerBtn("Settings & API Key", Icons.Default.Settings) { currentTab = "settings"; drawerOpen = false }
                    DrawerBtn("About Maya", Icons.Default.Info) { currentTab = "about"; drawerOpen = false }
                }
            }
        }
    }
}

suspend fun askGeminiText(apiKey: String, persona: String, memories: List<String>, prompt: String): String =
    withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "Demo mode: Settings me apni free Gemini API key daalein."
        }
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
            }
            val sysPrompt = "You are Maya, a warm Hinglish AI assistant ($persona mode). Memories: ${memories.joinToString("; ")}. User: $prompt"
            val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sysPrompt)))))
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            if (code !in 200..299) {
                val errMsg = try { JSONObject(resp).getJSONObject("error").getString("message") } catch (_: Exception) { "HTTP $code" }
                return@withContext "API Error: $errMsg"
            }
            JSONObject(resp).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        } catch (e: Exception) {
            "Network Error: ${e.localizedMessage ?: "Internet check karein"}"
        }
    }

suspend fun askGeminiVision(apiKey: String, base64Jpeg: String): String =
    withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "Camera frame capture ho gaya! Asli AI vision ke liye Settings me Gemini API key daalein."
        }
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 25000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
            }
            val parts = JSONArray()
                .put(JSONObject().put("text", "Is photo me kya dikh raha hai? Short aur natural Hinglish me batao."))
                .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", base64Jpeg)))
            val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            if (code !in 200..299) {
                val errMsg = try { JSONObject(resp).getJSONObject("error").getString("message") } catch (_: Exception) { "HTTP $code" }
                return@withContext "Vision API Error: $errMsg"
            }
            JSONObject(resp).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        } catch (e: Exception) {
            "Vision Error: ${e.localizedMessage ?: "Try again"}"
        }
    }
