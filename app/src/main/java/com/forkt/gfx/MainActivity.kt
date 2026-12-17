package com.forkt.gfx

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.StatFs
import android.app.ActivityManager
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import java.util.Locale

private val Bg = Color(0xFF0A0D12)
private val Panel = Color(0xFF141A22)
private val Accent = Color(0xFF9BE15D)
private val Muted = Color(0xFF8D98A7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Bg.toArgb()
        window.navigationBarColor = Bg.toArgb()
        setContent { GfxApp() }
    }
}

data class DeviceStats(val ramUsed: Long, val ramTotal: Long, val storageFree: Long, val storageTotal: Long, val battery: Int, val temp: Float)

data class GameApp(val name: String, val packageName: String, val icon: Drawable?)

@Composable
fun GfxApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var preset by remember { mutableStateOf("Balanced") }
    var fps by remember { mutableStateOf("60 FPS") }
    var games by remember { mutableStateOf(emptyList<GameApp>()) }
    var stats by remember { mutableStateOf(readStats(context as Activity)) }

    LaunchedEffect(Unit) {
        games = loadGames(context.packageManager, context.packageName)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg, surface = Panel, primary = Accent,
            onPrimary = Color(0xFF17200F), onBackground = Color.White,
            onSurface = Color.White, secondary = Muted
        )
    ) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Accent) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                        icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                        icon = { Icon(Icons.Default.Tune, null) }, label = { Text("Graphics") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 },
                        icon = { Icon(Icons.Default.SportsEsports, null) }, label = { Text("Games") })
                    NavigationBarItem(selected = tab == 3, onClick = { tab = 3 },
                        icon = { Icon(Icons.Default.Settings, null) }, label = { Text("About") })
                }
            }
        ) { padding ->
            when (tab) {
                0 -> HomeScreen(stats, preset, onRefresh = { stats = readStats(context as Activity) }, modifier = Modifier.padding(padding))
                1 -> GraphicsScreen(preset, { preset = it }, fps, { fps = it }, modifier = Modifier.padding(padding))
                2 -> GamesScreen(games, modifier = Modifier.padding(padding))
                else -> AboutScreen(modifier = Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun Page(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().background(Bg).padding(horizontal = 20.dp, vertical = 18.dp), content = content)
}

@Composable
fun HomeScreen(stats: DeviceStats, preset: String, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    Page(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GFX TOOLS", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Game overview", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Refresh", tint = Accent) }
        }
        Spacer(Modifier.height(18.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("ACTIVE PROFILE", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(preset, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Surface(color = Accent.copy(alpha = .15f), shape = RoundedCornerShape(50)) {
                        Text("LOCAL", color = Accent, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Preset rekomendasi • tidak mengubah file game", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("DEVICE MONITOR", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("RAM USED", formatMb(stats.ramUsed), "of ${formatMb(stats.ramTotal)}", Modifier.weight(1f))
            MetricCard("BATTERY", "${stats.battery}%", "${stats.temp}°C", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        MetricCard("STORAGE FREE", formatMb(stats.storageFree), "of ${formatMb(stats.storageTotal)}")
        Spacer(Modifier.height(20.dp))
        Text("QUICK TIPS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(8.dp))
        TipRow(Icons.Default.BatteryChargingFull, "Jaga suhu perangkat", "Hindari bermain sambil mengisi daya jika perangkat terlalu panas.")
        TipRow(Icons.Default.Apps, "Tutup aplikasi yang tidak digunakan", "Kosongkan resource sebelum memulai sesi bermain.")
        TipRow(Icons.Default.Wifi, "Gunakan koneksi stabil", "Pilih jaringan dengan latency rendah untuk game online.")
    }
}

@Composable
fun MetricCard(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun TipRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = Accent.copy(alpha = .12f), shape = RoundedCornerShape(12.dp)) {
            Icon(icon, null, tint = Accent, modifier = Modifier.padding(12.dp).size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(desc, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun GraphicsScreen(preset: String, onPreset: (String) -> Unit, fps: String, onFps: (String) -> Unit, modifier: Modifier = Modifier) {
    val presets = listOf("Smooth", "Balanced", "HD", "Ultra")
    val fpsOptions = listOf("30 FPS", "40 FPS", "60 FPS", "90 FPS", "120 FPS")
    Page(modifier) {
        Text("Graphics setup", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Pilih rekomendasi sesuai kemampuan perangkat.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(22.dp))
        Text("GRAPHICS PRESET", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(10.dp))
        presets.forEach { item ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onPreset(item) },
                colors = CardDefaults.cardColors(containerColor = if (preset == item) Accent.copy(alpha = .14f) else Panel),
                shape = RoundedCornerShape(15.dp)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item, fontWeight = FontWeight.Bold)
                        Text(presetDescription(item), color = Muted, fontSize = 11.sp)
                    }
                    RadioButton(selected = preset == item, onClick = { onPreset(item) }, colors = RadioButtonDefaults.colors(selectedColor = Accent))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("TARGET FRAME RATE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(10.dp))
        fpsOptions.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { value ->
                    FilterChip(selected = fps == value, onClick = { onFps(value) }, label = { Text(value) }, modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent, selectedLabelColor = Color.Black))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Text("Penting: preset dan target FPS adalah panduan konfigurasi. Dukungan aktual ditentukan oleh menu pengaturan di dalam game dan kemampuan perangkat.", modifier = Modifier.padding(16.dp), color = Muted, fontSize = 12.sp)
        }
    }
}

private fun presetDescription(p: String) = when (p) {
    "Smooth" -> "Prioritaskan kelancaran dan beban grafis rendah"
    "Balanced" -> "Keseimbangan kualitas dan performa"
    "HD" -> "Rekomendasi kualitas visual lebih tinggi"
    else -> "Untuk perangkat dengan kemampuan grafis tinggi"
}

@Composable
fun GamesScreen(games: List<GameApp>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Page(modifier) {
        Text("My games", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("${games.size} aplikasi dengan launcher terdeteksi", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        if (games.isEmpty()) {
            Text("Belum ada game yang terdeteksi.", color = Muted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(games, key = { it.packageName }) { game ->
                    Card(Modifier.fillMaxWidth().clickable {
                        context.packageManager.getLaunchIntentForPackage(game.packageName)?.let { context.startActivity(it) }
                    }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
                        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (game.icon != null) androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.graphics.painter.BitmapPainter(drawableToBitmap(game.icon)),
                                contentDescription = null, modifier = Modifier.size(42.dp)
                            ) else Icon(Icons.Default.SportsEsports, null, tint = Accent, modifier = Modifier.size(42.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(game.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(game.packageName, color = Muted, fontSize = 10.sp, maxLines = 1)
                            }
                            Icon(Icons.Default.PlayArrow, null, tint = Accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    Page(modifier) {
        Text("About GFX Tools", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("GFX Tools", color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Version 1.0.0", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Text("Aplikasi pendamping untuk memantau kondisi perangkat, mengelola preset rekomendasi grafis, dan membuka game yang terpasang.", fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Text("Developer: @sukitovone", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Privacy & compatibility", color = Accent, fontWeight = FontWeight.Bold)
        Text("Aplikasi tidak meminta akses root, tidak membaca isi game, tidak mengubah aplikasi lain, dan tidak mengirim data perangkat ke server.", color = Muted, fontSize = 12.sp)
    }
}

private fun readStats(activity: Activity): DeviceStats {
    val am = activity.getSystemService(ActivityManager::class.java)
    val mem = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mem)
    val totalRam = if (Build.VERSION.SDK_INT >= 16) mem.totalMem else mem.availMem
    val usedRam = (totalRam - mem.availMem).coerceAtLeast(0)
    val stat = StatFs(activity.filesDir.absolutePath)
    val total = stat.totalBytes
    val free = stat.availableBytes
    val batteryIntent = activity.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val temp = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    return DeviceStats(usedRam, totalRam, free, total, if (scale > 0) level * 100 / scale else 0, temp)
}

private fun formatMb(bytes: Long): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1) String.format(Locale.US, "%.1f GB", gb) else "${bytes / (1024 * 1024)} MB"
}

private fun loadGames(pm: PackageManager, ownPackage: String): List<GameApp> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == ownPackage) null else GameApp(info.loadLabel(pm).toString(), pkg, info.loadIcon(pm))
        }
        .distinctBy { it.packageName }
        .sortedBy { it.name.lowercase(Locale.getDefault()) }
}

private fun drawableToBitmap(drawable: Drawable): androidx.compose.ui.graphics.ImageBitmap {
    val width = drawable.intrinsicWidth.coerceAtLeast(1)
    val height = drawable.intrinsicHeight.coerceAtLeast(1)
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap.asImageBitmap()
}
