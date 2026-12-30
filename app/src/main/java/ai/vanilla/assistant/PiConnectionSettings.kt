package ai.vanilla.assistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PiConnectionSettings() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vanilla_companion", 0) }
    var endpoint by remember {
        mutableStateOf(prefs.getString("pi_endpoint", "") ?: "")
    }
    var pairingToken by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Aucune synchronisation effectuée.") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFEFC))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "CONNEXION AU RASPBERRY PI",
                    color = Color(0xFF81766C),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                Text(
                    "Synchronisation Wi-Fi sécurisée",
                    color = Color(0xFF27231F),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Saisissez l’adresse HTTPS du service Vanilla sur le Pi, ou son adresse IP privée sur votre réseau local. Le jeton est demandé à chaque synchronisation et n’est pas enregistré.",
                    color = Color(0xFF81766C),
                    fontSize = 11.sp
                )
            }
            OutlinedTextField(
                value = endpoint,
                onValueChange = {
                    endpoint = it
                    prefs.edit().putString("pi_endpoint", it).apply()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Adresse du Raspberry Pi") },
                placeholder = { Text("https://vanilla.local:8443") },
                singleLine = true
            )
            OutlinedTextField(
                value = pairingToken,
                onValueChange = { pairingToken = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Jeton de liaison") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        status = "Envoi des réglages…"
                        try {
                            val result = withContext(Dispatchers.IO) {
                                PiWifiTransport.syncConfiguration(context, endpoint, pairingToken)
                            }
                            status = "Confirmé par le Pi : $result"
                        } catch (error: Exception) {
                            status = "Échec : ${error.message ?: "connexion impossible"}"
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy && endpoint.isNotBlank() && pairingToken.length >= 16,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp)
            ) {
                Text(if (busy) "SYNCHRONISATION…" else "ENVOYER LES RÉGLAGES")
            }
            Text(
                status,
                color = if (status.startsWith("Confirmé")) Color(0xFF39734D) else Color(0xFF81766C),
                fontSize = 11.sp
            )
            Text(
                "Le service du Raspberry Pi doit répondre à /api/v1/config et retourner applied=true. Aucun succès n’est affiché sans cet accusé de réception. Bluetooth reste disponible pour l’association et l’audio ; le transfert BLE de données attend le protocole GATT du firmware.",
                color = Color(0xFF81766C),
                fontSize = 10.sp
            )
        }
    }
}
