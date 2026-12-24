package com.koru.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF0C1512)
private val Panel = Color(0xFF173B2D)
private val Green = Color(0xFF16C784)
private val Mint = Color(0xFF55E2A3)
private val SoftWhite = Color(0xFFF3F7F4)
private val Muted = Color(0xFFA8B4AE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(12, 21, 18)
        window.navigationBarColor = android.graphics.Color.rgb(12, 21, 18)
        setContent { KoruApp() }
    }
}

@Composable
private fun KoruApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val titles = listOf("Ana sayfa", "Belgeler", "Koruma", "Profil")
    val icons = listOf(Icons.Default.Home, Icons.Default.Description, Icons.Default.Shield, Icons.Default.Person)

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Night, contentColor = SoftWhite) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> HomeScreen()
                        1 -> PlaceholderScreen("Belge Kasası", "Fişlerini, faturalarını ve garantilerini tek yerde güvenle takip et.")
                        2 -> PlaceholderScreen("Koruma Merkezi", "Para, hak ve zaman risklerini tek merkezden takip et.")
                        else -> PlaceholderScreen("Profil", "Ülke, dil ve güvenlik tercihlerini buradan yönet.")
                    }
                }
                NavigationBar(containerColor = Color(0xFF101E18), contentColor = SoftWhite) {
                    titles.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icons[index], contentDescription = title) },
                            label = { Text(title) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    Column(
        Modifier.fillMaxSize().background(Night).padding(horizontal = 22.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = Green, modifier = Modifier.size(38.dp))
            Column {
                Text("KORU", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("Bir adım önceden koru.", color = Mint, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Merhaba!", color = SoftWhite, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Text("Bugün önemli hiçbir şeyi gözden kaçırma.", color = Muted, fontSize = 14.sp)
        Column(
            Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("KORU Kalkanı", color = Mint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Korumanı tek merkezden yönet.", color = SoftWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Belgelerini, son tarihlerini ve takip etmek istediğin ödemeleri burada düzenle.", color = Muted, fontSize = 13.sp)
        }
        Text("Hızlı erişim", color = SoftWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile("Para", "Ödemeler", Modifier.weight(1f))
            QuickTile("Hak", "İade ve garanti", Modifier.weight(1f))
            QuickTile("Zaman", "Son tarihler", Modifier.weight(1f))
        }
        Spacer(Modifier.weight(1f))
        Text("İlk sürüm önizlemesi • İşlemler henüz etkin değil", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun QuickTile(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color(0xFF14251D), RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(title, color = Mint, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(
        Modifier.fillMaxSize().background(Night).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("KORU", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(title, color = SoftWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(description, color = Muted, fontSize = 15.sp)
        Box(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(18.dp)) {
            Text("Bu bölüm ilk geliştirme adımlarında etkinleştirilecek.", color = SoftWhite, fontSize = 14.sp)
        }
    }
}
