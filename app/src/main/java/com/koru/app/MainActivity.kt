package com.koru.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.runtime.DisposableEffect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.window.DialogProperties
import androidx.room.Room
import com.koru.app.data.DocumentDao
import com.koru.app.data.DocumentEntity
import com.koru.app.data.KoruDatabase
import com.koru.app.data.SubscriptionDao
import com.koru.app.data.SubscriptionEntity
import com.koru.app.reminders.WarrantyReminderWorker
import kotlinx.coroutines.launch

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
        val database = KoruDatabase.getInstance(applicationContext)
        setContent { KoruApp(documentDao = database.documentDao(), subscriptionDao = database.subscriptionDao()) }
    }
}

@Composable
private fun KoruApp(documentDao: DocumentDao, subscriptionDao: SubscriptionDao) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val titles = listOf("Ana sayfa", "Belgeler", "Koruma", "Profil")
    val icons = listOf(Icons.Default.Home, Icons.Default.Description, Icons.Default.Shield, Icons.Default.Person)

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Night, contentColor = SoftWhite) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> HomeScreen()
                        1 -> DocumentVaultScreen(documentDao)
                        2 -> SubscriptionScreen(subscriptionDao)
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
        Text("KORU ilk sürüm • Yerel belge kaydı etkin", color = Muted, fontSize = 11.sp)
    }
}


@Composable
private fun SubscriptionScreen(dao: SubscriptionDao) {
    val subscriptions by dao.observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    var showAdd by remember { mutableStateOf(false) }
    var editingSubscription by remember { mutableStateOf<SubscriptionEntity?>(null) }

    Column(
        Modifier.fillMaxSize().background(Night).padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("KORU / PARA KORUMA", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Abonelik Takibi", color = SoftWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Yenileme tarihlerini ve ödemeleri takip et.", color = Muted, fontSize = 13.sp)
            }
            FilledTonalButton(
                onClick = { showAdd = true },
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Panel, contentColor = Mint)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("Ekle")
            }
        }
        if (subscriptions.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 24.dp).background(Color(0xFF14251D), RoundedCornerShape(20.dp)).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = Mint, modifier = Modifier.size(36.dp))
                Text("Henüz abonelik kaydı yok", color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("Dijital servis, üyelik veya düzenli ödemenin yenileme tarihini ekle.", color = Muted, fontSize = 13.sp)
                Text("KORU yenilemeden 7, 3 ve 1 gün önce; yenileme gününde hatırlatır.", color = Muted, fontSize = 11.sp)
            }
        } else {
            Text("${subscriptions.size} abonelik", color = Muted, fontSize = 12.sp)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(subscriptions, key = { it.id }) { item ->
                    SubscriptionCard(
                        item = item,
                        onEdit = { editingSubscription = item },
                        onDelete = {
                            WarrantyReminderWorker.cancelSubscription(context, item.id)
                            scope.launch { dao.delete(item) }
                        }
                    )
                }
            }
        }
    }

    if (showAdd || editingSubscription != null) {
        AddSubscriptionDialog(
            initial = editingSubscription,
            onDismiss = { showAdd = false; editingSubscription = null },
            onSave = { name, provider, amount, currency, renewalDate, note ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                scope.launch {
                    val current = editingSubscription
                    val saved = SubscriptionEntity(
                        id = current?.id ?: 0L,
                        name = name.trim(),
                        provider = provider.trim(),
                        amount = amount.trim(),
                        currency = currency.trim().ifBlank { "TRY" },
                        renewalDate = renewalDate.trim(),
                        note = note.trim(),
                        createdAt = current?.createdAt ?: System.currentTimeMillis()
                    )
                    val id = if (current == null) dao.insert(saved) else {
                        dao.update(saved)
                        current.id
                    }
                    WarrantyReminderWorker.cancelSubscription(context, id)
                    WarrantyReminderWorker.scheduleSubscription(context, id, name.trim(), renewalDate.trim())
                    showAdd = false
                    editingSubscription = null
                }
            }
        )
    }
}

@Composable
private fun SubscriptionCard(
    item: SubscriptionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF14251D), RoundedCornerShape(17.dp)).padding(15.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(item.name, color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            if (item.provider.isNotBlank()) Text(item.provider, color = Mint, fontSize = 12.sp)
            if (item.amount.isNotBlank()) Text("Tutar: ${item.amount} ${item.currency}", color = SoftWhite, fontSize = 13.sp)
            Text("Yenileme: ${item.renewalDate}", color = Muted, fontSize = 12.sp)
            if (item.note.isNotBlank()) Text(item.note, color = Muted, fontSize = 12.sp)
        }
        Column {
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Aboneliği düzenle", tint = Mint)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Aboneliği sil", tint = Muted)
            }
        }
    }
}

@Composable
private fun AddSubscriptionDialog(
    initial: SubscriptionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var provider by remember(initial?.id) { mutableStateOf(initial?.provider.orEmpty()) }
    var amount by remember(initial?.id) { mutableStateOf(initial?.amount.orEmpty()) }
    var currency by remember(initial?.id) { mutableStateOf(initial?.currency ?: "TRY") }
    var renewalDate by remember(initial?.id) { mutableStateOf(initial?.renewalDate.orEmpty()) }
    var note by remember(initial?.id) { mutableStateOf(initial?.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = Color(0xFF14251D),
        titleContentColor = SoftWhite,
        textContentColor = Muted,
        title = { Text(if (initial == null) "Yeni abonelik" else "Aboneliği düzenle", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                VaultField(name, { name = it }, "Abonelik adı *")
                VaultField(provider, { provider = it }, "Sağlayıcı (isteğe bağlı)")
                VaultField(amount, { amount = it }, "Tutar")
                VaultField(currency, { currency = it.uppercase() }, "Para birimi (TRY, USD, EUR)")
                VaultField(renewalDate, { renewalDate = it }, "Yenileme tarihi (GG.AA.YYYY) *")
                VaultField(note, { note = it }, "Not")
                Text("Hatırlatmalar: yenilemeden 7, 3 ve 1 gün önce; ayrıca yenileme günü.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && renewalDate.isNotBlank(),
                onClick = { onSave(name, provider, amount, currency, renewalDate, note) }
            ) { Text(if (initial == null) "Kaydet" else "Güncelle", color = Mint) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = Muted) }
        }
    )
}

@Composable
private fun DocumentVaultScreen(dao: DocumentDao) {
    val documents by dao.observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val notificationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(Night).padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("KORU / BELGELER", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Belge Kasası", color = SoftWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Fiş, fatura ve garanti kayıtlarını yönet.", color = Muted, fontSize = 13.sp)
            }
            FilledTonalButton(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Panel, contentColor = Mint)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("Ekle")
            }
        }

        if (documents.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 28.dp).background(Color(0xFF14251D), RoundedCornerShape(20.dp)).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Description, contentDescription = null, tint = Mint, modifier = Modifier.size(38.dp))
                Text("Henüz belge kaydı yok", color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("İlk fişini, faturanın bilgilerini veya garanti kaydını ekleyerek başla.", color = Muted, fontSize = 13.sp)
                Text("Bu sürüm belge bilgilerini cihazında saklar; dosya/fotoğraf ekleme henüz yoktur.", color = Muted, fontSize = 11.sp)
            }
        } else {
            Text("${documents.size} kayıt", color = Muted, fontSize = 12.sp)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(documents, key = { it.id }) { document ->
                    DocumentCard(
                        document = document,
                        onDelete = {
                            WarrantyReminderWorker.cancel(context, document.id)
                            scope.launch { dao.delete(document) }
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddDocumentDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, category, issuer, purchaseDate, warrantyEndDate, returnDeadlineDate, note ->
                if ((warrantyEndDate.isNotBlank() || returnDeadlineDate.isNotBlank()) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                scope.launch {
                    val savedId = dao.insert(
                        DocumentEntity(
                            title = title.trim(),
                            category = category.trim().ifBlank { "Diğer" },
                            issuer = issuer.trim(),
                            purchaseDate = purchaseDate.trim(),
                            warrantyEndDate = warrantyEndDate.trim(),
                            returnDeadlineDate = returnDeadlineDate.trim(),
                            note = note.trim()
                        )
                    )
                    if (warrantyEndDate.isNotBlank()) {
                        WarrantyReminderWorker.scheduleWarranty(context, savedId, title.trim(), warrantyEndDate.trim())
                    }
                    if (returnDeadlineDate.isNotBlank()) {
                        WarrantyReminderWorker.scheduleReturn(context, savedId, title.trim(), returnDeadlineDate.trim())
                    }
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun DocumentCard(document: DocumentEntity, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF14251D), RoundedCornerShape(17.dp)).padding(15.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(document.title, color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(document.category, color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            if (document.issuer.isNotBlank()) Text("Satıcı / kurum: ${document.issuer}", color = Muted, fontSize = 12.sp)
            if (document.purchaseDate.isNotBlank()) Text("Alış tarihi: ${document.purchaseDate}", color = Muted, fontSize = 12.sp)
            if (document.warrantyEndDate.isNotBlank()) Text("Garanti bitişi: ${document.warrantyEndDate}", color = Muted, fontSize = 12.sp)
            if (document.returnDeadlineDate.isNotBlank()) Text("İade son tarihi: ${document.returnDeadlineDate}", color = Muted, fontSize = 12.sp)
            if (document.note.isNotBlank()) Text(document.note, color = SoftWhite, fontSize = 12.sp)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Belge kaydını sil", tint = Muted)
        }
    }
}

@Composable
private fun AddDocumentDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Fiş / Fatura") }
    var issuer by remember { mutableStateOf("") }
    var purchaseDate by remember { mutableStateOf("") }
    var warrantyEndDate by remember { mutableStateOf("") }
    var returnDeadlineDate by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = Color(0xFF14251D),
        titleContentColor = SoftWhite,
        textContentColor = Muted,
        title = { Text("Yeni belge kaydı", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                VaultField(title, { title = it }, "Belge / ürün adı *")
                VaultField(category, { category = it }, "Tür (Fiş, Fatura, Garanti...)")
                VaultField(issuer, { issuer = it }, "Satıcı veya kurum")
                VaultField(purchaseDate, { purchaseDate = it }, "Alış tarihi (GG.AA.YYYY)")
                VaultField(warrantyEndDate, { warrantyEndDate = it }, "Garanti bitişi (GG.AA.YYYY)")
                VaultField(returnDeadlineDate, { returnDeadlineDate = it }, "İade son tarihi (GG.AA.YYYY)")
                VaultField(note, { note = it }, "Not")
                val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
                var scanMessage by remember { mutableStateOf("Fiş veya faturayı kamerayla tara; metin cihazda okunur.") }
                DisposableEffect(recognizer) { onDispose { recognizer.close() } }
                val cameraLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.TakePicturePreview()
                ) { bitmap ->
                    if (bitmap == null) {
                        scanMessage = "Fotoğraf alınamadı. Tekrar deneyebilirsin."
                    } else {
                        scanMessage = "Belge okunuyor..."
                        recognizer.process(InputImage.fromBitmap(bitmap, 0))
                            .addOnSuccessListener { result ->
                                val extracted = result.text.trim()
                                if (extracted.isNotBlank()) {
                                    if (title.isBlank()) title = extracted.lineSequence().firstOrNull()?.take(80).orEmpty()
                                    note = listOf(note, extracted).filter { it.isNotBlank() }.joinToString("\n")
                                    scanMessage = "Metin okundu. Başlığı ve notu kontrol edip kaydedebilirsin."
                                } else {
                                    scanMessage = "Metin bulunamadı. Daha net ve aydınlık bir fotoğraf dene."
                                }
                            }
                            .addOnFailureListener {
                                scanMessage = "Metin okunamadı. Tekrar deneyebilirsin."
                            }
                    }
                }
                OutlinedButton(
                    onClick = { cameraLauncher.launch(null) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Mint)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Kamerayla fiş / fatura tara")
                }
                Text(scanMessage, color = Muted, fontSize = 11.sp)
                Text("Şimdilik yalnızca kayıt bilgileri saklanır. Fotoğraf veya PDF ekleme sonraki aşamada gelecek.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title, category, issuer, purchaseDate, warrantyEndDate, returnDeadlineDate, note) }
            ) { Text("Kaydet", color = Mint) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = Muted) }
        }
    )
}

@Composable
private fun VaultField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, fontSize = 12.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = SoftWhite,
            unfocusedTextColor = SoftWhite,
            focusedBorderColor = Mint,
            unfocusedBorderColor = Color(0xFF456354),
            cursorColor = Mint,
            focusedPlaceholderColor = Muted,
            unfocusedPlaceholderColor = Muted
        )
    )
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
