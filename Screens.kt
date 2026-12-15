package com.maya.assistant

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.util.Base64
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun NavBtnV2(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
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
fun DrawerBtn(title: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(18.dp))
            Text(title, fontSize = 13.sp, color = Color(0xFF1E293B))
        }
    }
}

@Composable
fun HomeScreenV2(hasApiKey: Boolean, onOpenSettings: () -> Unit, onQuickAsk: (String) -> Unit) {
    val infinite = rememberInfiniteTransition(label = "orb")
    val phase by infinite.animateFloat(0f, 6.283f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "p")
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.SpaceBetween) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(if (hasApiKey) "Gemini Live Active" else "Demo Mode • API Key Daalein", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1E293B))
                    Text(if (hasApiKey) "Sabhi tools aur AI ready hain" else "Real AI ke liye API Key add karein", fontSize = 10.sp, color = Color(0xFF64748B))
                }
                Text("Setup", color = Color(0xFF3B82F6), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onOpenSettings() })
            }
        }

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

        Box(modifier = Modifier.fillMaxWidth().height(165.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(150.dp)) {
                val cx = size.width / 2f; val cy = size.height / 2f
                for (i in 0 until 40) {
                    val ang = (i / 40f) * 6.283f
                    val len = 58f + sin(phase * 2 + i) * 10f
                    drawLine(Color(0x66F43F5E), Offset(cx + cos(ang) * 44f, cy + sin(ang) * 44f), Offset(cx + cos(ang) * len, cy + sin(ang) * len), 3f)
                }
                drawCircle(Color(0xFF0B0A12), 42f, Offset(cx, cy))
                for (j in 0 until 15) {
                    val a = phase + j * 1.1f; val r = 10f + (j % 4) * 7f
                    drawCircle(Color(0xFFFBBF24), 3f, Offset(cx + cos(a) * r, cy + sin(a * 1.2f) * r))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Gaane", "Padhai", "Journal").forEach { chip ->
                Surface(onClick = { onQuickAsk("$chip ke baare me batao") }, shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), shadowElevation = 4.dp, modifier = Modifier.weight(1f)) {
                    Text(chip, modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp), fontSize = 12.sp, color = Color(0xFF1E293B))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoCardV2("Mausam", "19°", "Clear", Modifier.weight(1f))
            InfoCardV2("Aaj", "15", "Tue, Dec", Modifier.weight(1f))
            InfoCardV2("Mood", "Khush", "Josh me", Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFE6EEF9)).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = input, onValueChange = { input = it },
                placeholder = { Text("Maya se kuchh bhi poochho...", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                singleLine = true
            )
            IconButton(onClick = { if (input.isNotBlank()) { onQuickAsk(input.trim()); input = "" } }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFF3B82F6))
            }
        }
    }
}

@Composable
fun InfoCardV2(title: String, big: String, sub: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFF6F9FF), shadowElevation = 4.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontSize = 10.sp, color = Color(0xFF64748B))
            Text(big, fontSize = 18.sp, fontWeight = FontWeight.Light, color = Color(0xFF1E293B))
            Text(sub, fontSize = 10.sp, color = Color(0xFF64748B))
        }
    }
}

@Composable
fun ChatScreenV2(messages: List<ChatMsg>, onClear: () -> Unit, onSend: (String) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("● Maya live hai", fontSize = 11.sp, color = Color(0xFF10B981))
            Text("Clear", fontSize = 11.sp, color = Color(0xFF64748B), modifier = Modifier.clickable { onClear() })
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { msg ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start) {
                    Surface(shape = RoundedCornerShape(18.dp), color = if (msg.isUser) Color(0xFF3B82F6) else Color(0xFFF6F9FF), shadowElevation = 3.dp, modifier = Modifier.widthIn(max = 285.dp)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(msg.text, color = if (msg.isUser) Color.White else Color(0xFF1E293B), fontSize = 13.sp)
                            if (!msg.isUser) {
                                Text("Copy", fontSize = 10.sp, color = Color(0xFF64748B), modifier = Modifier.padding(top = 6.dp).clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("maya", msg.text))
                                })
                            }
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFE6EEF9)).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text("Maya se kuchh bhi poochho...", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                singleLine = true
            )
            IconButton(onClick = { if (text.isNotBlank()) { onSend(text.trim()); text = "" } }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFF3B82F6))
            }
        }
    }
}

@Composable
fun CameraVisionScreen(apiKey: String, onResult: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var useBackCam by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Camera ready — Capture dabakar poochein 'kya dikh raha hai?'") }
    val imageCapture = remember { ImageCapture.Builder().build() }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    }
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                            val selector = if (useBackCam) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        } catch (e: Exception) {
                            statusText = "Camera permission Settings se allow karein."
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("● MAYA VISION", color = Color(0xFF22D3EE), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(if (useBackCam) "BACK CAM" else "FRONT CAM", color = Color(0xFF22D3EE), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Row(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { useBackCam = !useBackCam }, modifier = Modifier.clip(CircleShape).background(Color(0x66000000))) {
                    Icon(Icons.Default.FlipCameraAndroid, contentDescription = "Flip", tint = Color.White)
                }
                Button(
                    onClick = {
                        statusText = "Analyzing frame..."
                        imageCapture.takePicture(ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val bmp = image.toBitmap()
                                image.close()
                                val baos = ByteArrayOutputStream()
                                bmp.compress(Bitmap.CompressFormat.JPEG, 70, baos)
                                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                                scope.launch {
                                    val ans = askGeminiVision(apiKey, b64)
                                    statusText = ans
                                    onResult(ans)
                                }
                            }
                            override fun onError(exc: ImageCaptureException) {
                                statusText = "Capture failed: ${exc.message}"
                            }
                        })
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier.size(62.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Scan", tint = Color(0xFF3B82F6))
                }
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), modifier = Modifier.fillMaxWidth()) {
            Text(statusText, modifier = Modifier.padding(12.dp), fontSize = 12.sp, color = Color(0xFF1E293B))
        }
    }
}

@Composable
fun YaadeinScreenV2(memories: List<String>, onAdd: (String) -> Unit, onRunSkill: (String) -> Unit) {
    val context = LocalContext.current
    var note by remember { mutableStateOf("") }
    var backupMsg by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Mere baare me", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = note, onValueChange = { note = it }, placeholder = { Text("Memory likhein") }, modifier = Modifier.weight(1f))
            Button(onClick = { if (note.isNotBlank()) { onAdd(note.trim()); note = "" } }) { Text("Save") }
        }
        memories.forEach { m ->
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF6F9FF), shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Text(m, modifier = Modifier.padding(12.dp), fontSize = 12.sp)
            }
        }
        Text("Sikhe hue tasks", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
        listOf("gemini se poochho", "chatgpt se poochho", "gemini video", "gemini image").forEach { sk ->
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF6F9FF), shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(sk, fontSize = 13.sp)
                    Text("▶ Chalao", color = Color(0xFF3B82F6), fontSize = 12.sp, modifier = Modifier.clickable { onRunSkill(sk) })
                }
            }
        }
        Button(onClick = {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("maya_backup", memories.joinToString(" | ")))
            backupMsg = "Memories clipboard par backup ho gayi (API key excluded)!"
        }, modifier = Modifier.fillMaxWidth()) { Text("Backup Memories (Copy)") }
        if (backupMsg.isNotBlank()) Text(backupMsg, fontSize = 11.sp, color = Color(0xFF10B981))
    }
}

@Composable
fun SmartHomeScreen(devices: List<SmartDevice>, onToggle: (String) -> Unit, onAllOff: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Maya Home Box", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Button(onClick = onAllOff) { Text("All Off") }
        }
        devices.forEach { d ->
            Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(d.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(d.room, fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                    Switch(checked = d.on, onCheckedChange = { onToggle(d.id) })
                }
            }
        }
    }
}

@Composable
fun GamesScreen() {
    var gameLog by remember { mutableStateOf("Ludo, Chess, Snake & Ladder ya Carrom chunein!") }
    var dice by remember { mutableStateOf(1) }
    Column(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xFF131129)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("GAME ZONE", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { dice = Random.nextInt(1, 7); gameLog = "Ludo: Aapka dice aaya $dice!" }, modifier = Modifier.weight(1f)) { Text("Play Ludo") }
            Button(onClick = { gameLog = "Chess: Maya ne e4 chala, ab aapki baari!" }, modifier = Modifier.weight(1f)) { Text("Play Chess") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { dice = Random.nextInt(1, 7); gameLog = "Snake & Ladder: $dice aaya!" }, modifier = Modifier.weight(1f)) { Text("Saanp Seedhi") }
            Button(onClick = { gameLog = "Carrom: Striker ready hai!" }, modifier = Modifier.weight(1f)) { Text("Carrom") }
        }
        Surface(color = Color(0x22FFFFFF), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Text(gameLog, color = Color(0xFF67E8F9), modifier = Modifier.padding(14.dp), fontSize = 13.sp)
        }
    }
}

@Composable
fun TerminalScreen() {
    var cmd by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("maya@termux:~$ _\nCommands: help, screen, status, clear") }
    Column(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xFF0B0F17)).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(output, color = Color(0xFF34D399), fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = cmd, onValueChange = { cmd = it },
                placeholder = { Text("command likhein...", color = Color.Gray, fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color(0xFF161E2E), unfocusedContainerColor = Color(0xFF161E2E), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
            IconButton(onClick = {
                val c = cmd.trim(); cmd = ""
                if (c == "clear") output = "maya@termux:~$ _"
                else if (c == "screen") output += "\n$ screen\n" + (MayaAccessibilityService.lastScreenText.ifBlank { "Accessibility ON karein screen padhne ke liye." })
                else if (c == "help") output += "\n$ help\nCommands: help, screen, status, clear"
                else output += "\n$ $c\nExecuted OK"
            }) { Icon(Icons.Default.Send, contentDescription = null, tint = Color(0xFF34D399)) }
        }
    }
}

@Composable
fun WhatsAppAlertsScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Messages & WhatsApp Alerts", fontWeight = FontWeight.SemiBold)
        Text("OTP/verification codes automatically hide kiye jaate hain.", fontSize = 11.sp, color = Color(0xFF64748B))
        if (MayaNotificationListener.recentAlerts.isEmpty()) {
            Text("Abhi koi naya WhatsApp alert nahi aaya hai.", fontSize = 12.sp)
        } else {
            MayaNotificationListener.recentAlerts.forEach { a ->
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF6F9FF), modifier = Modifier.fillMaxWidth()) {
                    Text(a, modifier = Modifier.padding(12.dp), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ConnectorsScreen(prefs: SharedPreferences) {
    var ghToken by remember { mutableStateOf(prefs.getString("gh_token", "") ?: "") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Connectors", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value = ghToken, onValueChange = { ghToken = it }, label = { Text("GitHub / Notion Token") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { prefs.edit().putString("gh_token", ghToken).apply() }) { Text("Save Connector") }
        listOf("Google Drive", "GitHub", "Vercel", "Notion", "Telegram", "Todoist", "GitLab", "Linear").forEach { name ->
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF6F9FF), modifier = Modifier.fillMaxWidth()) {
                Text(name, modifier = Modifier.padding(14.dp), fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun AccessibilityScreenV2(context: Context) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (MayaAccessibilityService.instance != null) "Accessibility chalu hai" else "Accessibility band hai", fontWeight = FontWeight.SemiBold)
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Accessibility Settings Kholen") }
                Button(onClick = { MayaAccessibilityService.isPausedForPayment = !MayaAccessibilityService.isPausedForPayment }) {
                    Text(if (MayaAccessibilityService.isPausedForPayment) "Payment Pause: ON" else "Payment App ke liye Pause karein")
                }
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF6F9FF), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notification & Battery", fontWeight = FontWeight.SemiBold)
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("WhatsApp Notification Access") }
                Button(onClick = {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply { data = Uri.parse("package:" + context.packageName) })
                    }
                }) { Text("Battery Optimization Hatayein") }
            }
        }
    }
}

@Composable
fun RulesScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Maya ke rules", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        listOf(
            "1. OTP aur bank passwords kabhi read ya save nahi kiye jaate.",
            "2. Payment apps (Paytm, PhonePe, GPay) par Accessibility auto-pause hoti hai.",
            "3. API keys sirf aapke phone me local storage me rehti hain."
        ).forEach { rule ->
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF6F9FF), modifier = Modifier.fillMaxWidth()) {
                Text(rule, modifier = Modifier.padding(12.dp), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun SettingsScreenV2(apiKey: String, persona: String, appPin: String, onSaveKey: (String) -> Unit, onSetPersona: (String) -> Unit, onSavePin: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var k by remember { mutableStateOf(apiKey) }
    var p by remember { mutableStateOf(appPin) }
    var testStatus by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Gemini API Key", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value = k, onValueChange = { k = it }, placeholder = { Text("AIzaSy...") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                onSaveKey(k.trim())
                testStatus = "Key saved! Testing..."
                scope.launch {
                    val res = askGeminiText(k.trim(), "Friendly", emptyList(), "Say OK in 2 words")
                    testStatus = if (res.startsWith("API Error") || res.startsWith("Network Error")) res else "Connected! Maya reply: $res"
                }
            }, modifier = Modifier.weight(1f)) { Text("Save & Test API") }
        }
        if (testStatus.isNotBlank()) Text(testStatus, fontSize = 11.sp, color = Color(0xFF3B82F6))

        Text("Persona Mode ($persona)", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onSetPersona("Friendly") }) { Text("Friendly") }
            Button(onClick = { onSetPersona("Romantic") }) { Text("Romantic") }
        }

        Text("App Lock PIN", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value = p, onValueChange = { p = it }, placeholder = { Text("4-digit PIN (khali = OFF)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = { onSavePin(p.trim()) }) { Text("Save PIN") }
    }
}

@Composable
fun AboutScreenV2() {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(48.dp))
        Text("Maya v2.0", fontSize = 24.sp, fontWeight = FontWeight.Light)
        Text("Powered by Gemini Live & CameraX", fontSize = 12.sp, color = Color(0xFF64748B))
    }
}
