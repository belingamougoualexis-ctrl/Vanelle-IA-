package ai.vanilla.assistant

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF34271F)
private val Muted = Color(0xFF8B7869)
private val Cream = Color(0xFFFAF6F0)
private val Paper = Color(0xFFFFFDF9)
private val Terracotta = Color(0xFFB96F4D)
private val Sage = Color(0xFF718575)
private val Line = Color(0xFFECE1D6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VanillaCompanionApp {
                runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
            }
        }
    }
}

@Composable
private fun VanillaCompanionApp(onOpenBluetooth: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("vanilla_companion", 0) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var preferredLanguage by remember { mutableStateOf(prefs.getString("language", "Français") ?: "Français") }
    var voiceEnabled by remember { mutableStateOf(prefs.getBoolean("voice_enabled", true)) }
    var translationEnabled by remember { mutableStateOf(prefs.getBoolean("translation_enabled", true)) }
    var assistantEnabled by remember { mutableStateOf(prefs.getBoolean("assistant_enabled", true)) }
    var languageMenu by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Terracotta, onPrimary = Color.White, secondary = Sage,
        background = Cream, surface = Paper, onSurface = Ink, onBackground = Ink,
        surfaceVariant = Color(0xFFF1E8DE), outline = Line
    )) {
        Scaffold(
            containerColor = Cream,
            bottomBar = {
                NavigationBar(containerColor = Paper, tonalElevation = 8.dp) {
                    NavigationBarItem(selectedTab == 0, { selectedTab = 0 }, icon = { Text("⌂", fontSize = 21.sp) }, label = { Text("Accueil") })
                    NavigationBarItem(selectedTab == 1, { selectedTab = 1 }, icon = { Text("◉", fontSize = 20.sp) }, label = { Text("Lunettes") })
                    NavigationBarItem(selectedTab == 2, { selectedTab = 2 }, icon = { Text("⚙", fontSize = 19.sp) }, label = { Text("Réglages") })
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("VANILLA", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp, color = Ink)
                        Text("COMPAGNON DES LUNETTES", fontSize = 9.sp, letterSpacing = 1.5.sp, color = Muted)
                    }
                    Surface(shape = CircleShape, color = Color(0xFFE8EEE7)) {
                        Text("APP", Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = Sage, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                when (selectedTab) {
                    0 -> HomeContent(onOpenBluetooth, { selectedTab = 1 }, { selectedTab = 2 })
                    1 -> DeviceContent(onOpenBluetooth)
                    else -> SettingsContent(
                        preferredLanguage, { languageMenu = true }, languageMenu, { languageMenu = false },
                        { language -> preferredLanguage = language; prefs.edit().putString("language", language).apply(); languageMenu = false },
                        voiceEnabled, { voiceEnabled = it; prefs.edit().putBoolean("voice_enabled", it).apply() },
                        translationEnabled, { translationEnabled = it; prefs.edit().putBoolean("translation_enabled", it).apply() },
                        assistantEnabled, { assistantEnabled = it; prefs.edit().putBoolean("assistant_enabled", it).apply() }
                    )
                }
                Text(
                    "Les préférences sont conservées dans l’application. Leur transfert aux lunettes nécessite la connexion et le protocole compatible.",
                    color = Muted, fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeContent(onOpenBluetooth: () -> Unit, onGoDevices: () -> Unit, onGoSettings: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Bonjour !", color = Muted, fontSize = 14.sp)
        Text("Vos lunettes,\nvotre expérience.", color = Ink, fontSize = 30.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold)
        GlassesHero()
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Paper), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ÉTAT DE L’APPAREIL", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Surface(color = Color(0xFFF5E9DF), shape = RoundedCornerShape(30.dp)) {
                        Text("À CONFIGURER", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Terracotta, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Aucune liaison confirmée", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Associez vos lunettes depuis les réglages Bluetooth Android pour commencer.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Button(onClick = onOpenBluetooth, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("Configurer le Bluetooth") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("⌁", "Appareil", "Bluetooth", Modifier.weight(1f), onGoDevices)
            QuickTile("⚙", "Préférences", "Langue et voix", Modifier.weight(1f), onGoSettings)
        }
        Text("SIMPLE. ÉLÉGANT. À VOTRE IMAGE.", color = Muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
    }
}

@Composable
private fun GlassesHero() {
    Box(
        Modifier.fillMaxWidth().height(205.dp).shadow(12.dp, RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFE9D4C2), Color(0xFFD3A98D), Color(0xFFB77C60))), RoundedCornerShape(28.dp))
            .padding(18.dp)
    ) {
        Box(Modifier.size(150.dp).align(Alignment.TopEnd).offset(x = 28.dp, y = (-36).dp).background(Color(0x33FFFFFF), CircleShape))
        Box(Modifier.size(112.dp).align(Alignment.BottomStart).offset(x = (-40).dp, y = 45.dp).background(Color(0x22FFFFFF), CircleShape))
        Column(Modifier.align(Alignment.TopStart)) {
            Text("JARVIS GLASSES", color = Color(0xFF654331), fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("La technologie\nau quotidien.", color = Color(0xFF3D2B21), fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
        }
        Text("🕶", Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 4.dp), fontSize = 76.sp)
        Text("ÉDITION COMPAGNON", Modifier.align(Alignment.BottomStart), color = Color(0xFF6C4B39), fontSize = 8.sp, letterSpacing = 1.2.sp)
    }
}

@Composable
private fun QuickTile(icon: String, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Paper), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(icon, color = Terracotta, fontSize = 24.sp)
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DeviceContent(onOpenBluetooth: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Vos lunettes", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Gérez l’association Bluetooth de vos lunettes avec votre téléphone.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        GlassesHero()
        InfoRow("01", "Activez le Bluetooth", "Vérifiez que le Bluetooth du téléphone est activé.")
        InfoRow("02", "Mettez les lunettes en mode association", "Suivez la procédure indiquée par le fabricant.")
        InfoRow("03", "Sélectionnez vos lunettes", "Choisissez-les dans la liste des appareils Android.")
        Button(onClick = onOpenBluetooth, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("Ouvrir les paramètres Bluetooth") }
        Surface(color = Color(0xFFF3E8DE), shape = RoundedCornerShape(16.dp)) {
            Text(
                "Important : le dépôt ne contient pas encore le protocole BLE/GATT du fabricant. L’app peut ouvrir l’association Android, mais ne peut pas encore lire la batterie ni envoyer des réglages propriétaires aux lunettes.",
                Modifier.padding(14.dp), color = Color(0xFF76523D), fontSize = 11.sp, lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun InfoRow(number: String, title: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Surface(shape = CircleShape, color = Color(0xFFEFE1D5)) {
            Text(number, Modifier.padding(10.dp), color = Terracotta, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Column {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(description, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun SettingsContent(
    preferredLanguage: String, onLanguageClick: () -> Unit, languageMenu: Boolean,
    onDismissLanguage: () -> Unit, onSelectLanguage: (String) -> Unit,
    voiceEnabled: Boolean, onVoiceChange: (Boolean) -> Unit,
    translationEnabled: Boolean, onTranslationChange: (Boolean) -> Unit,
    assistantEnabled: Boolean, onAssistantChange: (Boolean) -> Unit
) {
    val languages = listOf("Français", "English", "Español", "Deutsch", "العربية", "Português", "中文", "日本語")
    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Text("Préférences", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Personnalisez le comportement souhaité de vos lunettes.", color = Muted, fontSize = 13.sp)
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
            Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("LANGUE", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = onLanguageClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) { Text("Langue préférée : $preferredLanguage") }
                    DropdownMenu(expanded = languageMenu, onDismissRequest = onDismissLanguage) {
                        languages.forEach { language -> DropdownMenuItem(text = { Text(language) }, onClick = { onSelectLanguage(language) }) }
                    }
                }
                HorizontalDivider(color = Line)
                PreferenceSwitch("Assistant vocal", "Préférence d’utilisation de la voix", voiceEnabled, onVoiceChange)
                HorizontalDivider(color = Line)
                PreferenceSwitch("Traduction", "Activer la fonction de traduction", translationEnabled, onTranslationChange)
                HorizontalDivider(color = Line)
                PreferenceSwitch("Assistant intelligent", "Autoriser les fonctions IA des lunettes", assistantEnabled, onAssistantChange)
            }
        }
        Surface(color = Color(0xFFEAF0E9), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Enregistrement local", color = Sage, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Ces préférences sont sauvegardées sur le téléphone. Elles ne sont pas encore transmises aux lunettes : le protocole de configuration matériel reste à intégrer.", color = Color(0xFF5F7062), fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
