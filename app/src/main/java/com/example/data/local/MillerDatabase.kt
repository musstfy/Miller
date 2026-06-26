package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ----------------------------------------------------
// ENTITIES
// ----------------------------------------------------

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val id: String = "current_user",
    val username: String,
    val email: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val avatarUrl: String? = null,
    val role: String = "OWNER", // "OWNER", "ADMIN", "USER"
    val isPremium: Boolean = false,
    val isFrozen: Boolean = false,
    val loginHistoryCount: Int = 1,
    val mfaEnabled: Boolean = false,
    val privacyLevel: String = "PUBLIC", // "PUBLIC", "FRIENDS", "PRIVATE"
    // Part 3 additions:
    val warnCount: Int = 0,
    val isMuted: Boolean = false,
    val isBanned: Boolean = false,
    val isShadowBanned: Boolean = false,
    val verificationStatus: String = "NONE", // "NONE", "VERIFIED", "PREMIUM", "ADMIN"
    val parentAccountId: String? = null,
    val screenTimeLimitMinutes: Int = 0, // 0 = unlimited
    val disableMessaging: Boolean = false,
    val disableGames: Boolean = false,
    val disableCommunities: Boolean = false,
    val disableUploads: Boolean = false,
    val safeSearchEnabled: Boolean = true
)

@Entity(tableName = "user_reports")
data class UserReport(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val reporter: String,
    val targetType: String, // "User", "Post", "Story", "Message", "Comment", "Group"
    val targetId: String,
    val reason: String, // "Spam", "Harassment", "Violence", "Fake Account", "Nudity", "Copyright", "Illegal Content", "Scam", "Child Safety", "Other"
    val details: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "Pending", // "Pending", "Reviewed", "Resolved", "Dismissed"
    val resolution: String? = null,
    val assignedModerator: String? = null
)

@Entity(tableName = "feed_posts")
data class FeedPost(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val authorName: String,
    val authorRole: String = "USER",
    val authorAvatarUrl: String? = null,
    val content: String,
    val imageUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val isLikedByMe: Boolean = false
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val channelId: String, // e.g. "general", "tech-learn", "gaming-lounge", "announcements"
    val senderId: String,
    val senderName: String,
    val senderRole: String = "USER",
    val senderAvatarUrl: String? = null,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isAiResponse: Boolean = false
)

@Entity(tableName = "game_scores")
data class GameScore(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gameName: String, // e.g. "MILLER AI Trivia"
    val username: String,
    val score: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "system_logs")
data class SystemLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val action: String, // e.g. "AUTH_LOGIN", "ADMIN_RULE_CHANGE", "FEATURE_TOGGLE"
    val details: String,
    val timestamp: Long = System.currentTimeMillis(),
    val performedBy: String = "System"
)

@Entity(tableName = "support_tickets")
data class SupportTicket(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String, // "Bug Report", "Suggestion", "Complaint", "Appeal", "Question", "Feature Request"
    val subject: String,
    val details: String,
    val status: String = "Open", // "Open", "Pending", "Answered", "Resolved", "Closed"
    val timestamp: Long = System.currentTimeMillis(),
    val reply: String? = null
)

// ----------------------------------------------------
// DATA ACCESS OBJECT (DAO)
// ----------------------------------------------------

@Dao
interface MillerDao {

    // User profiles
    @Query("SELECT * FROM user_profiles WHERE id = 'current_user' LIMIT 1")
    fun getCurrentUserFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE id = 'current_user' LIMIT 1")
    suspend fun getCurrentUser(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)

    @Query("DELETE FROM user_profiles WHERE id = 'current_user'")
    suspend fun deleteCurrentUser()

    // Feed Posts
    @Query("SELECT * FROM feed_posts ORDER BY timestamp DESC")
    fun getAllPostsFlow(): Flow<List<FeedPost>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: FeedPost)

    @Update
    suspend fun updatePost(post: FeedPost)

    @Query("DELETE FROM feed_posts WHERE id = :postId")
    suspend fun deletePostById(postId: Int)

    // Chat Messages
    @Query("SELECT * FROM chat_messages WHERE channelId = :channelId ORDER BY timestamp ASC")
    fun getMessagesForChannelFlow(channelId: String): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages WHERE channelId = :channelId")
    suspend fun clearChannelMessages(channelId: String)

    // Game Scores
    @Query("SELECT * FROM game_scores ORDER BY score DESC, timestamp DESC LIMIT 20")
    fun getHighScoresFlow(): Flow<List<GameScore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: GameScore)

    // System Logs
    @Query("SELECT * FROM system_logs ORDER BY timestamp DESC LIMIT 100")
    fun getSystemLogsFlow(): Flow<List<SystemLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SystemLog)

    @Query("DELETE FROM system_logs")
    suspend fun clearLogs()

    // Support Tickets
    @Query("SELECT * FROM support_tickets ORDER BY timestamp DESC")
    fun getAllTicketsFlow(): Flow<List<SupportTicket>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicket)

    @Update
    suspend fun updateTicket(ticket: SupportTicket)

    @Query("DELETE FROM support_tickets WHERE id = :ticketId")
    suspend fun deleteTicketById(ticketId: Int)

    // User Reports (Part 3 Moderation Specs!)
    @Query("SELECT * FROM user_reports ORDER BY timestamp DESC")
    fun getAllReportsFlow(): Flow<List<UserReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: UserReport)

    @Update
    suspend fun updateReport(report: UserReport)

    @Query("DELETE FROM user_reports WHERE id = :reportId")
    suspend fun deleteReportById(reportId: Int)
}

// ----------------------------------------------------
// DATABASE CLASS
// ----------------------------------------------------

@Database(
    entities = [
        UserProfile::class,
        FeedPost::class,
        ChatMessage::class,
        GameScore::class,
        SystemLog::class,
        SupportTicket::class,
        UserReport::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MillerDatabase : RoomDatabase() {
    abstract fun millerDao(): MillerDao
}
