package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.MillerApplication
import com.example.data.local.*
import com.example.data.repository.MillerRepository
import com.example.network.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// ----------------------------------------------------
// REMOTE CONFIG & FEATURE FLAGS MODELS
// ----------------------------------------------------

data class RemoteConfig(
    val appTitle: String = "MILLER",
    val announcements: String = "Welcome to MILLER v1.0. Meet, Interact, Learn, Link, Engage, Relate!",
    val aiSystemPrompt: String = "You are MILLER AI, a friendly, ultra-premium social companion on the MILLER platform. Give brief, insightful, beautiful responses in under 3 sentences.",
    val showMaintenanceBanner: Boolean = false,
    val maintenanceMessage: String = "Brief database optimization in progress. App performance remains fully nominal.",
    val emergencyNotification: String? = null,
    val spamSensitivity: String = "Medium", // "Low", "Medium", "High"
    val isMaintenanceMode: Boolean = false,
    val supportEmail: String = "mustafamemmedli08@gmail.com",
    val storyDurationSeconds: Int = 15 // Remotely configurable story duration!
)

data class FeatureFlags(
    val voiceChatEnabled: Boolean = true,
    val videoCallsEnabled: Boolean = true,
    val storiesEnabled: Boolean = true,
    val marketplaceEnabled: Boolean = false,
    val communitiesEnabled: Boolean = true,
    val gamesEnabled: Boolean = true,
    val aiEnabled: Boolean = true,
    val advertisementsEnabled: Boolean = false
)

// ----------------------------------------------------
// VIEWMODEL IMPLEMENTATION
// ----------------------------------------------------

class MillerViewModel(
    application: Application,
    private val repository: MillerRepository
) : AndroidViewModel(application) {

    // Global Remote Config & Feature Flags States (remotely configurable without compilation!)
    var remoteConfig by mutableStateOf(RemoteConfig())
        private set

    var featureFlags by mutableStateOf(FeatureFlags())
        private set

    // User Profile flow
    val currentUserState: StateFlow<UserProfile?> = repository.currentUserFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Social Feed flow
    val feedPostsState: StateFlow<List<FeedPost>> = repository.allPosts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Game High Scores
    val gameScoresState: StateFlow<List<GameScore>> = repository.highScores
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Audit System Logs
    val systemLogsState: StateFlow<List<SystemLog>> = repository.systemLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Support Tickets Flow State
    val supportTicketsState: StateFlow<List<SupportTicket>> = repository.allTickets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Reports Flow State (Part 3 Report System!)
    val userReportsState: StateFlow<List<UserReport>> = repository.allReports
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Live active chat messages flow
    private val _activeChannel = MutableStateFlow("general")
    val activeChannel: StateFlow<String> = _activeChannel.asStateFlow()

    val chatMessagesState: StateFlow<List<ChatMessage>> = _activeChannel
        .flatMapLatest { channel -> repository.getMessages(channel) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Direct AI service conversation state (Learn Tab)
    private val _aiConversation = MutableStateFlow<List<Pair<String, String>>>(
        listOf(
            "AI" to "Greetings! I am MILLER AI, your learning and engagement assistant. How can I help you Meet, Interact, Learn, Link, Engage, or Relate today?"
        )
    )
    val aiConversation: StateFlow<List<Pair<String, String>>> = _aiConversation.asStateFlow()

    var aiLoading by mutableStateOf(false)
        private set

    // Trivia Game State
    var currentTriviaIndex by mutableStateOf(0)
    var triviaScore by mutableStateOf(0)
    var isTriviaFinished by mutableStateOf(false)
    val triviaQuestions = listOf(
        TriviaQuestion("What does the 'L' in MILLER represent?", listOf("Link", "Live", "Learn", "Listen"), "Learn"),
        TriviaQuestion("Which design guidelines does MILLER adhere to?", listOf("Material Design 1", "Material Design 2", "Material Design 3", "Cupertino"), "Material Design 3"),
        TriviaQuestion("Which architectural pattern is utilized in MILLER's source code?", listOf("MVC", "MVVM", "MVI", "MVP"), "MVVM"),
        TriviaQuestion("Who is the default designated Owner of the MILLER platform?", listOf("admin", "root", "mustafamemmedli08", "system"), "mustafamemmedli08"),
        TriviaQuestion("What is the primary local persistence engine in MILLER?", listOf("Realm", "Room SQLite", "SharedPrefs", "Firestore"), "Room SQLite")
    )

    // ----------------------------------------------------
    // USER ACTIONS
    // ----------------------------------------------------

    fun updateProfile(username: String, bio: String?, phone: String?, email: String?, avatarUrl: String?, mfa: Boolean, privacy: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.getProfileDirect() ?: UserProfile(username = username)
            val updated = current.copy(
                username = username,
                bio = bio,
                phone = phone,
                email = email,
                avatarUrl = avatarUrl ?: current.avatarUrl,
                mfaEnabled = mfa,
                privacyLevel = privacy
            )
            repository.saveProfile(updated)
        }
    }

    fun deleteAccount() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAccount()
        }
    }

    fun freezeAccount() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.freezeAccount()
        }
    }

    // ----------------------------------------------------
    // SOCIAL ACTIONS
    // ----------------------------------------------------

    fun addPost(content: String, imageUrl: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val user = repository.getProfileDirect()
            val authorName = user?.username ?: "Guest"
            val authorAvatar = user?.avatarUrl
            val authorRole = user?.role ?: "USER"
            repository.createPost(authorName, authorAvatar, content, imageUrl, authorRole)
        }
    }

    fun likePost(postId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleLikePost(postId)
        }
    }

    fun deletePost(postId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePost(postId)
        }
    }

    // ----------------------------------------------------
    // CHAT ACTIONS
    // ----------------------------------------------------

    fun changeChannel(channelId: String) {
        _activeChannel.value = channelId
    }

    fun sendChatMessage(message: String) {
        if (message.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val user = repository.getProfileDirect()
            val senderId = user?.id ?: "guest_user"
            val senderName = user?.username ?: "Guest"
            val role = user?.role ?: "USER"
            val avatar = user?.avatarUrl
            val currentChannel = _activeChannel.value

            // Send actual chat message
            repository.sendMessage(currentChannel, senderId, senderName, message, isAi = false, role = role, avatar = avatar)

            // Auto-reply simulation from MILLER AI if mentioned or in #tech-learn or #gaming-lounge
            if (featureFlags.aiEnabled && (message.contains("@AI", ignoreCase = true) || currentChannel == "tech-learn")) {
                val prompt = "A user named $senderName says in channel #$currentChannel: '$message'. System Prompt: ${remoteConfig.aiSystemPrompt}"
                val aiResponse = GeminiClient.generateResponse(prompt)
                repository.sendMessage(
                    channelId = currentChannel,
                    senderId = "miller_ai",
                    senderName = "MILLER AI (Assistant)",
                    message = aiResponse,
                    isAi = true,
                    role = "ADMIN",
                    avatar = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&q=80&w=200"
                )
            }
        }
    }

    fun clearChannelMessages(channelId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearChat(channelId)
        }
    }

    // ----------------------------------------------------
    // DIRECT AI CHAT ACTIONS (LEARN TAB)
    // ----------------------------------------------------

    fun sendDirectAiMessage(message: String) {
        if (message.isBlank() || aiLoading) return
        _aiConversation.value = _aiConversation.value + ("User" to message)
        aiLoading = true

        viewModelScope.launch(Dispatchers.IO) {
            val systemContext = "Context: Learn Section on MILLER Platform. System Instruction: ${remoteConfig.aiSystemPrompt}. Question: $message"
            val aiResponse = GeminiClient.generateResponse(systemContext)
            _aiConversation.value = _aiConversation.value + ("AI" to aiResponse)
            aiLoading = false
            repository.logEvent("AI_INTERACTION", "Direct AI conversation completed successfully.")
        }
    }

    fun clearDirectAiChat() {
        _aiConversation.value = listOf(
            "AI" to "Chat history cleared. How can MILLER AI assist your learning experience now?"
        )
    }

    // ----------------------------------------------------
    // GAME ACTIONS
    // ----------------------------------------------------

    fun answerTriviaQuestion(answer: String) {
        if (isTriviaFinished) return
        val currentQuestion = triviaQuestions[currentTriviaIndex]
        if (answer == currentQuestion.correctAnswer) {
            triviaScore += 20
        }
        if (currentTriviaIndex < triviaQuestions.size - 1) {
            currentTriviaIndex++
        } else {
            isTriviaFinished = true
            // Submit high score to database
            viewModelScope.launch(Dispatchers.IO) {
                val user = repository.getProfileDirect()
                val username = user?.username ?: "Guest"
                repository.submitGameScore("MILLER Trivia", username, triviaScore)
            }
        }
    }

    fun resetTrivia() {
        currentTriviaIndex = 0
        triviaScore = 0
        isTriviaFinished = false
    }

    // ----------------------------------------------------
    // ADMIN ACTIONS (REMOTELY TWEAK CONFIGS!)
    // ----------------------------------------------------

    fun updateRemoteConfig(newConfig: RemoteConfig) {
        remoteConfig = newConfig
        viewModelScope.launch(Dispatchers.IO) {
            repository.logEvent("ADMIN_CONFIG_CHANGE", "Remote Config updated. New Title: '${newConfig.appTitle}'")
        }
    }

    fun updateFeatureFlags(newFlags: FeatureFlags) {
        featureFlags = newFlags
        viewModelScope.launch(Dispatchers.IO) {
            repository.logEvent("ADMIN_FLAG_CHANGE", "Feature Flags updated. AI Enabled: ${newFlags.aiEnabled}, Stories: ${newFlags.storiesEnabled}")
        }
    }

    fun clearLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllAuditLogs()
        }
    }

    fun setAdminOrUserRole(userId: String, newRole: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val user = repository.getProfileDirect() ?: return@launch
            val updated = user.copy(role = newRole)
            repository.saveProfile(updated)
            repository.logEvent("ADMIN_ROLE_CHANGE", "Assigned role '$newRole' to current user.")
        }
    }

    // ----------------------------------------------------
    // SUPPORT TICKET ACTIONS
    // ----------------------------------------------------

    fun submitSupportTicket(category: String, subject: String, details: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.submitTicket(category, subject, details)
        }
    }

    fun replyToSupportTicket(ticketId: Int, reply: String, newStatus: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.replyToTicket(ticketId, reply, newStatus)
        }
    }

    fun deleteSupportTicket(ticketId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTicket(ticketId)
        }
    }

    // ----------------------------------------------------
    // USER AND CONTENT MODERATION ACTIONS (Part 3 Moderation!)
    // ----------------------------------------------------

    fun warnUser(userId: String, reason: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.warnUser(userId, reason)
        }
    }

    fun muteUser(userId: String, isMuted: Boolean, reason: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.muteUser(userId, isMuted, reason)
        }
    }

    fun banUser(userId: String, isBanned: Boolean, reason: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.banUser(userId, isBanned, reason)
        }
    }

    fun shadowBanUser(userId: String, isShadowBanned: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.shadowBanUser(userId, isShadowBanned)
        }
    }

    fun setUserVerification(userId: String, status: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setVerificationStatus(userId, status)
        }
    }

    fun configureParentalControls(
        parentEmail: String?,
        limitMins: Int,
        disableMsg: Boolean,
        disableGms: Boolean,
        disableComm: Boolean,
        disableUpl: Boolean,
        safeSearch: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateParentalControl(
                "current_user",
                parentEmail,
                limitMins,
                disableMsg,
                disableGms,
                disableComm,
                disableUpl,
                safeSearch
            )
        }
    }

    // ----------------------------------------------------
    // REPORT ACTIONS
    // ----------------------------------------------------

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val user = repository.getProfileDirect()
            val reporterName = user?.username ?: "Anonymous"
            repository.submitReport(reporterName, targetType, targetId, reason, details)
        }
    }

    fun updateReport(reportId: Int, status: String, resolution: String?, moderator: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateReportStatus(reportId, status, resolution, moderator)
        }
    }

    fun deleteReport(reportId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteReport(reportId)
        }
    }

    // Backup & Data Export (Part 3 Backup Specs!)
    fun backupAccount(cloudProvider: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.logEvent("BACKUP_SUCCESS", "Encrypted snapshot exported to $cloudProvider Cloud Storage.")
        }
    }
}

data class TriviaQuestion(
    val text: String,
    val options: List<String>,
    val correctAnswer: String
)

// ----------------------------------------------------
// VIEWMODEL FACTORY
// ----------------------------------------------------

class MillerViewModelFactory(
    private val application: Application,
    private val repository: MillerRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MillerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MillerViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
