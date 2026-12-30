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
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberModelInstance

private val Ink = Color(0xFF27231F)
private val Muted = Color(0xFF81766C)
private val Cream = Color(0xFFF7F3ED)
private val Paper = Color(0xFFFFFEFC)
private val Bronze = Color(0xFF9A704E)
private val Line = Color(0xFFE8E0D7)
private const val GLASSES_MODEL_ASSET = "models/glasses.glb"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VanillaCompanionApp(
                onOpenBluetooth = { runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } },
                onOpenWifi = { runCatching { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }
            )
        }
    }
}

@Composable
private fun VanillaCompanionApp(onOpenBluetooth: () -> Unit, onOpenWifi: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("vanilla_companion", 0) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var preferredLanguage by remember { mutableStateOf(prefs.getString("language", "Français") ?: "Français") }
    var voiceEnabled by remember { mutableStateOf(prefs.getBoolean("voice_enabled", true)) }
    var voiceControlEnabled by remember { mutableStateOf(prefs.getBoolean("voice_control_enabled", true)) }
    var translationEnabled by remember { mutableStateOf(prefs.getBoolean("translation_enabled", true)) }
    var assistantEnabled by remember { mutableStateOf(prefs.getBoolean("assistant_enabled", true)) }
    var languageMenu by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Bronze, onPrimary = Color.White, secondary = Bronze,
        background = Cream, surface = Paper, onSurface = Ink, onBackground = Ink,
        surfaceVariant = Color(0xFFF2EEE8), outline = Line
    )) {
        Scaffold(
            containerColor = Cream,
            bottomBar = {
                NavigationBar(containerColor = Paper, tonalElevation = 4.dp) {
                    NavigationBarItem(
                        selected = selectedTab == 0, onClick = { selectedTab = 0 },
                        icon = { Text("⌂", fontSize = 21.sp) }, label = { Text("Accueil") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1, onClick = { selectedTab = 1 },
                        icon = { Text("◉", fontSize = 20.sp) }, label = { Text("Lunettes") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2, onClick = { selectedTab = 2 },
                        icon = { Text("⚙", fontSize = 19.sp) }, label = { Text("Réglages") }
                    )
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("VANILLA", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 3.sp, color = Ink)
                        Text("JARVIS GLASSES · COMPAGNON", fontSize = 9.sp,
                            letterSpacing = 1.2.sp, color = Muted)
                    }
                    Surface(shape = CircleShape, color = Color(0xFFF1EAE2)) {
                        Text("APP", Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            color = Bronze, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                when (selectedTab) {
                    0 -> HomeContent(onOpenBluetooth, { selectedTab = 1 }, { selectedTab = 2 })
                    1 -> DeviceContent(onOpenBluetooth, onOpenWifi)
                    else -> SettingsContent(
                        preferredLanguage, { languageMenu = true }, languageMenu,
                        { languageMenu = false },
                        { language ->
                            preferredLanguage = language
                            prefs.edit().putString("language", language).apply()
                            languageMenu = false
                        },
                        voiceEnabled, {
                            voiceEnabled = it
                            prefs.edit().putBoolean("voice_enabled", it).apply()
                        },
                        voiceControlEnabled, {
                            voiceControlEnabled = it
                            prefs.edit().putBoolean("voice_control_enabled", it).apply()
                        },
                        translationEnabled, {
                            translationEnabled = it
                            prefs.edit().putBoolean("translation_enabled", it).apply()
                        },
                        assistantEnabled, {
                            assistantEnabled = it
                            prefs.edit().putBoolean("assistant_enabled", it).apply()
                        }
                    )
                }
                Text(
                    "Le téléphone est le cerveau de JARVIS : l’application héberge l’IA et traite les données reçues des lunettes connectées.",
                    color = Muted, fontSize = 10.sp, lineHeight = 15.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    onOpenBluetooth: () -> Unit,
    onGoDevices: () -> Unit,
    onGoSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Votre compagnon au quotidien.", color = Muted, fontSize = 14.sp)
        Text("Les lunettes.\nEn toute simplicité.", color = Ink, fontSize = 30.sp,
            lineHeight = 35.sp, fontWeight = FontWeight.Bold)
        GlassesHero()
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Paper),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("VOTRE APPAREIL", color = Muted, fontSize = 10.sp,
                        letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    StatusPill("NON ASSOCIÉ")
                }
                Text("Association à effectuer", color = Ink, fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(
                    "Connectez les lunettes directement au téléphone. Le téléphone exécute Vanilla AI ; les lunettes fournissent les capteurs et l’audio compatibles.",
                    color = Muted, fontSize = 12.sp, lineHeight = 18.sp
                )
                Button(
                    onClick = onOpenBluetooth, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Associer les lunettes") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("⌁", "Appareil", "Association Bluetooth", Modifier.weight(1f), onGoDevices)
            QuickTile("⚙", "Préférences", "Langue et fonctions", Modifier.weight(1f), onGoSettings)
        }
        Text("UNE INTERFACE CALME. UN OBJET BIEN CONÇU.", color = Muted,
            fontSize = 9.sp, letterSpacing = 1.1.sp)
    }
}

@Composable
private fun GlassesHero() {
    Card(
        modifier = Modifier.fillMaxWidth().height(360.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE9E1D7)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(Color(0xFFF0ECE6), Color(0xFFE5DDD3), Color(0xFFD9CFC3))
                    )
                )
            )
            SceneView(
                modifier = Modifier.fillMaxSize(),
                surfaceType = SurfaceType.TextureSurface,
                isOpaque = false,
                cameraManipulator = rememberCameraManipulator()
            ) {
                rememberModelInstance(modelLoader, GLASSES_MODEL_ASSET)?.let { instance ->
                    ModelNode(modelInstance = instance, scaleToUnits = 0.82f)
                }
            }
            Column(
                Modifier.align(Alignment.BottomStart).padding(17.dp)
                    .shadow(2.dp, RoundedCornerShape(12.dp))
                    .background(Color(0xEFFFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("JARVIS GLASSES", color = Ink, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text("Modèle 3D interactif · CC0", color = Muted, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun StatusPill(label: String) {
    Surface(color = Color(0xFFF1EAE2), shape = RoundedCornerShape(30.dp)) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = Bronze, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickTile(
    icon: String, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit
) {
    Card(
        onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Paper),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(icon, color = Bronze, fontSize = 24.sp)
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DeviceContent(onOpenBluetooth: () -> Unit, onOpenWifi: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Vos lunettes", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Les lunettes se connectent directement à votre téléphone Android, qui exécute l’assistant Vanilla AI.",
            color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        GlassesHero()
        InfoRow("01", "Activez le Bluetooth",
            "Vérifiez que le Bluetooth du téléphone est activé.")
        InfoRow("02", "Préparez les lunettes",
            "Mettez-les en mode association selon la procédure du fabricant.")
        InfoRow("03", "Associez-les",
            "Sélectionnez les lunettes dans la liste des appareils Android.")
        Button(
            onClick = onOpenBluetooth, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) { Text("Ouvrir les paramètres Bluetooth") }
        OutlinedButton(onClick = onOpenWifi, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("Connecter le Wi-Fi caméra JARVIS") }
        Text("Rejoignez le réseau JARVIS-GLASSES puis vérifiez le flux à 192.168.4.1:81/stream. Le récepteur Android est ajouté ; son affichage et l’envoi des images au modèle de vision restent à raccorder.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        Surface(color = Color(0xFFF2EEE8), shape = RoundedCornerShape(16.dp)) {
            Text(
                "La caméra OV3660 de l’ESP32-S3-CAM transmet ses images au téléphone par le Wi-Fi local JARVIS-GLASSES. L’ESP32 fournit le flux MJPEG ; Android reçoit les images et les envoie au moteur de vision. Le Bluetooth reste destiné à l’audio ou à des commandes BLE futures.",
                Modifier.padding(14.dp), color = Muted,
                fontSize = 11.sp, lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun InfoRow(number: String, title: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Surface(shape = CircleShape, color = Color(0xFFEFE5DA)) {
            Text(number, Modifier.padding(10.dp), color = Bronze,
                fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
    voiceControlEnabled: Boolean, onVoiceControlChange: (Boolean) -> Unit,
    translationEnabled: Boolean, onTranslationChange: (Boolean) -> Unit,
    assistantEnabled: Boolean, onAssistantChange: (Boolean) -> Unit
) {
    val languages = listOf(
        "Français", "English", "Español", "Deutsch", "العربية",
        "Português", "中文", "日本語"
    )
    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Text("Réglages", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Configurez directement sur le téléphone le cerveau JARVIS et les fonctions des lunettes.",
            color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        Card(shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Paper)) {
            Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("LANGUE DE PRÉFÉRENCE", color = Muted, fontSize = 10.sp,
                    letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(
                        onClick = onLanguageClick, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp)
                    ) { Text("Langue : $preferredLanguage") }
                    DropdownMenu(expanded = languageMenu, onDismissRequest = onDismissLanguage) {
                        languages.forEach { language ->
                            DropdownMenuItem(
                                text = { Text(language) },
                                onClick = { onSelectLanguage(language) }
                            )
                        }
                    }
                }
                HorizontalDivider(color = Line)
                PreferenceSwitch("Réponses vocales", "Vanilla répond dans les haut-parleurs",
                    voiceEnabled, onVoiceChange)
                HorizontalDivider(color = Line)
                PreferenceSwitch("Commandes vocales", "Activation et commandes parlées sur les lunettes",
                    voiceControlEnabled, onVoiceControlChange)
                HorizontalDivider(color = Line)
                PreferenceSwitch("Traduction", "Préférence de traduction multilingue",
                    translationEnabled, onTranslationChange)
                HorizontalDivider(color = Line)
                PreferenceSwitch("Assistant intelligent", "Préférence d’activation de l’assistant",
                    assistantEnabled, onAssistantChange)
            }
        }
        Surface(color = Color(0xFFF2EEE8), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Préférences enregistrées localement", color = Bronze,
                    fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "Les réglages sont enregistrés sur le téléphone, qui héberge l’assistant. Leur transmission aux lunettes dépend du protocole BLE/Wi-Fi pris en charge par leur firmware.",
                    color = Muted, fontSize = 11.sp, lineHeight = 17.sp
                )
            }
        }
        Text("Vanilla AI tourne sur Android. Pour traiter la caméra et le microphone des lunettes, l’application doit recevoir leur flux réel via leur protocole sans fil compatible.",
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun PreferenceSwitch(
    title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
