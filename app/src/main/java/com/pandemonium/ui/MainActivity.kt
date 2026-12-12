package com.pandemonium.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val bg = Color(0xFF100D16)
            val panel = Color(0xFF211827)
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFE58BCB), background = bg, surface = panel)) {
                Column(Modifier.fillMaxSize().background(bg).padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text("PANDEMONIUM", color = Color(0xFFF0A0D4), fontSize = 13.sp, letterSpacing = 4.sp)
                    Text("Добро пожаловать в бар.", color = Color.White, fontSize = 28.sp)
                    Text("Твоя маленькая часть Пандемониума — прямо на экране телефона.", color = Color(0xFFBDAFC4))
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Фамм-компаньон", color = Color.White, fontSize = 19.sp)
                            Text("Плавающий персонаж поверх приложений. Пока это ранняя тестовая версия.", color = Color(0xFFBDAFC4))
                            Button(onClick = {
                                if (!Settings.canDrawOverlays(this@MainActivity)) {
                                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                                    startActivity(intent)
                                } else startService(Intent(this@MainActivity, FemmeOverlayService::class.java))
                            }) { Text("Запустить компаньона") }
                            OutlinedButton(onClick = { stopService(Intent(this@MainActivity, FemmeOverlayService::class.java)) }) { Text("Скрыть компаньона") }
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Музыкальный виджет", color = Color.White, fontSize = 19.sp)
                            Text("Для обложек и управления треками разреши Pandemonium доступ к уведомлениям и активным медиасеансам.", color = Color(0xFFBDAFC4), fontSize = 14.sp)
                            Button(onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                                Text("Настроить доступ к музыке")
                            }
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Виджеты Пандемониума", color = Color.White, fontSize = 19.sp)
                            Text("Зажми пустое место на рабочем столе → Виджеты → Pandemonium UI. Размер часов и музыкальной карточки можно менять жестом изменения размера.", color = Color(0xFFBDAFC4), fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("PANDEMONIUM UI • 0.3.0", color = Color(0xFF76677E), modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}