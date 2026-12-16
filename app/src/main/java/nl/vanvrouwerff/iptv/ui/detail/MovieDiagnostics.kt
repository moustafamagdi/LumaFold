package nl.vanvrouwerff.iptv.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun MovieDiagnostics(state: MovieDetailState, retry: () -> Unit, close: () -> Unit) {
    ProviderDiagnostics("Movie", "get_vod_info", state.report, state.reportStatus, retry, close)
}

@Composable
internal fun ProviderDiagnostics(kind: String, endpoint: String, json: String?, status: String, retry: () -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val title = "$kind Diagnostics"
    var feedback by remember(json) { mutableStateOf("") }
    val pending = remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val contents = pending.value
        pending.value = null
        if (uri != null && contents != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use { it.write(contents) } }.isSuccess
            }
            Toast.makeText(context, if (ok) "JSON saved" else "Save failed", Toast.LENGTH_SHORT).show()
        }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF090F1E)).padding(14.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(enabled = json != null, onClick = {
                    if (json == null) return@Button
                    val copied = json.length < 350000 && runCatching {
                        val clip = ClipData.newPlainText(title, json)
                        clip.description.extras = PersistableBundle().apply {
                            putBoolean("android.content.extra.IS_SENSITIVE", true)
                        }
                        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
                    }.isSuccess
                    feedback = if (copied) "Copied JSON" else "Cannot copy. Use Save JSON."
                }) { Text("Copy JSON") }
                OutlinedButton(enabled = json != null, onClick = {
                    pending.value = json
                    runCatching { save.launch("${kind.lowercase()}-diagnostics.json") }.onFailure { feedback = "File picker unavailable" }
                }) { Text("Save JSON", color = Color.White) }
                TextButton(onClick = retry) { Text("Refresh", color = Color.White) }
                TextButton(onClick = close) { Text("Close", color = Color.White) }
            }
            Text("$title   /   Xtream · $endpoint", color = Color(0xFF68E2C0), fontSize = 17.sp)
            Text(feedback.ifEmpty { "Credentials and links are masked. Review before sharing." }, color = Color.LightGray, fontSize = 13.sp)
            key(json) {
                val preview = remember(json, status) {
                    if (json != null && json.length > 24000) json.take(24000) + "\n… Preview only. Save JSON for the full response." else json ?: status
                }
                Text(preview, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 14.sp,
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).focusable().background(Color(0xff14223b),androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).padding(14.dp))
            }
        }
    }
}

