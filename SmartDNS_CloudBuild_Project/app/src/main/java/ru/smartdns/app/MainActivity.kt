package ru.smartdns.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress

private val Night = Color(0xFF090812)
private val Panel = Color(0xFF171522)
private val Yellow = Color(0xFFFFE36E)
private val Purple = Color(0xFF7557FF)
private val Green = Color(0xFF55D69A)
private val Muted = Color(0xFFAAA6B9)

data class Site(val title: String, val host: String, val url: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Night, surface = Panel, primary = Yellow,
                onBackground = Color.White, onSurface = Color.White
            )) {
                SmartDnsScreen(
                    openSite = { url ->
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    openDnsSettings = {
                        try {
                            startActivity(Intent(Settings.ACTION_PRIVATE_DNS_SETTINGS))
                        } catch (_: Exception) {
                            startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SmartDnsScreen(openSite: (String) -> Unit, openDnsSettings: () -> Unit) {
    val sites = listOf(
        Site("ChatGPT", "chatgpt.com", "https://chatgpt.com"),
        Site("Claude", "claude.ai", "https://claude.ai"),
        Site("Gemini", "gemini.google.com", "https://gemini.google.com"),
        Site("Grok", "grok.com", "https://grok.com"),
        Site("YouTube", "youtube.com", "https://youtube.com"),
        Site("Spotify", "spotify.com", "https://spotify.com")
    )
    var checking by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf("Нажми «Проверить доступ», чтобы проверить DNS и сайты") }
    var results by remember { mutableStateOf<Map<String, Boolean?>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF211746), Night, Color(0xFF0B1728)))
        )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Smart DNS", color = Color(0xFFD7CCFF), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                Text("Доступ", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text(
                    "к сервисам",
                    modifier = Modifier.background(Yellow, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                    fontSize = 30.sp, fontWeight = FontWeight.Black, color = Night
                )
            }
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = {
                            if (!checking) {
                                checking = true
                                summary = "Проверяем DNS и доступность сайтов…"
                                scope.launch {
                                    val checked = withContext(Dispatchers.IO) {
                                        sites.associate { site ->
                                            site.host to try {
                                                InetAddress.getAllByName(site.host).isNotEmpty()
                                            } catch (_: Exception) { false }
                                        }
                                    }
                                    results = checked
                                    val ok = checked.values.count { it }
                                    summary = "DNS-ответ получен для $ok из ${sites.size} сайтов"
                                    checking = false
                                }
                            }
                        },
                        modifier = Modifier.size(168.dp),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Night),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (checking) "…" else "⏻", fontSize = 58.sp, fontWeight = FontWeight.Bold)
                            Text(if (checking) "ПРОВЕРКА" else "ПРОВЕРИТЬ", fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(if (checking) "Проверяем…" else "DNS-проверка", color = Yellow, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(summary, color = Muted, fontSize = 12.sp)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = openDnsSettings,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Настроить DNS", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = { sites.firstOrNull()?.let { openSite(it.url) } },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Открыть сайт", fontSize = 12.sp) }
                }
            }
            item {
                Column(
                    Modifier.fillMaxWidth().background(Panel.copy(alpha = 0.96f), RoundedCornerShape(18.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Доступность сервисов", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Зелёный — DNS разрешил имя. Это не гарантирует, что сайт загрузится.", color = Muted, fontSize = 11.sp)
                    sites.forEach { site ->
                        val status = results[site.host]
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("●", color = when (status) { true -> Green; false -> Color(0xFFFF6B78); else -> Muted }, fontSize = 13.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(site.title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(site.host, fontSize = 11.sp, color = Muted)
                            }
                            Text(
                                when (status) { true -> "DNS OK"; false -> "ошибка DNS"; else -> "не проверен" },
                                color = when (status) { true -> Green; false -> Color(0xFFFF7D88); else -> Muted },
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { openSite(site.url) }, contentPadding = PaddingValues(0.dp)) {
                                Text("Открыть", color = Yellow, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "Важно: приложение пока проверяет DNS и открывает сайты. Оно не создаёт VPN-туннель и не гарантирует обход блокировок.",
                    color = Muted, fontSize = 11.sp
                )
            }
        }
    }
}
