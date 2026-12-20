package app.currencyconvert.pen2ars.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.currencyconvert.pen2ars.core.AmountInput
import app.currencyconvert.pen2ars.core.Converter
import app.currencyconvert.pen2ars.core.HistoryCodec
import app.currencyconvert.pen2ars.core.HistoryEntry
import app.currencyconvert.pen2ars.core.SourceId
import app.currencyconvert.pen2ars.core.SourceState
import app.currencyconvert.pen2ars.data.RateRepository
import app.currencyconvert.pen2ars.data.Storage
import app.currencyconvert.pen2ars.data.onlineFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

data class UiState(
    val loaded: Boolean = false,
    val input: AmountInput = AmountInput(),
    val sources: Map<SourceId, SourceState> = SourceId.entries.associateWith { SourceState() },
    val online: Boolean = true,
    val refreshing: Boolean = false,
    val nowMs: Long = System.currentTimeMillis(),
    val history: List<HistoryEntry> = emptyList(),
) {
    val pen: SourceState get() = sources.getValue(SourceId.PERU)
    val ars: SourceState get() = sources.getValue(SourceId.ARGENTINA)

    /** null hasta que existan las dos cotizaciones (nunca se inventan valores). */
    val conversion: Converter.Result?
        get() {
            val p = pen.rate ?: return null
            val a = ars.rate ?: return null
            return Converter.convert(input.value, p.value, a.value)
        }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val storage = Storage(app)
    private val repo = RateRepository(storage)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val refreshLock = Mutex()
    private var historyJob: Job? = null

    private val loadJob = viewModelScope.launch {
        val snap = storage.load()
        repo.restore(snap.rates)
        _state.update {
            it.copy(loaded = true, input = AmountInput.parse(snap.amount), history = HistoryCodec.decode(snap.history))
        }
    }

    init {
        viewModelScope.launch { repo.states.collect { s -> _state.update { it.copy(sources = s) } } }
    }

    /** Se ejecuta mientras la app está visible: actualiza al abrir y luego cada 60 s; reintenta al volver Internet. */
    suspend fun pollLoop() {
        loadJob.join()
        coroutineScope {
            launch {
                while (isActive) {
                    _state.update { it.copy(nowMs = System.currentTimeMillis()) }
                    delay(CLOCK_TICK_MS)
                }
            }
            launch {
                var previous: Boolean? = null
                getApplication<Application>().onlineFlow().collect { online ->
                    _state.update { it.copy(online = online) }
                    if (online && previous == false) refresh()
                    previous = online
                }
            }
            while (isActive) {
                refresh()
                delay(REFRESH_MS)
            }
        }
    }

    fun refreshNow() { viewModelScope.launch { refresh() } }

    private suspend fun refresh() {
        if (!_state.value.online) return          // sin Internet: se conservan los últimos valores guardados
        if (!refreshLock.tryLock()) return        // ya hay una actualización en curso
        try {
            _state.update { it.copy(refreshing = true) }
            repo.refreshAll()
        } finally {
            _state.update { it.copy(refreshing = false, nowMs = System.currentTimeMillis()) }
            refreshLock.unlock()
        }
    }

    // ---- Teclado ----
    fun onDigit(d: Char) = edit { it.digit(d) }
    fun onDecimal() = edit { it.decimalSeparator() }
    fun onBackspace() = edit { it.backspace() }
    fun onClear() = edit { it.clear() }
    fun loadFromHistory(e: HistoryEntry) = edit { AmountInput.parse(e.soles.toPlainString()) }

    private fun edit(f: (AmountInput) -> AmountInput) {
        val current = _state.value.input
        val next = f(current)
        if (next == current) return
        _state.update { it.copy(input = next) }
        viewModelScope.launch { storage.saveAmount(next.serialize()) }
        historyJob?.cancel()
        historyJob = viewModelScope.launch { delay(HISTORY_IDLE_MS); recordHistory() }
    }

    /** Guarda la conversión actual en el historial (al copiar, o tras unos segundos sin teclear). */
    fun recordHistory() {
        val s = _state.value
        val conv = s.conversion ?: return
        val pen = s.pen.rate ?: return
        val ars = s.ars.rate ?: return
        if (s.input.value.signum() == 0) return
        val entry = HistoryEntry(System.currentTimeMillis(), s.input.value, pen.value, ars.value, conv.ars)
        val next = HistoryCodec.push(s.history, entry)
        if (next === s.history) return
        _state.update { it.copy(history = next) }
        viewModelScope.launch { storage.saveHistory(HistoryCodec.encode(next)) }
    }

    private companion object {
        const val REFRESH_MS = 60_000L
        const val CLOCK_TICK_MS = 10_000L
        const val HISTORY_IDLE_MS = 2_500L
    }
}
