package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AiRequestAssessment
import com.example.data.ChatMessage
import com.example.data.UiState
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "AiViewModel"

class AiViewModel(
    private val aiRepository: AiRepository = AiRepository()
) : ViewModel() {

    private val modelHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Hi! I'm LifeSaver Assistant. Ask me about the blood donation process, blood group compatibility, preparation tips, or post-donation care.\n\nReminder: Only qualified healthcare professionals can confirm medical eligibility.",
                timestampLabel = "Ready"
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val chatState: StateFlow<UiState<Unit>> = _chatState.asStateFlow()

    private val _assessmentState = MutableStateFlow<UiState<AiRequestAssessment>>(UiState.Idle)
    val assessmentState: StateFlow<UiState<AiRequestAssessment>> = _assessmentState.asStateFlow()

    private val _searchInsightState = MutableStateFlow<UiState<Pair<List<String>, String>>>(UiState.Idle)
    val searchInsightState: StateFlow<UiState<Pair<List<String>, String>>> = _searchInsightState.asStateFlow()

    fun sendChatMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _chatState.value is UiState.Loading) return

        val timeNow = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            fromUser = true,
            text = trimmed,
            timestampLabel = timeNow
        )
        val assistantId = UUID.randomUUID().toString()
        _messages.value = _messages.value + userMsg
        _chatState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamChatReply(
                    history = modelHistory.toList(),
                    userMessage = trimmed,
                    onChunk = { accumulated ->
                        val current = _messages.value.toMutableList()
                        val idx = current.indexOfFirst { it.id == assistantId }
                        val updated = ChatMessage(
                            id = assistantId,
                            fromUser = false,
                            text = accumulated,
                            timestampLabel = timeNow
                        )
                        if (idx >= 0) current[idx] = updated else current.add(updated)
                        _messages.value = current
                    }
                )
                if (reply.isNotBlank()) {
                    modelHistory.add(content("user") { text(trimmed) })
                    modelHistory.add(content("model") { text(reply) })
                    _chatState.value = UiState.Success(Unit)
                } else {
                    _chatState.value = UiState.Error("Assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatState.value = UiState.Error("The AI assistant timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatState.value = UiState.Error(
                    e.localizedMessage ?: "Unable to reach LifeSaver AI right now."
                )
            }
        }
    }

    fun clearChatError() {
        if (_chatState.value is UiState.Error) _chatState.value = UiState.Idle
    }

    fun analyzeRequest(
        patientLabel: String,
        bloodGroup: String,
        unitsNeeded: Int,
        hospitalName: String,
        hospitalArea: String,
        priority: String,
        notes: String,
        existingOpenRequestsSummary: String
    ) {
        _assessmentState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.analyzeEmergencyRequest(
                    patientLabel, bloodGroup, unitsNeeded, hospitalName, hospitalArea,
                    priority, notes, existingOpenRequestsSummary
                )
                _assessmentState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Request assessment timed out", e)
                _assessmentState.value = UiState.Error("AI screening timed out. You can still submit the request directly.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Request assessment failed", e)
                _assessmentState.value = UiState.Error(
                    e.localizedMessage ?: "AI screening unavailable right now."
                )
            }
        }
    }

    fun resetAssessment() {
        _assessmentState.value = UiState.Idle
    }

    fun fetchSearchInsight(
        bloodGroup: String,
        query: String,
        compatibleDonorCount: Int,
        nearbyAreas: List<String>
    ) {
        _searchInsightState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.getSmartSearchInsight(
                    bloodGroup, query, compatibleDonorCount, nearbyAreas
                )
                _searchInsightState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Search insight timed out", e)
                _searchInsightState.value = UiState.Error("Smart suggestions timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Search insight failed", e)
                _searchInsightState.value = UiState.Error(
                    e.localizedMessage ?: "Smart suggestions unavailable."
                )
            }
        }
    }
}
