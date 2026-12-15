package nl.vanvrouwerff.iptv.ui.seriesdetail

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import nl.vanvrouwerff.iptv.IptvApp
import nl.vanvrouwerff.iptv.data.remote.HttpClient
import nl.vanvrouwerff.iptv.data.settings.SourceConfig
import nl.vanvrouwerff.iptv.data.xtream.MovieReport
import nl.vanvrouwerff.iptv.data.xtream.XtreamApi
import nl.vanvrouwerff.iptv.ui.detail.ProviderDiagnostics

@Composable
internal fun SeriesDiagnostics(seriesId: String, close: () -> Unit) {
    var attempt by remember(seriesId) { mutableStateOf(0) }
    var report by remember(seriesId, attempt) { mutableStateOf<String?>(null) }
    var status by remember(seriesId, attempt) { mutableStateOf("Loading seasons and episodes…") }
    LaunchedEffect(seriesId, attempt) {
        val cfg = IptvApp.get().settings.sourceConfig.first() as? SourceConfig.Xtream
        if (cfg == null) {
            status = "Requires an Xtream provider."
            return@LaunchedEffect
        }
        try {
            report = withContext(Dispatchers.IO) {
                val api = HttpClient.retrofitFor(cfg.host).create(XtreamApi::class.java)
                val raw = api.seriesReport(cfg.username, cfg.password, seriesId)
                MovieReport.render(raw, cfg.username, cfg.password)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: retrofit2.HttpException) {
            status = "HTTP ${e.code()}. Check your provider and tap Refresh."
        } catch (e: Exception) {
            status = "Could not read series JSON. Tap Refresh to retry."
        }
    }
    ProviderDiagnostics("Series", "get_series_info", report, status, { attempt++ }, close)
}
