package com.forkt.gfx

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.net.Uri
import android.view.Choreographer
import android.provider.Settings
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.sqrt

private val Bg = Color(0xFF090D13)
private val Panel = Color(0xFF141C27)
private val Panel2 = Color(0xFF1B2633)
private val Accent = Color(0xFFB7F36B)
private val Muted = Color(0xFF91A0B2)
private val Danger = Color(0xFFFF826F)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Bg.toArgb()
        window.navigationBarColor = Bg.toArgb()
        setContent { GfxApp() }
    }
}

data class DeviceStats(
    val ramUsed: Long, val ramTotal: Long, val storageFree: Long, val storageTotal: Long,
    val battery: Int, val batteryTemp: Float, val thermal: String, val cpuCores: Int,
    val refreshRate: Float, val gles: String, val vulkan: Boolean
)
data class GameApp(val name: String, val packageName: String, val icon: Drawable?)
data class GraphicsProfile(val quality: String, val resolution: Int, val shadow: String, val api: String, val fps: Int)

private val defaults = GraphicsProfile("Balanced", 100, "Medium", "Auto", 60)

@Composable
fun GfxApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("gfx-tools", Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(0) }
    var language by remember { mutableStateOf(prefs.getString("language", "id") ?: "id") }
    var onboarding by remember { mutableStateOf(!prefs.getBoolean("onboarded", false)) }
    var stats by remember { mutableStateOf(readStats(context)) }
    var selectedProfile by remember { mutableStateOf(prefs.getString("profile", "Balanced") ?: "Balanced") }
    var selectedGame by remember { mutableStateOf("") }
    var games by remember { mutableStateOf(emptyList<GameApp>()) }
    var fps by remember { mutableIntStateOf(0) }
    var benchmark by remember { mutableStateOf("") }
    var runningBenchmark by remember { mutableStateOf(false) }
    var resolution by remember { mutableFloatStateOf(100f) }
    var shadow by remember { mutableStateOf("Medium") }
    var api by remember { mutableStateOf("Auto") }
    var targetFps by remember { mutableIntStateOf(60) }
    var quality by remember { mutableStateOf("Balanced") }
    val id = language == "id"
    fun saveProfile() {
        prefs.edit().putString("profile", quality).putInt("res_$selectedGame", resolution.toInt())
            .putString("shadow_$selectedGame", shadow).putString("api_$selectedGame", api)
            .putInt("fps_$selectedGame", targetFps).putString("quality_$selectedGame", quality).apply()
        selectedProfile = quality
    }

    LaunchedEffect(Unit) { games = loadGames(context.packageManager, context.packageName) }
    LaunchedEffect(Unit) {
        while (true) { stats = readStats(context); delay(2000) }
    }
    LaunchedEffect(selectedGame) {
        resolution = prefs.getInt("res_$selectedGame", 100).toFloat()
        shadow = prefs.getString("shadow_$selectedGame", "Medium") ?: "Medium"
        api = prefs.getString("api_$selectedGame", "Auto") ?: "Auto"
        targetFps = prefs.getInt("fps_$selectedGame", 60)
        quality = prefs.getString("quality_$selectedGame", "Balanced") ?: "Balanced"
    }
    LaunchedEffect(Unit) {
        val choreographer = Choreographer.getInstance()
        var last = 0L
        var frames = 0
        var start = SystemClock.elapsedRealtime()
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                frames++
                val now = SystemClock.elapsedRealtime()
                if (now - start >= 1000) { fps = frames; frames = 0; start = now }
                last = frameTimeNanos
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        try { while (true) delay(1000) } finally { choreographer.removeFrameCallback(callback) }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = Accent,
        onPrimary = Color(0xFF15200B), onBackground = Color.White, onSurface = Color.White, secondary = Muted)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel, contentColor = Accent) {
                val labels = if (id) listOf("Ringkas", "Profil", "Game", "Lab", "About") else listOf("Home", "Profiles", "Games", "Lab", "About")
                val icons = listOf(Icons.Default.Dashboard, Icons.Default.Tune, Icons.Default.SportsEsports, Icons.Default.Speed, Icons.Default.Info)
                labels.forEachIndexed { index, label -> NavigationBarItem(selected = tab == index, onClick = { tab = index },
                    icon = { Icon(icons[index], null) }, label = { Text(label, fontSize = 10.sp) }) }
            }
        }) { padding ->
            when (tab) {
                0 -> HomeScreen(stats, selectedProfile, fps, id, Modifier.padding(padding)) { stats = readStats(context) }
                1 -> ProfileScreen(games, selectedGame, { selectedGame = it }, quality, { quality = it }, resolution,
                    { resolution = it }, shadow, { shadow = it }, api, { api = it }, targetFps, { targetFps = it }, id,
                    Modifier.padding(padding), ::saveProfile)
                2 -> GamesScreen(games, selectedGame, { selectedGame = it }, id, Modifier.padding(padding))
                3 -> LabScreen(stats, fps, benchmark, runningBenchmark, id, Modifier.padding(padding),
                    { runningBenchmark = true; benchmark = if (id) "Sedang menguji CPU…" else "Running CPU test…"; runBenchmark { score -> benchmark = score; runningBenchmark = false } },
                    { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) })
                else -> AboutScreen(id, language) { next -> language = next; prefs.edit().putString("language", next).apply() }
            }
        }
    }
    if (onboarding) AlertDialog(onDismissRequest = {}, containerColor = Panel,
        title = { Text(if (id) "Selamat datang di GFX Tools" else "Welcome to GFX Tools", fontWeight = FontWeight.Bold) },
        text = { Column { Text(if (id) "Monitor perangkat dan susun profil grafis untuk setiap game. Pengaturan grafis diterapkan manual di dalam game." else "Monitor your device and create per-game graphics profiles. Apply graphics settings manually inside each game.", color = Muted); Spacer(Modifier.height(14.dp)); Text("Language / Bahasa", color = Accent); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(selected = language == "id", onClick = { language = "id" }, label = { Text("Indonesia") }); FilterChip(selected = language == "en", onClick = { language = "en" }, label = { Text("English") }) } } },
        confirmButton = { TextButton(onClick = { onboarding = false; prefs.edit().putBoolean("onboarded", true).putString("language", language).apply() }) { Text(if (id) "Mulai" else "Get started", color = Accent) } })
}

@Composable private fun Page(modifier: Modifier = Modifier, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val scrollModifier = if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier
    Column(modifier.fillMaxSize().background(Bg).then(scrollModifier).padding(horizontal = 18.dp, vertical = 16.dp), content = content)
}
@Composable private fun Heading(title: String, subtitle: String) { Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(4.dp)); Text(subtitle, color = Muted, fontSize = 12.sp) }
@Composable private fun Section(title: String) { Spacer(Modifier.height(20.dp)); Text(title.uppercase(), color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp); Spacer(Modifier.height(9.dp)) }
@Composable private fun PanelCard(content: @Composable ColumnScope.() -> Unit) { Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) { Column(Modifier.fillMaxWidth().padding(16.dp), content = content) } }

@Composable fun HomeScreen(s: DeviceStats, profile: String, fps: Int, id: Boolean, modifier: Modifier = Modifier, refresh: () -> Unit) {
    Page(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("FORKT GFX", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp); Heading(if (id) "Ringkasan perangkat" else "Device overview", if (id) "Status perangkat diperbarui otomatis" else "Live device health and performance") }; IconButton(onClick = refresh) { Icon(Icons.Default.Refresh, null, tint = Accent) } }
        Spacer(Modifier.height(16.dp))
        PanelCard { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(if (id) "PROFIL AKTIF" else "ACTIVE PROFILE", color = Muted, fontSize = 10.sp); Text(profile, fontSize = 24.sp, fontWeight = FontWeight.Bold); Text(if (id) "Profil rekomendasi lokal" else "Local recommendation profile", color = Muted, fontSize = 11.sp) }; Icon(Icons.Default.Tune, null, tint = Accent, modifier = Modifier.size(32.dp)) } }
        Section(if (id) "Pemantauan real-time" else "Real-time monitoring")
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { Metric("RAM", "${percent(s.ramUsed, s.ramTotal)}%", "${fmt(s.ramUsed)} / ${fmt(s.ramTotal)}", Modifier.weight(1f)); Metric(if (id) "Baterai" else "Battery", "${s.battery}%", "${s.batteryTemp}°C", Modifier.weight(1f)) }
        Spacer(Modifier.height(9.dp)); Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { Metric("FPS", if (fps > 0) "$fps" else "—", if (id) "FPS UI aplikasi" else "App UI frame rate", Modifier.weight(1f)); Metric(if (id) "Penyimpanan" else "Storage", fmt(s.storageFree), if (id) "tersedia" else "available", Modifier.weight(1f)) }
        Section(if (id) "Kondisi perangkat" else "Device health")
        PanelCard {
            HealthLine(if (id) "Status termal" else "Thermal state", s.thermal, if (s.thermal.contains("Severe") || s.thermal.contains("Critical") || s.thermal.contains("Emergency") || s.thermal.contains("Kritis")) Danger else Accent)
            Divider(color = Panel2, modifier = Modifier.padding(vertical = 10.dp)); HealthLine("CPU", "${s.cpuCores} ${if (id) "core" else "cores"}", Color.White)
            Divider(color = Panel2, modifier = Modifier.padding(vertical = 10.dp)); HealthLine("GPU API", "${if (s.vulkan) "Vulkan" else "OpenGL ES"} · GLES ${s.gles}", Color.White)
            Divider(color = Panel2, modifier = Modifier.padding(vertical = 10.dp)); HealthLine(if (id) "Refresh layar" else "Display refresh", "${s.refreshRate.toInt()} Hz", Color.White)
        }
        if (s.batteryTemp >= 42f || s.thermal.contains("Severe") || s.thermal.contains("Critical") || s.thermal.contains("Kritis")) { Spacer(Modifier.height(12.dp)); Surface(color = Danger.copy(alpha = .13f), shape = RoundedCornerShape(14.dp)) { Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Warning, null, tint = Danger); Spacer(Modifier.width(9.dp)); Text(if (id) "Perangkat panas. Hentikan sesi berat dan biarkan perangkat mendingin." else "Device is hot. Stop intensive tasks and let it cool down.", color = Danger, fontSize = 12.sp) } } }
    }
}
@Composable private fun Metric(title: String, value: String, detail: String, modifier: Modifier = Modifier) { Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp)) { Column(Modifier.padding(13.dp)) { Text(title, color = Muted, fontSize = 10.sp); Spacer(Modifier.height(6.dp)); Text(value, fontSize = 21.sp, fontWeight = FontWeight.Bold); Text(detail, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } } }
@Composable private fun HealthLine(label: String, value: String, tint: Color) { Row(verticalAlignment = Alignment.CenterVertically) { Text(label, color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f)); Text(value, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ProfileScreen(games: List<GameApp>, selectedGame: String, onGame: (String) -> Unit, quality: String, onQuality: (String) -> Unit, resolution: Float, onResolution: (Float) -> Unit, shadow: String, onShadow: (String) -> Unit, api: String, onApi: (String) -> Unit, fps: Int, onFps: (Int) -> Unit, id: Boolean, modifier: Modifier = Modifier, save: () -> Unit) {
    Page(modifier) {
        Heading(if (id) "Profil grafis" else "Graphics profiles", if (id) "Atur rekomendasi berbeda untuk tiap game" else "Tune a separate recommendation for each game")
        Section(if (id) "Pilih game" else "Select game")
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) { OutlinedTextField(value = games.firstOrNull { it.packageName == selectedGame }?.name ?: if (id) "Profil umum" else "Global profile", onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), colors = fieldColors()); ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { DropdownMenuItem(text = { Text(if (id) "Profil umum" else "Global profile") }, onClick = { onGame(""); expanded = false }); games.forEach { game -> DropdownMenuItem(text = { Text(game.name) }, onClick = { onGame(game.packageName); expanded = false }) } } }
        Section(if (id) "Kualitas grafis" else "Graphics quality")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("Smooth", "Balanced", "HD", "Ultra").forEach { FilterChip(selected = quality == it, onClick = { onQuality(it) }, label = { Text(it, fontSize = 11.sp) }) } }
        Section(if (id) "Resolusi render (rekomendasi)" else "Render resolution (recommendation)")
        PanelCard { Text("${resolution.toInt()}%", fontSize = 23.sp, fontWeight = FontWeight.Bold); Slider(value = resolution, onValueChange = onResolution, valueRange = 50f..100f, steps = 9); Text(if (id) "Nilai panduan untuk diatur pada menu game. Tidak mengubah resolusi sistem." else "Guidance for the in-game setting. Does not change system resolution.", color = Muted, fontSize = 11.sp) }
        Section(if (id) "Kualitas bayangan" else "Shadow quality")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("Off", "Low", "Medium", "High").forEach { FilterChip(selected = shadow == it, onClick = { onShadow(it) }, label = { Text(it, fontSize = 11.sp) }) } }
        Section(if (id) "API grafis" else "Graphics API")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("Auto", "Vulkan", "OpenGL ES").forEach { FilterChip(selected = api == it, onClick = { onApi(it) }, label = { Text(it, fontSize = 11.sp) }) } }
        Text(if (id) "API hanya preferensi profil. Pemilihan API aktual ditentukan oleh game dan perangkat." else "API is a profile preference only; the game and device decide the actual renderer.", color = Muted, fontSize = 11.sp)
        Section(if (id) "Target FPS" else "Target FPS")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf(30, 40, 60, 90, 120).forEach { FilterChip(selected = fps == it, onClick = { onFps(it) }, label = { Text("$it") }) } }
        Spacer(Modifier.height(20.dp)); Button(onClick = save, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.Black), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text(if (id) "Simpan profil" else "Save profile", fontWeight = FontWeight.Bold) }
    }
}
@Composable private fun fieldColors() = OutlinedTextFieldDefaults.colors(focusedBorderColor = Accent, unfocusedBorderColor = Panel2, focusedLabelColor = Accent)

@Composable fun GamesScreen(games: List<GameApp>, selected: String, onSelect: (String) -> Unit, id: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Page(modifier, scroll = false) { Heading(if (id) "Daftar game" else "Game library", if (id) "Game dengan launcher terdeteksi di perangkat" else "Launcher apps detected on this device"); Spacer(Modifier.height(14.dp)); Text("${games.size} ${if (id) "aplikasi" else "apps"}", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) { items(games, key = { it.packageName }) { game -> Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) { Row(Modifier.fillMaxWidth().clickable { onSelect(game.packageName) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { if (game.icon != null) androidx.compose.foundation.Image(painter = androidx.compose.ui.graphics.painter.BitmapPainter(drawableToBitmap(game.icon)), contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))) else Icon(Icons.Default.SportsEsports, null, tint = Accent, modifier = Modifier.size(40.dp)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(game.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(game.packageName, color = Muted, fontSize = 10.sp) }; if (selected == game.packageName) Icon(Icons.Default.CheckCircle, null, tint = Accent); IconButton(onClick = { context.packageManager.getLaunchIntentForPackage(game.packageName)?.let { context.startActivity(it) } }) { Icon(Icons.Default.PlayArrow, null, tint = Accent) } } } } }
    }
}

@Composable fun LabScreen(s: DeviceStats, fps: Int, result: String, running: Boolean, id: Boolean, modifier: Modifier = Modifier, benchmark: () -> Unit, ramAction: () -> Unit) {
    Page(modifier) { Heading(if (id) "Performance lab" else "Performance lab", if (id) "Analisis stabilitas dan alat perangkat" else "Stability analysis and device utilities")
        Section(if (id) "FPS stability analyzer" else "FPS stability analyzer")
        PanelCard { Text(if (fps > 0) "$fps FPS" else "— FPS", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Accent); Text(if (id) "Pengukuran frame aplikasi GFX Tools sendiri, bukan FPS game lain." else "Measures this app's own frame rate, not another game's FPS.", color = Muted, fontSize = 11.sp) }
        Section(if (id) "Device benchmark" else "Device benchmark")
        PanelCard { Text(if (id) "Uji komputasi CPU" else "CPU compute test", fontWeight = FontWeight.Bold); Text(if (id) "Menjalankan beban matematika singkat pada thread latar depan. Skor bukan peringkat universal." else "Runs a short mathematical workload on a background thread. Score is not a universal ranking.", color = Muted, fontSize = 11.sp); Spacer(Modifier.height(12.dp)); Button(onClick = benchmark, enabled = !running, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.Black)) { Text(if (running) (if (id) "Menguji…" else "Testing…") else (if (id) "Mulai benchmark" else "Run benchmark")) }; if (result.isNotBlank()) { Spacer(Modifier.height(10.dp)); Text(result, color = Accent, fontWeight = FontWeight.SemiBold) } }
        Section(if (id) "RAM optimizer" else "RAM optimizer")
        PanelCard { Text("${percent(s.ramUsed, s.ramTotal)}% ${if (id) "RAM digunakan" else "RAM in use"}", fontWeight = FontWeight.Bold); Text(if (id) "Android mengelola RAM secara otomatis. Aplikasi ini tidak dapat membersihkan RAM aplikasi lain secara aman. Buka pengaturan sistem untuk mengelola aplikasi yang berjalan." else "Android manages RAM automatically. This app cannot safely clear other apps' memory. Open system settings to manage running apps.", color = Muted, fontSize = 11.sp); Spacer(Modifier.height(12.dp)); OutlinedButton(onClick = ramAction) { Icon(Icons.Default.Memory, null); Spacer(Modifier.width(7.dp)); Text(if (id) "Kelola aplikasi di sistem" else "Manage apps in system") } }
        Section(if (id) "Thermal guard" else "Thermal guard")
        PanelCard { HealthLine(if (id) "Suhu baterai" else "Battery temperature", "${s.batteryTemp}°C", if (s.batteryTemp >= 42) Danger else Accent); Spacer(Modifier.height(8.dp)); HealthLine(if (id) "Status termal Android" else "Android thermal status", s.thermal, if (s.thermal.contains("Severe") || s.thermal.contains("Critical") || s.thermal.contains("Kritis")) Danger else Accent); Text(if (id) "Suhu baterai bukan suhu CPU/GPU. Status termal bergantung dukungan perangkat dan versi Android." else "Battery temperature is not CPU/GPU temperature. Thermal status depends on device and Android support.", color = Muted, fontSize = 10.sp) }
    }
}

@Composable fun AboutScreen(id: Boolean, language: String, onLanguage: (String) -> Unit) {
    val context = LocalContext.current
    Page { Heading(if (id) "Tentang GFX Tools" else "About GFX Tools", if (id) "Dibuat untuk pengalaman gaming yang lebih terukur" else "Built for informed gaming performance")
        Spacer(Modifier.height(16.dp)); PanelCard { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(58.dp).clip(RoundedCornerShape(17.dp)).background(Accent), contentAlignment = Alignment.Center) { Icon(Icons.Default.SportsEsports, null, tint = Color(0xFF14200B), modifier = Modifier.size(34.dp)) }; Spacer(Modifier.width(13.dp)); Column { Text("GFX TOOLS", color = Accent, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp); Text("Version 2.0.0", color = Muted, fontSize = 11.sp); Text("FORKTHUBX", fontSize = 12.sp, fontWeight = FontWeight.Bold) } } }
        Section(if (id) "Brand & pengembang" else "Brand & developer"); PanelCard { Text("FORKTHUBX", color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(5.dp)); Text("Developer  @sukitovone", fontWeight = FontWeight.SemiBold); Text(if (id) "Independent Android utility project" else "Independent Android utility project", color = Muted, fontSize = 11.sp) }
        Section(if (id) "Bahasa" else "Language"); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(selected = language == "id", onClick = { onLanguage("id") }, label = { Text("Indonesia") }); FilterChip(selected = language == "en", onClick = { onLanguage("en") }, label = { Text("English") }) }
        Section(if (id) "Izin aplikasi" else "App permissions"); PanelCard { Text(if (id) "Tidak memerlukan izin root, overlay, aksesibilitas, atau akses file game. Daftar game menggunakan launcher visibility Android." else "No root, overlay, accessibility, or game-file access is required. Game discovery uses Android launcher visibility.", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(10.dp)); Text(if (id) "Privasi: data monitor diproses lokal dan tidak dikirim ke server." else "Privacy: monitoring data is processed locally and is not sent to a server.", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(12.dp)); OutlinedButton(onClick = { val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")); context.startActivity(intent) }) { Icon(Icons.Default.Security, null); Spacer(Modifier.width(7.dp)); Text(if (id) "Kelola izin aplikasi" else "Manage app permissions") } }
        Section(if (id) "Kompatibilitas" else "Compatibility"); Text(if (id) "Profil resolusi, shadow, graphics API, dan FPS adalah panduan yang disimpan lokal. Android tidak mengizinkan aplikasi biasa memaksakan pengaturan grafis game pihak ketiga. Hasil bergantung pada kontrol yang disediakan masing-masing game." else "Resolution, shadow, graphics API, and FPS profiles are locally saved recommendations. Regular Android apps cannot force graphics settings in third-party games. Actual controls depend on each game's own options.", color = Muted, fontSize = 11.sp)
    }
}

private fun readStats(context: Context): DeviceStats {
    val am = context.getSystemService(ActivityManager::class.java); val mem = ActivityManager.MemoryInfo(); am.getMemoryInfo(mem)
    val used = (mem.totalMem - mem.availMem).coerceAtLeast(0)
    val fs = StatFs(context.filesDir.absolutePath)
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0; val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val temp = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    val pm = context.getSystemService(PowerManager::class.java)
    val thermal = if (Build.VERSION.SDK_INT >= 29) when (pm.currentThermalStatus) { 0 -> "None"; 1 -> "Light"; 2 -> "Moderate"; 3 -> "Severe"; 4 -> "Critical"; 5 -> "Emergency"; else -> "Unknown" } else "Unavailable"
    val glesVersion = am.deviceConfigurationInfo.reqGlEsVersion
    val gles = if (glesVersion > 0) "${(glesVersion shr 16) and 0xffff}.${glesVersion and 0xffff}" else "Unknown"
    val display = if (Build.VERSION.SDK_INT >= 30) context.display else null
    val refresh = display?.refreshRate ?: 60f
    val vulkan = context.packageManager.hasSystemFeature("android.hardware.vulkan.level") || context.packageManager.hasSystemFeature("android.hardware.vulkan.version")
    return DeviceStats(used, mem.totalMem, fs.availableBytes, fs.totalBytes, if (scale > 0) level * 100 / scale else 0, temp, thermal, Runtime.getRuntime().availableProcessors(), refresh, gles, vulkan)
}
private fun runBenchmark(done: (String) -> Unit) {
    Thread {
        val start = SystemClock.elapsedRealtime(); var checksum = 0.0; var i = 1
        while (SystemClock.elapsedRealtime() - start < 1800) { checksum += sqrt(i.toDouble() * 1.0001); i++ }
        val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1)
        val score = (i * 1000L / elapsed).coerceAtLeast(0)
        Handler(Looper.getMainLooper()).post { done("CPU score: $score · ${elapsed}ms · ${checksum.toLong()}") }
    }.start()
}
private fun percent(a: Long, b: Long) = if (b > 0) (a * 100 / b).toInt() else 0
private fun fmt(bytes: Long): String { val gb = bytes / (1024.0 * 1024.0 * 1024.0); return if (gb >= 1) String.format(Locale.US, "%.1f GB", gb) else "${bytes / (1024 * 1024)} MB" }
private fun loadGames(pm: PackageManager, own: String): List<GameApp> { val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER); return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).mapNotNull { val pkg = it.activityInfo.packageName; if (pkg == own) null else GameApp(it.loadLabel(pm).toString(), pkg, it.loadIcon(pm)) }.distinctBy { it.packageName }.sortedBy { it.name.lowercase(Locale.getDefault()) } }
private fun drawableToBitmap(d: Drawable): androidx.compose.ui.graphics.ImageBitmap { val w = d.intrinsicWidth.coerceAtLeast(1); val h = d.intrinsicHeight.coerceAtLeast(1); val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); d.setBounds(0, 0, c.width, c.height); d.draw(c); return b.asImageBitmap() }
