package com.example.data.repository

import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class MillerRepository(private val millerDao: MillerDao) {

    // User Profile
    val currentUserFlow: Flow<UserProfile?> = millerDao.getCurrentUserFlow()

    suspend fun getProfileDirect(): UserProfile? {
        return millerDao.getCurrentUser()
    }

    suspend fun saveProfile(profile: UserProfile) {
        millerDao.insertOrUpdateProfile(profile)
        logEvent("PROFILE_UPDATE", "User updated profile name to '${profile.username}' with role '${profile.role}'")
    }

    suspend fun freezeAccount() {
        val current = millerDao.getCurrentUser()
        if (current != null) {
            val updated = current.copy(isFrozen = true)
            millerDao.insertOrUpdateProfile(updated)
            logEvent("ACCOUNT_FREEZE", "User froze their account.")
        }
    }

    suspend fun deleteAccount() {
        millerDao.deleteCurrentUser()
        logEvent("ACCOUNT_DELETE", "User deleted their account.")
    }

    // Feed / Social Posts
    val allPosts: Flow<List<FeedPost>> = millerDao.getAllPostsFlow()

    suspend fun createPost(authorName: String, authorAvatar: String?, content: String, imageUrl: String? = null, authorRole: String = "USER") {
        val post = FeedPost(
            authorName = authorName,
            authorRole = authorRole,
            authorAvatarUrl = authorAvatar,
            content = content,
            imageUrl = imageUrl
        )
        millerDao.insertPost(post)
        logEvent("POST_CREATED", "New post created by $authorName: '${content.take(30)}...'")
    }

    suspend fun toggleLikePost(postId: Int) {
        // Since we can update, let's load all posts or let the caller update.
        // We'll read the list, find the post, and toggle isLikedByMe and increment/decrement likes.
        val currentPosts = millerDao.getAllPostsFlow().firstOrNull() ?: return
        val matchedPost = currentPosts.find { it.id == postId } ?: return
        val newIsLiked = !matchedPost.isLikedByMe
        val newLikesCount = if (newIsLiked) matchedPost.likesCount + 1 else matchedPost.likesCount - 1
        millerDao.insertPost(matchedPost.copy(isLikedByMe = newIsLiked, likesCount = newLikesCount))
    }

    suspend fun deletePost(postId: Int) {
        millerDao.deletePostById(postId)
        logEvent("POST_DELETED", "Post ID $postId was deleted.")
    }

    // Chat / Messages
    fun getMessages(channelId: String): Flow<List<ChatMessage>> {
        return millerDao.getMessagesForChannelFlow(channelId)
    }

    suspend fun sendMessage(channelId: String, senderId: String, senderName: String, message: String, isAi: Boolean = false, role: String = "USER", avatar: String? = null) {
        val chatMessage = ChatMessage(
            channelId = channelId,
            senderId = senderId,
            senderName = senderName,
            senderRole = role,
            senderAvatarUrl = avatar,
            message = message,
            isAiResponse = isAi
        )
        millerDao.insertMessage(chatMessage)
    }

    suspend fun clearChat(channelId: String) {
        millerDao.clearChannelMessages(channelId)
        logEvent("CHAT_CLEARED", "Messages in channel $channelId were cleared by admin.")
    }

    // Games
    val highScores: Flow<List<GameScore>> = millerDao.getHighScoresFlow()

    suspend fun submitGameScore(gameName: String, username: String, score: Int) {
        val gameScore = GameScore(
            gameName = gameName,
            username = username,
            score = score
        )
        millerDao.insertScore(gameScore)
        logEvent("GAME_SCORE_SUBMISSION", "User $username achieved a score of $score in '$gameName'")
    }

    // Audit logs
    val systemLogs: Flow<List<SystemLog>> = millerDao.getSystemLogsFlow()

    suspend fun logEvent(action: String, details: String, performedBy: String = "System") {
        millerDao.insertLog(SystemLog(action = action, details = details, performedBy = performedBy))
    }

    suspend fun clearAllAuditLogs() {
        millerDao.clearLogs()
    }

    // Support Tickets
    val allTickets: Flow<List<SupportTicket>> = millerDao.getAllTicketsFlow()

    suspend fun submitTicket(category: String, subject: String, details: String) {
        val ticket = SupportTicket(category = category, subject = subject, details = details)
        millerDao.insertTicket(ticket)
        logEvent("TICKET_SUBMITTED", "New ticket filed under '$category': '$subject'")
    }

    suspend fun replyToTicket(ticketId: Int, replyText: String, newStatus: String) {
        val tickets = millerDao.getAllTicketsFlow().firstOrNull() ?: return
        val target = tickets.find { it.id == ticketId } ?: return
        val updated = target.copy(reply = replyText, status = newStatus)
        millerDao.updateTicket(updated)
        logEvent("TICKET_REPLIED", "Admin replied to ticket #$ticketId and set status to '$newStatus'")
    }

    suspend fun deleteTicket(ticketId: Int) {
        millerDao.deleteTicketById(ticketId)
        logEvent("TICKET_DELETED", "Ticket #$ticketId was deleted.")
    }

    // Reports (Part 3 Report System Specs!)
    val allReports: Flow<List<UserReport>> = millerDao.getAllReportsFlow()

    suspend fun submitReport(reporter: String, targetType: String, targetId: String, reason: String, details: String) {
        val report = UserReport(
            reporter = reporter,
            targetType = targetType,
            targetId = targetId,
            reason = reason,
            details = details
        )
        millerDao.insertReport(report)
        logEvent("REPORT_FILED", "Report submitted by '$reporter' against $targetType #$targetId for '$reason'")
    }

    suspend fun updateReportStatus(reportId: Int, status: String, resolution: String?, moderator: String?) {
        val reports = millerDao.getAllReportsFlow().firstOrNull() ?: return
        val target = reports.find { it.id == reportId } ?: return
        val updated = target.copy(status = status, resolution = resolution, assignedModerator = moderator)
        millerDao.updateReport(updated)
        logEvent("REPORT_RESOLVED", "Report #$reportId updated with status '$status' by moderator '$moderator'")
    }

    suspend fun deleteReport(reportId: Int) {
        millerDao.deleteReportById(reportId)
        logEvent("REPORT_DELETED", "Report #$reportId was deleted.")
    }

    // User Moderation Functions
    suspend fun warnUser(userId: String, reason: String) {
        val profile = millerDao.getCurrentUser() ?: return
        val updated = profile.copy(warnCount = profile.warnCount + 1)
        millerDao.insertOrUpdateProfile(updated)
        logEvent("USER_WARN", "User warned. Total warnings: ${updated.warnCount}. Reason: $reason")
    }

    suspend fun muteUser(userId: String, isMuted: Boolean, reason: String) {
        val profile = millerDao.getCurrentUser() ?: return
        val updated = profile.copy(isMuted = isMuted)
        millerDao.insertOrUpdateProfile(updated)
        logEvent("USER_MUTE", "User mute status updated to $isMuted. Reason: $reason")
    }

    suspend fun banUser(userId: String, isBanned: Boolean, reason: String) {
        val profile = millerDao.getCurrentUser() ?: return
        val updated = profile.copy(isBanned = isBanned)
        millerDao.insertOrUpdateProfile(updated)
        logEvent("USER_BAN", "User ban status updated to $isBanned. Reason: $reason")
    }

    suspend fun shadowBanUser(userId: String, isShadowBanned: Boolean) {
        val profile = millerDao.getCurrentUser() ?: return
        val updated = profile.copy(isShadowBanned = isShadowBanned)
        millerDao.insertOrUpdateProfile(updated)
        logEvent("USER_SHADOWBAN", "User shadow-ban status updated to $isShadowBanned.")
    }

    suspend fun setVerificationStatus(userId: String, status: String) {
        val profile = millerDao.getCurrentUser() ?: return
        val updated = profile.copy(verificationStatus = status)
        millerDao.insertOrUpdateProfile(updated)
        logEvent("USER_VERIFICATION", "User verification status set to '$status'")
    }

    suspend fun updateParentalControl(
        userId: String,
        parentEmail: String?,
        limitMins: Int,
        disableMsg: Boolean,
        disableGms: Boolean,
        disableComm: Boolean,
        disableUpl: Boolean,
        safeSearch: Boolean
    ) {
        val profile = millerDao.getCurrentUser() ?: return
        val updated = profile.copy(
            parentAccountId = parentEmail,
            screenTimeLimitMinutes = limitMins,
            disableMessaging = disableMsg,
            disableGames = disableGms,
            disableCommunities = disableComm,
            disableUploads = disableUpl,
            safeSearchEnabled = safeSearch
        )
        millerDao.insertOrUpdateProfile(updated)
        logEvent("PARENTAL_CONTROL_UPDATE", "Parental controls configured: screenLimit=${limitMins}m, disableMsg=$disableMsg, disableGames=$disableGms")
    }

    // Database Seeding
    suspend fun seedInitialDataIfEmpty() {
        val currentUser = millerDao.getCurrentUser()
        if (currentUser == null) {
            // First install: seed owner profile
            val owner = UserProfile(
                id = "current_user",
                username = "mustafamemmedli08",
                email = "mustafamemmedli08@gmail.com",
                phone = "+1 (555) 019-2831",
                bio = "First Owner of the MILLER Platform. Senior Software Architect.",
                avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=200",
                role = "OWNER",
                isPremium = true
            )
            millerDao.insertOrUpdateProfile(owner)
            logEvent("SYSTEM_INIT", "Application database initialized. Seeded Owner account 'mustafamemmedli08'.")

            // Seed Initial Posts for a rich experience
            val seededPosts = listOf(
                FeedPost(
                    authorName = "Sophia Vance",
                    authorRole = "ADMIN",
                    authorAvatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?auto=format&fit=crop&q=80&w=200",
                    content = "Welcome to MILLER! 🚀 MILLER stands for Meet, Interact, Learn, Link, Engage, and Relate. We are launching our modern, premium social platform today. Explore the AI Assistant, join community channels, or try out our games!",
                    imageUrl = "https://images.unsplash.com/photo-1511632765486-a01980e01a18?auto=format&fit=crop&q=80&w=1200",
                    likesCount = 42,
                    commentsCount = 12
                ),
                FeedPost(
                    authorName = "Liam Miller",
                    authorRole = "USER",
                    authorAvatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&q=80&w=200",
                    content = "Just tested the direct MILLER AI service in the Learn section! The response speeds are blazing fast and it helped me draft my daily study guide in seconds. 🤯",
                    likesCount = 18,
                    commentsCount = 3
                ),
                FeedPost(
                    authorName = "Aria Chen",
                    authorRole = "USER",
                    authorAvatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?auto=format&fit=crop&q=80&w=200",
                    content = "Enjoying the minimal cyberpunk aesthetic here. Material Design 3 done right! Kudos to the engineering team. 🎨✨",
                    likesCount = 29,
                    commentsCount = 7
                )
            )
            for (post in seededPosts) {
                millerDao.insertPost(post)
            }

            // Seed Initial Messages in some channels
            val initialMessages = listOf(
                ChatMessage(
                    channelId = "announcements",
                    senderId = "system",
                    senderName = "Platform Announcement",
                    senderRole = "ADMIN",
                    message = "System initialized successfully. Version 1.0.0 is live! All systems nominal.",
                    timestamp = System.currentTimeMillis() - 3600000
                ),
                ChatMessage(
                    channelId = "general",
                    senderId = "liam",
                    senderName = "Liam Miller",
                    senderRole = "USER",
                    message = "Hey everyone! Welcome to the general channel. Let's make some meaningful links here!",
                    timestamp = System.currentTimeMillis() - 1800000
                ),
                ChatMessage(
                    channelId = "tech-learn",
                    senderId = "sophia",
                    senderName = "Sophia Vance",
                    senderRole = "ADMIN",
                    message = "In this channel, you can ask technical questions. Feel free to use the MILLER AI Assistant (Learn tab) to get immediate code suggestions or detailed explanations!",
                    timestamp = System.currentTimeMillis() - 1200000
                )
            )
            for (msg in initialMessages) {
                millerDao.insertMessage(msg)
            }

            // Seed top game scores
            val seededScores = listOf(
                GameScore(gameName = "MILLER Trivia", username = "Aria Chen", score = 95),
                GameScore(gameName = "MILLER Trivia", username = "Liam Miller", score = 80),
                GameScore(gameName = "MILLER Trivia", username = "Sophia Vance", score = 70)
            )
            for (score in seededScores) {
                millerDao.insertScore(score)
            }

            // Seed an initial support ticket
            val initialTicket = SupportTicket(
                category = "Bug Report",
                subject = "Direct AI Chat Clear issue",
                details = "When clearing the direct AI chat history in the Learn tab, the message list shows history cleared but system log remains. It works but logging details would be nice to inspect.",
                status = "Pending"
            )
            millerDao.insertTicket(initialTicket)

            // Seed initial user reports (Part 3 Moderation)
            val initialReport = UserReport(
                reporter = "Liam Miller",
                targetType = "Post",
                targetId = "3",
                reason = "Spam",
                details = "Repeated commercial links posted in discussion boards.",
                status = "Pending"
            )
            millerDao.insertReport(initialReport)
        }
    }
}
