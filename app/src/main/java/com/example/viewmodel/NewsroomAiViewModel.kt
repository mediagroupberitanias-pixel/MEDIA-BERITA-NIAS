package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BeritaNiasAiRepository
import com.example.ai.GeneratedArticleDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AiTextUiState {
    data object Idle : AiTextUiState
    data object Loading : AiTextUiState
    data class Streaming(val text: String) : AiTextUiState
    data class Success(val text: String) : AiTextUiState
    data class Error(val message: String) : AiTextUiState
}

sealed interface AiDraftUiState {
    data object Idle : AiDraftUiState
    data object Loading : AiDraftUiState
    data class Success(val draft: GeneratedArticleDraft) : AiDraftUiState
    data class Error(val message: String) : AiDraftUiState
}

class NewsroomAiViewModel(
    private val aiRepository: BeritaNiasAiRepository
) : ViewModel() {
    constructor() : this(BeritaNiasAiRepository())

    private val _summaryState = MutableStateFlow<AiTextUiState>(AiTextUiState.Idle)
    val summaryState: StateFlow<AiTextUiState> = _summaryState.asStateFlow()

    private val _tickerState = MutableStateFlow<AiTextUiState>(AiTextUiState.Idle)
    val tickerState: StateFlow<AiTextUiState> = _tickerState.asStateFlow()

    private val _draftState = MutableStateFlow<AiDraftUiState>(AiDraftUiState.Idle)
    val draftState: StateFlow<AiDraftUiState> = _draftState.asStateFlow()

    fun resetSummary() {
        _summaryState.value = AiTextUiState.Idle
    }

    fun resetDraft() {
        _draftState.value = AiDraftUiState.Idle
    }

    fun resetTicker() {
        _tickerState.value = AiTextUiState.Idle
    }

    fun summarizeArticle(title: String, body: String) {
        viewModelScope.launch {
            _summaryState.value = AiTextUiState.Loading
            try {
                val result = aiRepository.streamArticleSummary(title, body) { partial ->
                    _summaryState.value = AiTextUiState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _summaryState.value = AiTextUiState.Success(result)
                } else {
                    _summaryState.value = AiTextUiState.Error("Ringkasan kosong dari model.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Summary timed out", e)
                _summaryState.value = AiTextUiState.Error("Waktu ringkasan habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Summary generation failed", e)
                _summaryState.value = AiTextUiState.Error(
                    e.localizedMessage ?: "Gagal membuat ringkasan berita."
                )
            }
        }
    }

    fun generateBreakingTicker(headlines: List<String>, onGenerated: (String) -> Unit) {
        if (headlines.isEmpty()) {
            _tickerState.value = AiTextUiState.Error("Tambahkan berita terlebih dahulu sebelum membuat ticker.")
            return
        }
        viewModelScope.launch {
            _tickerState.value = AiTextUiState.Loading
            try {
                val result = aiRepository.generateBreakingTicker(headlines) { partial ->
                    _tickerState.value = AiTextUiState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _tickerState.value = AiTextUiState.Success(result)
                    onGenerated(result)
                } else {
                    _tickerState.value = AiTextUiState.Error("Teks ticker kosong dari model.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Ticker generation timed out", e)
                _tickerState.value = AiTextUiState.Error("Waktu pembuatan ticker habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ticker generation failed", e)
                _tickerState.value = AiTextUiState.Error(
                    e.localizedMessage ?: "Gagal membuat breaking ticker."
                )
            }
        }
    }

    fun generateArticleDraft(notes: String, location: String) {
        if (notes.trim().length < 5) {
            _draftState.value = AiDraftUiState.Error("Masukkan minimal 5 karakter catatan liputan.")
            return
        }
        viewModelScope.launch {
            _draftState.value = AiDraftUiState.Loading
            try {
                val draft = aiRepository.generateArticleDraft(notes, location)
                _draftState.value = AiDraftUiState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Draft generation timed out", e)
                _draftState.value = AiDraftUiState.Error("Waktu penyusunan draf habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft generation failed", e)
                _draftState.value = AiDraftUiState.Error(
                    e.localizedMessage ?: "Gagal menyusun draf berita."
                )
            }
        }
    }

    private companion object {
        const val TAG = "NewsroomAiVM"
    }
}
