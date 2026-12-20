package app.currencyconvert.pen2ars.ui

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.currencyconvert.pen2ars.core.MoneyFormatter
import app.currencyconvert.pen2ars.core.SourceId
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SourceId.country: String get() = if (this == SourceId.PERU) "Perú" else "Argentina"
private val SourceId.minDecimals: Int get() = if (this == SourceId.PERU) 3 else 0

private fun formatTime(ms: Long, nowMs: Long): String {
    val zone = ZoneId.systemDefault()
    val t = Instant.ofEpochMilli(ms).atZone(zone)
    val sameDay = t.toLocalDate() == Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    return t.format(DateTimeFormatter.ofPattern(if (sameDay) "HH:mm:ss" else "dd/MM HH:mm"))
}

@Composable
fun MainScreen(vm: MainViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()
    val fmt = remember { MoneyFormatter(Locale.getDefault()) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showHistory by remember { mutableStateOf(false) }
    val conversion = s.conversion
    val keypadHeight = (LocalConfiguration.current.screenHeightDp * 0.38f).coerceIn(250f, 360f).dp

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp),
    ) {
        Header(s, onRefresh = vm::refreshNow)
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatusBanner(s)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SourceId.entries.forEach { id -> RateCard(id, s, fmt, Modifier.weight(1f)) }
            }
            InputCard(s, fmt)
            ResultCard(
                ars = conversion?.let { fmt.money(it.ars) },
                usd = conversion?.let { fmt.money(it.usdRounded) },
                decimalChar = fmt.decimalSeparator,
                hasHistory = s.history.isNotEmpty(),
                onHistory = { showHistory = true },
            )
        }
        Spacer(Modifier.height(10.dp))
        Keypad(
            modifier = Modifier.fillMaxWidth().height(keypadHeight),
            decimalChar = fmt.decimalSeparator,
            copyEnabled = conversion != null,
            onDigit = vm::onDigit,
            onDecimal = vm::onDecimal,
            onBackspace = vm::onBackspace,
            onClear = vm::onClear,
            onCopy = {
                conversion?.let {
                    clipboard.setText(AnnotatedString(fmt.plain(it.ars)))
                    vm.recordHistory()
                    if (Build.VERSION.SDK_INT < 33) {   // Android 13+ ya muestra su propio aviso
                        Toast.makeText(context, "Copiado: \$ ${fmt.money(it.ars)}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
        Spacer(Modifier.height(12.dp))
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Cerrar") } },
            title = { Text("Últimas conversiones") },
            text = {
                Column {
                    s.history.forEach { e ->
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable { vm.loadFromHistory(e); showHistory = false }
                                .padding(vertical = 8.dp),
                        ) {
                            Text("S/ ${fmt.money(e.soles)}  →  \$ ${fmt.money(e.ars)}", fontWeight = FontWeight.Medium)
                            Text(
                                "${formatTime(e.atMs, s.nowMs)} · PE ${fmt.rate(e.penSell, 3)} · AR ${fmt.rate(e.arsSell, 0)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.Muted,
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun Header(s: UiState, onRefresh: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Currency Convert", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AppColors.Ink)
            Text("PEN → ARS · USD paralelo PE / blue AR", style = MaterialTheme.typography.labelSmall, color = AppColors.Muted)
        }
        ConnectionChip(s.online)
        IconButton(onClick = onRefresh) {
            if (s.refreshing) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar cotizaciones", tint = AppColors.Primary)
            }
        }
    }
}

@Composable
private fun ConnectionChip(online: Boolean) {
    val bg = if (online) Color(0xFFE6F4EA) else AppColors.OffBg
    val fg = if (online) AppColors.Ok else AppColors.Off
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
        Spacer(Modifier.width(6.dp))
        Text(if (online) "En línea" else "SIN CONEXIÓN", color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatusBanner(s: UiState) {
    val ids = SourceId.entries
    val failed = ids.filter { s.sources.getValue(it).lastError != null }
    val anyStale = ids.any { s.sources.getValue(it).isStale(s.nowMs) }
    val lastOk = s.sources.values.mapNotNull { it.rate?.fetchedAtMs }.maxOrNull()
    val lastText = lastOk?.let { "Última actualización: ${formatTime(it, s.nowMs)}" }

    val (bg, fg, text) = when {
        !s.online -> Triple(
            AppColors.OffBg, AppColors.Off,
            "SIN CONEXIÓN. Se usan las últimas cotizaciones guardadas; no son en tiempo real. " +
                (lastText ?: "Todavía no hay cotizaciones guardadas: conectate a Internet."),
        )
        failed.isNotEmpty() -> Triple(
            AppColors.WarnBg, AppColors.Warn,
            "Cotización DESACTUALIZADA. " + failed.joinToString(" ") {
                val had = s.sources.getValue(it).rate != null
                "${it.country}: ${s.sources.getValue(it).lastError}" + if (had) " (se muestra el último valor válido)." else " (sin valor guardado)."
            },
        )
        anyStale -> Triple(AppColors.WarnBg, AppColors.Warn, if (s.refreshing || !s.loaded) "Actualizando cotizaciones…" else "Cotizaciones desactualizadas. ${lastText.orEmpty()}")
        else -> Triple(Color.Transparent, AppColors.Ok, "Cotizaciones al día · ${lastText.orEmpty()}")
    }
    Text(
        text,
        color = fg,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg)
            .padding(horizontal = if (bg == Color.Transparent) 2.dp else 12.dp, vertical = if (bg == Color.Transparent) 0.dp else 8.dp),
    )
}

@Composable
private fun RateCard(id: SourceId, s: UiState, fmt: MoneyFormatter, modifier: Modifier) {
    val st = s.sources.getValue(id)
    val rate = st.rate
    val stale = st.isStale(s.nowMs)
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(AppColors.Surface)
            .border(BorderStroke(1.dp, if (stale) AppColors.Warn.copy(alpha = 0.5f) else AppColors.Line), RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Text(id.label, fontSize = 11.sp, color = AppColors.Muted, fontWeight = FontWeight.Medium)
        Text(
            rate?.let { fmt.rate(it.value, id.minDecimals) } ?: "—",
            fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Ink,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Text("Fuente: ${id.host}", fontSize = 10.sp, color = AppColors.Muted)
        if (rate != null) {
            Text("Obtenida: ${formatTime(rate.fetchedAtMs, s.nowMs)}", fontSize = 10.sp, color = AppColors.Muted)
            rate.sourceTimeMs?.let { Text("Dato de la fuente: ${formatTime(it, s.nowMs)}", fontSize = 10.sp, color = AppColors.Muted) }
        }
        if (stale) Text("DESACTUALIZADA", fontSize = 10.sp, color = AppColors.Warn, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InputCard(s: UiState, fmt: MoneyFormatter) {
    val empty = s.input.isEmpty
    val shown = if (empty) "0" + fmt.decimalSeparator + "00" else fmt.input(s.input)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Surface)
            .border(BorderStroke(1.dp, AppColors.Line), RoundedCornerShape(20.dp)).padding(16.dp),
    ) {
        Text("SOLES PERUANOS (PEN)", fontSize = 11.sp, letterSpacing = 1.sp, color = AppColors.Muted, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("S/", fontSize = 22.sp, color = AppColors.Muted, modifier = Modifier.padding(end = 8.dp, bottom = 6.dp))
            FitText(shown, 40f, if (empty) AppColors.Muted.copy(alpha = 0.55f) else AppColors.Ink)
        }
    }
}

@Composable
private fun ResultCard(ars: String?, usd: String?, decimalChar: Char, hasHistory: Boolean, onHistory: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Navy).padding(16.dp)) {
        Text("PESOS ARGENTINOS (ARS)", fontSize = 11.sp, letterSpacing = 1.sp, color = AppColors.NavyMuted, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("\$", fontSize = 24.sp, color = AppColors.NavyMuted, modifier = Modifier.padding(end = 8.dp, bottom = 6.dp))
            FitText(ars ?: "0" + decimalChar + "00", 44f, if (ars == null) AppColors.NavyMuted else Color.White)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (usd != null) "Equivale a US$ $usd" else "Esperando cotizaciones…",
                fontSize = 13.sp, color = AppColors.NavyMuted, modifier = Modifier.weight(1f),
            )
            if (hasHistory) TextButton(onClick = onHistory) { Text("Historial", color = Color.White) }
        }
    }
}

/** Texto de una línea que reduce su tamaño según la cantidad de caracteres para no desbordar. */
@Composable
private fun FitText(text: String, maxSp: Float, color: Color) {
    val sp = (maxSp * (12f / maxOf(12, text.length))).coerceAtLeast(18f)
    Text(
        text, color = color, fontSize = sp.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
        style = TextStyle(fontFeatureSettings = "tnum"),
    )
}

@Composable
private fun Keypad(
    modifier: Modifier,
    decimalChar: Char,
    copyEnabled: Boolean,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCopy: () -> Unit,
) {
    val gap = 8.dp
    BoxWithConstraints(modifier) {
        val keyH = (maxHeight - gap * 3) / 4
        val keyW = (maxWidth - gap * 3) / 4
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for (row in listOf("789", "456", "123")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { c -> Key(c.toString(), keyW, keyH, AppColors.Surface, AppColors.Ink, border = true) { onDigit(c) } }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Key("0", keyW * 2 + gap, keyH, AppColors.Surface, AppColors.Ink, border = true) { onDigit('0') }
                    Key(decimalChar.toString(), keyW, keyH, AppColors.Surface, AppColors.Ink, border = true) { onDecimal() }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Key("⌫", keyW, keyH, AppColors.KeyFn, AppColors.Ink) { onBackspace() }
                Key("C", keyW, keyH, AppColors.KeyFn, AppColors.Off) { onClear() }
                Key("Copiar", keyW, keyH * 2 + gap, AppColors.Primary, Color.White, fontSize = 15.sp, enabled = copyEnabled) { onCopy() }
            }
        }
    }
}

@Composable
private fun Key(
    label: String,
    width: Dp,
    height: Dp,
    container: Color,
    content: Color,
    fontSize: TextUnit = 26.sp,
    border: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.size(width, height).alpha(if (enabled) 1f else 0.45f).clip(shape).background(container)
            .then(if (border) Modifier.border(BorderStroke(1.dp, AppColors.Line), shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = content, fontSize = fontSize, fontWeight = FontWeight.Medium)
    }
}
