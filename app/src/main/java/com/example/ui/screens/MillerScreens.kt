package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ChatMessage
import com.example.data.local.FeedPost
import com.example.data.local.UserProfile
import com.example.ui.viewmodel.MillerViewModel
import com.example.ui.viewmodel.RemoteConfig
import com.example.ui.viewmodel.FeatureFlags
import kotlinx.coroutines.launch

// ----------------------------------------------------
// FEED / SOCIAL SCREEN
// ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: MillerViewModel,
    currentUser: UserProfile?,
    posts: List<FeedPost>,
    modifier: Modifier = Modifier
) {
    var newPostText by remember { mutableStateOf("") }
    var showPostDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val flags = viewModel.featureFlags

    val filteredPosts = remember(posts, searchQuery) {
        if (searchQuery.isBlank()) {
            posts
        } else {
            posts.filter {
                it.content.contains(searchQuery, ignoreCase = true) ||
                it.authorName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPostDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_post_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Post")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 80.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Global Search Bar (Part 2 Search Requirement!)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search users, posts, messages, hashtags...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_bar"),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    )
                )
            }

            // Stories Row (Remotely Configurable Feature!)
            if (flags.storiesEnabled) {
                item {
                    Text(
                        text = "Stories",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StoriesList(currentUser)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Feed Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Community Feed",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(onClick = { /* Refresh */ }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Feed")
                    }
                }
            }

            // Posts Empty State
            if (filteredPosts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Feed,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "No matching posts found. Be the first to link!",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    PostCard(
                        viewModel = viewModel,
                        post = post,
                        onLike = { viewModel.likePost(post.id) },
                        onDelete = { viewModel.deletePost(post.id) },
                        isAdmin = currentUser?.role == "OWNER" || currentUser?.role == "ADMIN"
                    )
                }
            }
        }
    }

    // Create Post Dialog
    if (showPostDialog) {
        AlertDialog(
            onDismissRequest = { showPostDialog = false },
            title = { Text("Create Post") },
            text = {
                OutlinedTextField(
                    value = newPostText,
                    onValueChange = { newPostText = it },
                    placeholder = { Text("What's on your mind? Share and Link!") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .testTag("post_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPostText.isNotBlank()) {
                            viewModel.addPost(newPostText)
                            newPostText = ""
                            showPostDialog = false
                        }
                    },
                    modifier = Modifier.testTag("submit_post_button")
                ) {
                    Text("Post")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPostDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StoriesList(currentUser: UserProfile?) {
    val stories = listOf(
        StoryItem(
            name = "Aria Chen",
            avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?auto=format&fit=crop&q=80&w=200",
            borderGradient = true
        ),
        StoryItem(
            name = "Sophia Vance",
            avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?auto=format&fit=crop&q=80&w=200",
            borderGradient = true
        ),
        StoryItem(
            name = "Liam Miller",
            avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&q=80&w=200",
            borderGradient = true
        ),
        StoryItem(
            name = "David K.",
            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&q=80&w=200",
            borderGradient = false
        )
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = currentUser?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=200",
                        contentDescription = "My Story",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "You",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
            }
        }

        items(stories) { story ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            if (story.borderGradient) {
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.Gray.copy(alpha = 0.3f),
                                        Color.Gray.copy(alpha = 0.3f)
                                    )
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = story.avatarUrl,
                        contentDescription = story.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    story.name.split(" ").first(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
            }
        }
    }
}

data class StoryItem(val name: String, val avatarUrl: String, val borderGradient: Boolean)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    viewModel: MillerViewModel,
    post: FeedPost,
    onLike: () -> Unit,
    onDelete: () -> Unit,
    isAdmin: Boolean
) {
    var showReportDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Author info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = post.authorAvatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&q=80&w=200",
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (post.authorRole != "USER") {
                            Spacer(modifier = Modifier.width(6.dp))
                            Badge(
                                containerColor = if (post.authorRole == "OWNER") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Text(
                                    post.authorRole,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "just now", // Seeded mock timestamp format for elegant look
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                if (isAdmin) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Post",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Text content
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 20.sp
            )

            // Inline post image (if present)
            if (post.imageUrl != null) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = post.imageUrl,
                    contentDescription = "Post attachment",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Like Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onLike)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (post.isLikedByMe) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (post.isLikedByMe) Color.Red else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = post.likesCount.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }

                // Comment Button (Simulated)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { /* Simulated Comment Action */ }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comment",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = post.commentsCount.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }

                // Share Button (Simulated)
                IconButton(onClick = { /* Simulated Share */ }) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Report Button (Part 3 Report System!)
                IconButton(onClick = { showReportDialog = true }, modifier = Modifier.testTag("report_post_button_${post.id}")) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = "Report Post",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showReportDialog) {
        var selectedReason by remember { mutableStateOf("Spam") }
        var reportDetails by remember { mutableStateOf("") }
        val reasonsList = listOf("Spam", "Harassment", "Violence", "Nudity", "Scam", "Child Safety", "Other")

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Content") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select a violation reason", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        reasonsList.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason, fontSize = 10.sp) },
                                modifier = Modifier.testTag("chip_reason_$reason")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it },
                        label = { Text("Provide details / evidence") },
                        modifier = Modifier.fillMaxWidth().height(90.dp).testTag("report_details_field_${post.id}")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reportDetails.isNotBlank()) {
                            viewModel.submitReport("Post", post.id.toString(), selectedReason, reportDetails)
                            showReportDialog = false
                            reportDetails = ""
                        }
                    },
                    modifier = Modifier.testTag("submit_report_button_${post.id}")
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// ----------------------------------------------------
// CHAT / MESSAGING & COMMUNITIES SCREEN
// ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: MillerViewModel,
    currentUser: UserProfile?,
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier
) {
    val activeChannel by viewModel.activeChannel.collectAsState()
    var messageText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val channels = listOf(
        ChannelItem("general", "General Chat", Icons.Default.Chat),
        ChannelItem("tech-learn", "Tech & AI Learning", Icons.Default.Code),
        ChannelItem("gaming-lounge", "Gaming Lounge", Icons.Default.SportsEsports),
        ChannelItem("announcements", "Announcements", Icons.Default.Campaign)
    )

    // Scroll to the end of messages when count changes
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Channel Selector Bar at the top
            ScrollableTabRow(
                selectedTabIndex = channels.indexOfFirst { it.id == activeChannel }.coerceAtLeast(0),
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                channels.forEach { channel ->
                    val isSelected = channel.id == activeChannel
                    Tab(
                        selected = isSelected,
                        onClick = { viewModel.changeChannel(channel.id) },
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = channel.icon,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "#${channel.title}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            // Message list area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Forum,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "No messages in #$activeChannel. Say hi!",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages) { msg ->
                            val isMe = msg.senderId == (currentUser?.id ?: "current_user")
                            ChatMessageBubble(msg = msg, isMe = isMe)
                        }
                    }
                }
            }

            // Chat input row
            Surface(
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { 
                            Text(
                                text = if (activeChannel == "tech-learn") "Ask AI or class... (AI answers auto!)" else "Message #$activeChannel..."
                            ) 
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input"),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (messageText.isNotBlank()) {
                                    viewModel.sendChatMessage(messageText)
                                    messageText = ""
                                }
                            }
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                viewModel.sendChatMessage(messageText)
                                messageText = ""
                            }
                        },
                        enabled = messageText.isNotBlank(),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (messageText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .testTag("chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (messageText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

data class ChannelItem(val id: String, val title: String, val icon: ImageVector)

@Composable
fun ChatMessageBubble(msg: ChatMessage, isMe: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isMe) {
            AsyncImage(
                model = msg.senderAvatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&q=80&w=200",
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
        ) {
            // Sender Name and Badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isMe) "You" else msg.senderName,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
                if (msg.senderRole != "USER") {
                    Spacer(modifier = Modifier.width(4.dp))
                    Badge(
                        containerColor = if (msg.senderRole == "OWNER") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(msg.senderRole, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 3.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Message Bubble
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isMe) 16.dp else 4.dp,
                            bottomEnd = if (isMe) 4.dp else 16.dp
                        )
                    )
                    .background(
                        if (msg.isAiResponse) {
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                            )
                        } else if (isMe) {
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                )
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surface,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = msg.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (isMe) {
            Spacer(modifier = Modifier.width(8.dp))
            AsyncImage(
                model = msg.senderAvatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=200",
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

// ----------------------------------------------------
// AI SERVICES / DIRECT CHAT & LEARNING SCREEN
// ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(
    viewModel: MillerViewModel,
    modifier: Modifier = Modifier
) {
    val conversation by viewModel.aiConversation.collectAsState()
    val aiLoading = viewModel.aiLoading
    var directPromptText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Keep scrolled to bottom
    LaunchedEffect(conversation.size) {
        if (conversation.isNotEmpty()) {
            listState.animateScrollToItem(conversation.size - 1)
        }
    }

    Scaffold(
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // AI Header Banner with visual aesthetic
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MILLER AI Assistant",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Integrated Direct Gemini-3.5-Flash Service",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(onClick = { viewModel.clearDirectAiChat() }) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "Clear Chat",
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // Conversation Log
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(conversation) { chatPair ->
                    val isUser = chatPair.first == "User"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        if (!isUser) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                            Text(
                                text = if (isUser) "You" else "MILLER AI",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = chatPair.second,
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (isUser) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                // AI is writing loader indicator
                if (aiLoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "MILLER AI is thinking...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Chat Input Row
            Surface(
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = directPromptText,
                        onValueChange = { directPromptText = it },
                        placeholder = { Text("Ask MILLER AI to design, summarize, or explain...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input"),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (directPromptText.isNotBlank()) {
                                    viewModel.sendDirectAiMessage(directPromptText)
                                    directPromptText = ""
                                    keyboardController?.hide()
                                }
                            }
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (directPromptText.isNotBlank()) {
                                viewModel.sendDirectAiMessage(directPromptText)
                                directPromptText = ""
                                keyboardController?.hide()
                            }
                        },
                        enabled = directPromptText.isNotBlank() && !aiLoading,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (directPromptText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (directPromptText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// ENTERTAINMENT & GAMES SCREEN
// ----------------------------------------------------

@Composable
fun GameScreen(
    viewModel: MillerViewModel,
    modifier: Modifier = Modifier
) {
    val highScores by viewModel.gameScoresState.collectAsState()
    val currentQuestionIndex = viewModel.currentTriviaIndex
    val triviaScore = viewModel.triviaScore
    val isTriviaFinished = viewModel.isTriviaFinished
    val questions = viewModel.triviaQuestions

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Section
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            "MILLER Entertainment Hub",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Engage with our trivia challenge and log local highscores!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // Active Game Panel
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "MILLER Platform Trivia",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (!isTriviaFinished) {
                        val currentQuestion = questions[currentQuestionIndex]
                        Text(
                            "Question ${currentQuestionIndex + 1} of ${questions.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = currentQuestion.text,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Render options
                        currentQuestion.options.forEach { option ->
                            Button(
                                onClick = { viewModel.answerTriviaQuestion(option) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .testTag("trivia_option_$option"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(option, textAlign = TextAlign.Left)
                            }
                        }
                    } else {
                        // Game Over
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Game Completed!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Your Score: $triviaScore / 100",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.resetTrivia() },
                                modifier = Modifier.testTag("reset_trivia_button")
                            ) {
                                Text("Play Again")
                            }
                        }
                    }
                }
            }
        }

        // Leaderboard Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Leaderboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Global High Scores",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (highScores.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No recorded scores. Complete a trivia to top the charts!")
                    }
                }
            }
        } else {
            items(highScores) { scoreItem ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                scoreItem.username,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(
                            "${scoreItem.score} pts",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

// ----------------------------------------------------
// PROFILE & SECURITY SETTINGS SCREEN
// ----------------------------------------------------

@Composable
fun ProfileScreen(
    viewModel: MillerViewModel,
    currentUser: UserProfile?,
    modifier: Modifier = Modifier
) {
    var isEditing by remember { mutableStateOf(false) }
    var editUsername by remember { mutableStateOf(currentUser?.username ?: "") }
    var editBio by remember { mutableStateOf(currentUser?.bio ?: "") }
    var editPhone by remember { mutableStateOf(currentUser?.phone ?: "") }
    var editEmail by remember { mutableStateOf(currentUser?.email ?: "") }
    var mfaEnabled by remember { mutableStateOf(currentUser?.mfaEnabled ?: false) }
    var privacyLevel by remember { mutableStateOf(currentUser?.privacyLevel ?: "PUBLIC") }

    val tickets by viewModel.supportTicketsState.collectAsState()
    var showSupportCenter by remember { mutableStateOf(false) }
    var ticketCategory by remember { mutableStateOf("Bug Report") }
    var ticketSubject by remember { mutableStateOf("") }
    var ticketDetails by remember { mutableStateOf("") }

    LaunchedEffect(currentUser) {
        currentUser?.let {
            editUsername = it.username
            editBio = it.bio ?: ""
            editPhone = it.phone ?: ""
            editEmail = it.email ?: ""
            mfaEnabled = it.mfaEnabled
            privacyLevel = it.privacyLevel
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Visual Header / Profile Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = currentUser?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=200",
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .align(Alignment.BottomEnd),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            currentUser?.username ?: "Guest",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(
                                currentUser?.role ?: "OWNER",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                fontSize = 10.sp
                            )
                        }
                    }

                    Text(
                        currentUser?.email ?: "noemail@example.com",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        currentUser?.bio ?: "No bio provided yet. Edit your profile to tell the community about yourself!",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        // Action Options Area
        item {
            Text(
                "Profile Management",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (!isEditing) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text("Edit Profile Information") },
                        supportingContent = { Text("Update username, bio, phone number, and email") },
                        leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
                        modifier = Modifier.clickable { isEditing = true }.testTag("edit_profile_item")
                    )
                }
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Edit Profile Data", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = editUsername,
                            onValueChange = { editUsername = it },
                            label = { Text("Username") },
                            modifier = Modifier.fillMaxWidth().testTag("username_edit_field")
                        )
                        OutlinedTextField(
                            value = editBio,
                            onValueChange = { editBio = it },
                            label = { Text("Bio") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editPhone,
                            onValueChange = { editPhone = it },
                            label = { Text("Phone Number") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editEmail,
                            onValueChange = { editEmail = it },
                            label = { Text("Email Address") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { isEditing = false }) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    viewModel.updateProfile(
                                        username = editUsername,
                                        bio = editBio,
                                        phone = editPhone,
                                        email = editEmail,
                                        avatarUrl = null,
                                        mfa = mfaEnabled,
                                        privacy = privacyLevel
                                    )
                                    isEditing = false
                                },
                                modifier = Modifier.testTag("save_profile_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }
        }

        // Security Configurations
        item {
            Text(
                "Security & Privacy",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ListItem(
                        headlineContent = { Text("Two-Factor Authentication (MFA)") },
                        supportingContent = { Text("Secure logins using mobile verification codes") },
                        leadingContent = { Icon(Icons.Default.VerifiedUser, contentDescription = null) },
                        trailingContent = {
                            Switch(
                                checked = mfaEnabled,
                                onCheckedChange = {
                                    mfaEnabled = it
                                    viewModel.updateProfile(
                                        username = editUsername,
                                        bio = editBio,
                                        phone = editPhone,
                                        email = editEmail,
                                        avatarUrl = null,
                                        mfa = it,
                                        privacy = privacyLevel
                                    )
                                }
                            )
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Account Privacy Level") },
                        supportingContent = { Text("Current setting: $privacyLevel") },
                        leadingContent = { Icon(Icons.Default.Lock, contentDescription = null) },
                        modifier = Modifier.clickable {
                            val next = when (privacyLevel) {
                                "PUBLIC" -> "FRIENDS"
                                "FRIENDS" -> "PRIVATE"
                                else -> "PUBLIC"
                            }
                            privacyLevel = next
                            viewModel.updateProfile(
                                username = editUsername,
                                bio = editBio,
                                phone = editPhone,
                                email = editEmail,
                                        avatarUrl = null,
                                mfa = mfaEnabled,
                                privacy = next
                            )
                        }
                    )
                }
            }
        }

        // Helpdesk & Support Center Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ListItem(
                        headlineContent = { Text("Support Center & Helpdesk") },
                        supportingContent = { Text("Submit suggestions, bug reports, and track tickets") },
                        leadingContent = { Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable { showSupportCenter = true }.testTag("support_center_item")
                    )
                }
            }
        }

        // Parental Control Card (Part 3 Parental Control Specs!)
        item {
            Text(
                "Parental Control Configurations",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            var showParentalModal by remember { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ListItem(
                        headlineContent = { Text("Configure Parental Controls") },
                        supportingContent = { Text(
                            if (currentUser?.parentAccountId != null) 
                                "Linked Parent: ${currentUser.parentAccountId} • Screen Limit: ${currentUser.screenTimeLimitMinutes}m"
                            else 
                                "Restrict screen time, disable games, chat, or content uploads"
                        ) },
                        leadingContent = { Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                        modifier = Modifier.clickable { showParentalModal = true }.testTag("parental_control_item")
                    )
                }
            }

            if (showParentalModal) {
                var parentEmail by remember { mutableStateOf(currentUser?.parentAccountId ?: "") }
                var limitMinutes by remember { mutableStateOf(currentUser?.screenTimeLimitMinutes ?: 0) }
                var restrictMsg by remember { mutableStateOf(currentUser?.disableMessaging ?: false) }
                var restrictGms by remember { mutableStateOf(currentUser?.disableGames ?: false) }
                var restrictComm by remember { mutableStateOf(currentUser?.disableCommunities ?: false) }
                var restrictUpl by remember { mutableStateOf(currentUser?.disableUploads ?: false) }
                var safeSearch by remember { mutableStateOf(currentUser?.safeSearchEnabled ?: true) }

                AlertDialog(
                    onDismissRequest = { showParentalModal = false },
                    title = { Text("Parental Supervision Dashboard") },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.height(300.dp).verticalScroll(rememberScrollState())
                        ) {
                            OutlinedTextField(
                                value = parentEmail,
                                onValueChange = { parentEmail = it },
                                label = { Text("Parent Account Email") },
                                modifier = Modifier.fillMaxWidth().testTag("parent_email_input"),
                                placeholder = { Text("parent@example.com") }
                            )

                            Text("Daily Screen Time Limit: ${if (limitMinutes == 0) "No Limit" else "$limitMinutes mins"}", fontWeight = FontWeight.Bold)
                            Slider(
                                value = limitMinutes.toFloat(),
                                onValueChange = { limitMinutes = it.toInt() },
                                valueRange = 0f..240f,
                                steps = 15
                            )

                            Text("Feature Restrictions", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Disable Chat Messaging")
                                Switch(checked = restrictMsg, onCheckedChange = { restrictMsg = it }, modifier = Modifier.testTag("disable_messaging_switch"))
                            }

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Disable Game Center")
                                Switch(checked = restrictGms, onCheckedChange = { restrictGms = it }, modifier = Modifier.testTag("disable_games_switch"))
                            }

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Disable Channel Communities")
                                Switch(checked = restrictComm, onCheckedChange = { restrictComm = it })
                            }

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Disable Media Uploads")
                                Switch(checked = restrictUpl, onCheckedChange = { restrictUpl = it })
                            }

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Enable Safe Search & Filter")
                                Switch(checked = safeSearch, onCheckedChange = { safeSearch = it })
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.configureParentalControls(
                                    parentEmail = if (parentEmail.isBlank()) null else parentEmail,
                                    limitMins = limitMinutes,
                                    disableMsg = restrictMsg,
                                    disableGms = restrictGms,
                                    disableComm = restrictComm,
                                    disableUpl = restrictUpl,
                                    safeSearch = safeSearch
                                )
                                showParentalModal = false
                            },
                            modifier = Modifier.testTag("save_parental_button")
                        ) {
                            Text("Apply Limits")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showParentalModal = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }

        // Encrypted Backup & Restore Card (Part 3 Backup Specs!)
        item {
            Text(
                "Secure Cloud Backups & Export Data",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            var showBackupModal by remember { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ListItem(
                        headlineContent = { Text("Backup & Export Dashboard") },
                        supportingContent = { Text("Create encrypted backups & download local JSON data exports") },
                        leadingContent = { Icon(Icons.Default.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable { showBackupModal = true }.testTag("backup_dashboard_item")
                    )
                }
            }

            if (showBackupModal) {
                var selectedCloud by remember { mutableStateOf("Google Drive") }
                var showExportJson by remember { mutableStateOf(false) }

                AlertDialog(
                    onDismissRequest = { showBackupModal = false },
                    title = { Text("Backup & Encrypted Data Export") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Select Backup Cloud Target", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("Google Drive", "OneDrive", "Dropbox", "Custom").forEach { cloud ->
                                    FilterChip(
                                        selected = selectedCloud == cloud,
                                        onClick = { selectedCloud = cloud },
                                        label = { Text(cloud, fontSize = 9.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.backupAccount(selectedCloud)
                                    showBackupModal = false
                                },
                                modifier = Modifier.fillMaxWidth().testTag("trigger_cloud_backup_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Encrypt & Push to $selectedCloud")
                                }
                            }

                            HorizontalDivider()

                            Button(
                                onClick = { showExportJson = true },
                                modifier = Modifier.fillMaxWidth().testTag("export_raw_json_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Download Local JSON Data Export")
                                }
                            }

                            if (showExportJson) {
                                val simulatedJson = """
                                    {
                                      "platform": "MILLER Platform v3",
                                      "timestamp": ${System.currentTimeMillis()},
                                      "exportedBy": "${currentUser?.username}",
                                      "profile": {
                                        "username": "${currentUser?.username}",
                                        "email": "${currentUser?.email}",
                                        "role": "${currentUser?.role}",
                                        "premiumStatus": ${currentUser?.isPremium ?: false},
                                        "isMuted": ${currentUser?.isMuted ?: false},
                                        "isBanned": ${currentUser?.isBanned ?: false},
                                        "isShadowBanned": ${currentUser?.isShadowBanned ?: false}
                                      },
                                      "security": {
                                        "mfaEnabled": ${currentUser?.mfaEnabled ?: false},
                                        "privacy": "${currentUser?.privacyLevel}"
                                      }
                                    }
                                """.trimIndent()

                                OutlinedTextField(
                                    value = simulatedJson,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Encrypted Data Stream") },
                                    modifier = Modifier.fillMaxWidth().height(120.dp),
                                    textStyle = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showBackupModal = false }) {
                            Text("Close")
                        }
                    }
                )
            }
        }

        // Active Sessions & Trusted Devices (Auth Specs!)
        item {
            Text(
                "Active Sessions & Trusted Devices",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Chrome OS Emulator (Active)", fontWeight = FontWeight.Bold)
                            Text("London, UK • IP: 172.16.8.94", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Text("This Device", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pixel 8 Pro (Trusted)", fontWeight = FontWeight.Bold)
                            Text("New York, USA • IP: 192.168.1.1", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        TextButton(onClick = { viewModel.submitSupportTicket("Security", "Remote Logout Triggered", "User initiated a remote logout of Pixel 8 Pro device session.") }) {
                            Text("Logout Session", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Dangerous Zone
        item {
            Text(
                "Account Settings",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
            ) {
                Column {
                    ListItem(
                        headlineContent = { Text("Freeze Account") },
                        supportingContent = { Text("Temporarily freeze and hide profile from search") },
                        leadingContent = { Icon(Icons.Default.AcUnit, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.clickable { viewModel.freezeAccount() }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Permanently Delete Account") },
                        supportingContent = { Text("Irreversibly wipe all data and login history") },
                        leadingContent = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.clickable { viewModel.deleteAccount() }.testTag("delete_account_item")
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }

    if (showSupportCenter) {
        AlertDialog(
            onDismissRequest = { showSupportCenter = false },
            title = { Text("MILLER Support Center") },
            text = {
                var isFilingNew by remember { mutableStateOf(true) }
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Tab Selector
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { isFilingNew = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFilingNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isFilingNew) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("New Ticket", fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { isFilingNew = false },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isFilingNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (!isFilingNew) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("My Tickets (${tickets.size})", fontSize = 12.sp)
                        }
                    }

                    if (isFilingNew) {
                        // Category Dropdown simulated
                        Text("Category", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Bug Report", "Suggestion", "Question").forEach { cat ->
                                FilterChip(
                                    selected = ticketCategory == cat,
                                    onClick = { ticketCategory = cat },
                                    label = { Text(cat, fontSize = 10.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = ticketSubject,
                            onValueChange = { ticketSubject = it },
                            label = { Text("Subject / Title") },
                            modifier = Modifier.fillMaxWidth().testTag("ticket_subject_input")
                        )

                        OutlinedTextField(
                            value = ticketDetails,
                            onValueChange = { ticketDetails = it },
                            label = { Text("Explain your request / problem") },
                            modifier = Modifier.fillMaxWidth().height(100.dp).testTag("ticket_details_input")
                        )
                    } else {
                        // History list
                        Box(modifier = Modifier.height(240.dp)) {
                            if (tickets.isEmpty()) {
                                Text("No submitted tickets yet.", modifier = Modifier.align(Alignment.Center))
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(tickets) { ticket ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(ticket.category, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                                                    Badge(
                                                        containerColor = when (ticket.status) {
                                                            "Open" -> MaterialTheme.colorScheme.secondary
                                                            "Pending" -> Color(0xFFE65100)
                                                            "Answered" -> MaterialTheme.colorScheme.primary
                                                            "Resolved" -> Color(0xFF2E7D32)
                                                            else -> Color.Gray
                                                        }
                                                    ) {
                                                        Text(ticket.status, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(ticket.subject, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                Text(ticket.details, fontSize = 11.sp)
                                                if (ticket.reply != null) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(4.dp))
                                                            .padding(6.dp)
                                                    ) {
                                                        Column {
                                                            Text("Admin Reply:", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                                            Text(ticket.reply, fontSize = 11.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (ticketSubject.isNotBlank() && ticketDetails.isNotBlank()) {
                            viewModel.submitSupportTicket(ticketCategory, ticketSubject, ticketDetails)
                            ticketSubject = ""
                            ticketDetails = ""
                            showSupportCenter = false
                        } else {
                            showSupportCenter = false
                        }
                    },
                    modifier = Modifier.testTag("submit_ticket_button")
                ) {
                    Text("Submit Ticket")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupportCenter = false }) {
                    Text("Close")
                }
            }
        )
    }
}

// ----------------------------------------------------
// CONTROL CENTER / ADMIN PANEL SCREEN
// ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    viewModel: MillerViewModel,
    currentUser: UserProfile?,
    logs: List<com.example.data.local.SystemLog>,
    modifier: Modifier = Modifier
) {
    var showConfigEditor by remember { mutableStateOf(false) }
    var showFlagsEditor by remember { mutableStateOf(false) }

    var appTitleInput by remember { mutableStateOf(viewModel.remoteConfig.appTitle) }
    var annInput by remember { mutableStateOf(viewModel.remoteConfig.announcements) }
    var promptInput by remember { mutableStateOf(viewModel.remoteConfig.aiSystemPrompt) }
    var maintenanceBannerInput by remember { mutableStateOf(viewModel.remoteConfig.showMaintenanceBanner) }
    var maintenanceModeInput by remember { mutableStateOf(viewModel.remoteConfig.isMaintenanceMode) }
    var storyDurationInput by remember { mutableStateOf(viewModel.remoteConfig.storyDurationSeconds.toString()) }

    var flagAiInput by remember { mutableStateOf(viewModel.featureFlags.aiEnabled) }
    var flagStoriesInput by remember { mutableStateOf(viewModel.featureFlags.storiesEnabled) }
    var flagGamesInput by remember { mutableStateOf(viewModel.featureFlags.gamesEnabled) }
    var flagVoiceInput by remember { mutableStateOf(viewModel.featureFlags.voiceChatEnabled) }

    val tickets by viewModel.supportTicketsState.collectAsState()
    var ticketToRespondTo by remember { mutableStateOf<com.example.data.local.SupportTicket?>(null) }
    var adminReplyText by remember { mutableStateOf("") }
    var selectedReplyStatus by remember { mutableStateOf("Resolved") }

    // Part 3 Moderation & Reports state variables
    var showUserModerationDialog by remember { mutableStateOf(false) }
    var selectedUserId by remember { mutableStateOf("current_user") }
    var warnReason by remember { mutableStateOf("") }
    var muteReason by remember { mutableStateOf("") }
    var isMutedState by remember { mutableStateOf(false) }
    var banReason by remember { mutableStateOf("") }
    var isBannedState by remember { mutableStateOf(false) }
    var isShadowBannedState by remember { mutableStateOf(false) }
    var selectedVerificationStatus by remember { mutableStateOf("Verified") }

    val reports by viewModel.userReportsState.collectAsState()
    var reportToRespondTo by remember { mutableStateOf<com.example.data.local.UserReport?>(null) }
    var reportResolutionStatus by remember { mutableStateOf("Investigating") }
    var reportResolutionNotes by remember { mutableStateOf("") }
    var assignedModName by remember { mutableStateOf("") }

    val permissionsMap = remember {
        mutableStateMapOf(
            "Manage Users" to true,
            "Manage Posts" to true,
            "Manage Stories" to true,
            "Manage Messages" to true,
            "Manage Communities" to true,
            "Manage Games" to true,
            "Manage Languages" to false,
            "Manage Themes" to false,
            "Manage Feature Flags" to true,
            "Manage Remote Config" to true,
            "Manage AI" to true,
            "Manage Reports" to true,
            "Manage Support Tickets" to true,
            "Manage Backups" to false,
            "Manage Announcements" to true,
            "Manage Security" to false,
            "Manage Logs" to true,
            "Manage Server Status" to false,
            "Manage Roles" to false,
            "Manage Advertisements" to false,
            "Manage Maintenance Mode" to true
        )
    }

    var selectedAiProvider by remember { mutableStateOf("Gemini Pro") }
    val providersList = listOf("Gemini Pro", "OpenAI GPT-4", "Claude 3.5", "DeepSeek-V3", "Local LLaMA")

    var logSearchQuery by remember { mutableStateOf("") }
    var logFilterAction by remember { mutableStateOf("ALL") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "MILLER Owner Administration Console",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "You have full owner controls over MILLIER, including live Remote Config and Feature Flags without republishing the APK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Live Role Switching & Customizable Permissions Simulation (Part 3 Admin Spec!)
        item {
            var showPermissionsMatrix by remember { mutableStateOf(false) }

            Text(
                "Simulated Permissions Manager",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Assigned Role for Verification tests:", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("OWNER", "ADMIN", "USER", "MODERATOR", "SUPPORT").forEach { role ->
                            Button(
                                onClick = { viewModel.setAdminOrUserRole("current_user", role) },
                                modifier = Modifier.weight(1f).testTag("role_button_$role"),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (currentUser?.role == role) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (currentUser?.role == role) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Text(role, fontSize = 9.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showPermissionsMatrix = !showPermissionsMatrix },
                        modifier = Modifier.fillMaxWidth().testTag("toggle_permissions_matrix")
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if (showPermissionsMatrix) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(if (showPermissionsMatrix) "Hide Customizable Permissions" else "Configure Custom Assignable Permissions")
                        }
                    }

                    if (showPermissionsMatrix) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Individually Assignable Permissions:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            permissionsMap.keys.forEach { perm ->
                                val isAssigned = permissionsMap[perm] ?: false
                                FilterChip(
                                    selected = isAssigned,
                                    onClick = { permissionsMap[perm] = !isAssigned },
                                    label = { Text(perm, fontSize = 9.sp) },
                                    modifier = Modifier.testTag("permission_chip_$perm")
                                )
                            }
                        }
                    }
                }
            }
        }

        // User Moderation Console Card (Part 3 User Moderation Specs!)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("User Moderation Action Center", fontWeight = FontWeight.Bold) },
                    supportingContent = { Text("Warn, Mute, Ban, Shadow Ban, or Verify profiles dynamically") },
                    leadingContent = { Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    modifier = Modifier.clickable { showUserModerationDialog = true }.testTag("user_moderation_center_item")
                )
            }

            if (showUserModerationDialog) {
                var selectedUserForMod by remember { mutableStateOf("Liam Miller") }
                val targetUsersList = listOf("Liam Miller", "Aria Chen", "Sophia Vance", "current_user")

                AlertDialog(
                    onDismissRequest = { showUserModerationDialog = false },
                    title = { Text("User Moderation Action Desk") },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.height(300.dp).verticalScroll(rememberScrollState())
                        ) {
                            Text("1. Select Target User", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                targetUsersList.forEach { u ->
                                    FilterChip(
                                        selected = selectedUserForMod == u,
                                        onClick = { selectedUserForMod = u },
                                        label = { Text(u, fontSize = 9.sp) }
                                    )
                                }
                            }

                            HorizontalDivider()

                            // Warnings (Warn system!)
                            Text("2. Warn User System", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            OutlinedTextField(
                                value = warnReason,
                                onValueChange = { warnReason = it },
                                label = { Text("Warning Reason") },
                                modifier = Modifier.fillMaxWidth().testTag("warn_reason_field"),
                                placeholder = { Text("Spamming comment threads") }
                            )
                            Button(
                                onClick = {
                                    if (warnReason.isNotBlank()) {
                                        viewModel.warnUser(selectedUserForMod, warnReason)
                                        warnReason = ""
                                        showUserModerationDialog = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("submit_warn_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Issue Warning Note")
                            }

                            HorizontalDivider()

                            // Mute System
                            Text("3. Mute Controls", fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Muted Status")
                                Switch(checked = isMutedState, onCheckedChange = { isMutedState = it }, modifier = Modifier.testTag("mute_user_switch"))
                            }
                            OutlinedTextField(
                                value = muteReason,
                                onValueChange = { muteReason = it },
                                label = { Text("Mute Reason Notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    viewModel.muteUser(selectedUserForMod, isMutedState, muteReason)
                                    muteReason = ""
                                    showUserModerationDialog = false
                                },
                                modifier = Modifier.fillMaxWidth().testTag("submit_mute_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Apply Mute Status")
                            }

                            HorizontalDivider()

                            // Ban System
                            Text("4. Ban Actions", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Banned Status")
                                Switch(checked = isBannedState, onCheckedChange = { isBannedState = it })
                            }
                            OutlinedTextField(
                                value = banReason,
                                onValueChange = { banReason = it },
                                label = { Text("Ban Reason Notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    viewModel.banUser(selectedUserForMod, isBannedState, banReason)
                                    banReason = ""
                                    showUserModerationDialog = false
                                },
                                modifier = Modifier.fillMaxWidth().testTag("submit_ban_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Apply Ban Action")
                            }

                            HorizontalDivider()

                            // Shadow Ban
                            Text("5. Shadow Ban Control", fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Is Shadow Banned")
                                Switch(
                                    checked = isShadowBannedState,
                                    onCheckedChange = {
                                        isShadowBannedState = it
                                        viewModel.shadowBanUser(selectedUserForMod, it)
                                    },
                                    modifier = Modifier.testTag("shadow_ban_switch")
                                )
                            }

                            HorizontalDivider()

                            // Profile Verification
                            Text("6. Verification Badge", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Verified", "Premium", "None").forEach { v ->
                                    FilterChip(
                                        selected = selectedVerificationStatus == v,
                                        onClick = {
                                            selectedVerificationStatus = v
                                            viewModel.setUserVerification(selectedUserForMod, v)
                                        },
                                        label = { Text(v, fontSize = 9.sp) }
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showUserModerationDialog = false }) {
                            Text("Done")
                        }
                    }
                )
            }
        }

        // AI Provider replacement Desk (Part 3 AI Provider independent spec!)
        item {
            Text(
                "AI Provider Infrastructure",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Active AI Service Provider", fontWeight = FontWeight.Bold)
                    Text("Seamlessly hot-swap cognitive servers globally:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        providersList.forEach { p ->
                            FilterChip(
                                selected = selectedAiProvider == p,
                                onClick = {
                                    selectedAiProvider = p
                                    viewModel.submitSupportTicket("AI Provider Swap", "Provider switched to $p", "Active AI provider is now redirected to $p endpoint model instances.")
                                },
                                label = { Text(p, fontSize = 8.sp) },
                                modifier = Modifier.testTag("ai_provider_chip_$p")
                            )
                        }
                    }
                }
            }
        }

        // Configuration Control Panel
        item {
            Text(
                "Live Platform Settings",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ListItem(
                        headlineContent = { Text("Edit Remote Config") },
                        supportingContent = { Text("App Title, announcements, AI context prompts") },
                        leadingContent = { Icon(Icons.Default.SettingsRemote, contentDescription = null) },
                        modifier = Modifier.clickable { showConfigEditor = true }.testTag("edit_remote_config_item")
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Toggle Feature Flags") },
                        supportingContent = { Text("Instantly activate/deactivate Stories, AI, Games") },
                        leadingContent = { Icon(Icons.Default.ToggleOn, contentDescription = null) },
                        modifier = Modifier.clickable { showFlagsEditor = true }.testTag("toggle_feature_flags_item")
                    )
                }
            }
        }

        // Support Tickets & Appeals Console (Part 2 Support Requirement!)
        item {
            Text(
                "User Support Tickets & Helpdesk Appeals",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (tickets.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("No active user support requests.")
                    }
                }
            }
        } else {
            items(tickets) { ticket ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(ticket.category, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                            Badge(
                                containerColor = when (ticket.status) {
                                    "Open" -> MaterialTheme.colorScheme.secondary
                                    "Pending" -> Color(0xFFE65100)
                                    "Answered" -> MaterialTheme.colorScheme.primary
                                    "Resolved" -> Color(0xFF2E7D32)
                                    else -> Color.Gray
                                }
                            ) {
                                Text(ticket.status, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(ticket.subject, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                        Text(ticket.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (ticket.reply != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(4.dp))
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text("Admin Reply:", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                    Text(ticket.reply, fontSize = 12.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { viewModel.deleteSupportTicket(ticket.id) }) {
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = {
                                ticketToRespondTo = ticket
                                adminReplyText = ticket.reply ?: ""
                                selectedReplyStatus = "Resolved"
                            }) {
                                Text("Respond")
                            }
                        }
                    }
                }
            }
        }

        // User Content Reports Console (Part 3 Report Console!)
        item {
            Text(
                "Active User Violation Reports",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (reports.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("No violation reports active.")
                    }
                }
            }
        } else {
            items(reports) { r ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Report ID #${r.id} • ${r.reason}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                            Badge(
                                containerColor = when (r.status) {
                                    "Pending" -> Color(0xFFD84315)
                                    "Investigating" -> Color(0xFF0277BD)
                                    "Resolved" -> Color(0xFF2E7D32)
                                    else -> Color.Gray
                                }
                            ) {
                                Text(r.status, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Reporter: ${r.reporter} • Target: ${r.targetType} (ID: ${r.targetId})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(r.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        
                        if (r.resolution != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(4.dp)).padding(8.dp)) {
                                Column {
                                    Text("Resolution: ${r.resolution}", fontSize = 11.sp)
                                    if (r.assignedModerator != null) {
                                        Text("Moderator: ${r.assignedModerator}", fontSize = 9.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { viewModel.deleteReport(r.id) }, modifier = Modifier.testTag("delete_report_${r.id}")) {
                                Text("Discard", color = MaterialTheme.colorScheme.error)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    reportToRespondTo = r
                                    reportResolutionNotes = r.resolution ?: ""
                                    reportResolutionStatus = "Resolved"
                                    assignedModName = r.assignedModerator ?: currentUser?.username ?: "Admin"
                                },
                                modifier = Modifier.testTag("action_report_${r.id}")
                            ) {
                                Text("Action Report")
                            }
                        }
                    }
                }
            }
        }

        // Live Audit logs search and filter logic (Part 3 structured logs specs!)
        val filteredLogs = logs.filter { log ->
            val matchesSearch = logSearchQuery.isBlank() || 
                    log.action.contains(logSearchQuery, ignoreCase = true) || 
                    log.details.contains(logSearchQuery, ignoreCase = true) || 
                    log.performedBy.contains(logSearchQuery, ignoreCase = true)
            
            val matchesAction = logFilterAction == "ALL" || log.action.equals(logFilterAction, ignoreCase = true)
            matchesSearch && matchesAction
        }

        // Live Audit logs list
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "System Audit & Activity Logs",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { viewModel.clearLogs() }) {
                        Text("Wipe Audit")
                    }
                }

                OutlinedTextField(
                    value = logSearchQuery,
                    onValueChange = { logSearchQuery = it },
                    placeholder = { Text("Search logs by action or details...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().testTag("log_search_field"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    listOf("ALL", "AUTH_LOGIN", "ADMIN_WARN", "ADMIN_MUTE", "ADMIN_BAN", "POST_CREATE", "POST_DELETE", "BACKUP_SUCCESS", "REPORT_SUBMIT", "REPORT_ACTION").forEach { act ->
                        FilterChip(
                            selected = logFilterAction == act,
                            onClick = { logFilterAction = act },
                            label = { Text(act, fontSize = 8.sp) },
                            modifier = Modifier.testTag("filter_chip_$act")
                        )
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No matching audit logs found.")
                    }
                }
            }
        } else {
            items(filteredLogs) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                log.action,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp
                            )
                            Text(
                                log.performedBy,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            log.details,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }

    // Remote Config Editor Modal
    if (showConfigEditor) {
        AlertDialog(
            onDismissRequest = { showConfigEditor = false },
            title = { Text("Remote Config Editor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = appTitleInput,
                        onValueChange = { appTitleInput = it },
                        label = { Text("Application Title") },
                        modifier = Modifier.fillMaxWidth().testTag("app_title_config")
                    )
                    OutlinedTextField(
                        value = annInput,
                        onValueChange = { annInput = it },
                        label = { Text("Announcement Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text("AI System Instructions") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = storyDurationInput,
                        onValueChange = { storyDurationInput = it },
                        label = { Text("Story Duration (Seconds)") },
                        modifier = Modifier.fillMaxWidth().testTag("story_duration_config"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Show Maintenance Banner")
                        Switch(
                            checked = maintenanceBannerInput,
                            onCheckedChange = { maintenanceBannerInput = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Active Maintenance Mode")
                        Switch(
                            checked = maintenanceModeInput,
                            onCheckedChange = { maintenanceModeInput = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateRemoteConfig(
                            RemoteConfig(
                                appTitle = appTitleInput,
                                announcements = annInput,
                                aiSystemPrompt = promptInput,
                                showMaintenanceBanner = maintenanceBannerInput,
                                isMaintenanceMode = maintenanceModeInput,
                                storyDurationSeconds = storyDurationInput.toIntOrNull() ?: 15
                            )
                        )
                        showConfigEditor = false
                    },
                    modifier = Modifier.testTag("save_remote_config_button")
                ) {
                    Text("Apply Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfigEditor = false }) {
                    Text("Dismiss")
                }
            }
        )
    }

    // Feature Flags Editor Modal
    if (showFlagsEditor) {
        AlertDialog(
            onDismissRequest = { showFlagsEditor = false },
            title = { Text("Feature Flags Dashboard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Enable AI Services", fontWeight = FontWeight.Bold)
                        Switch(
                            checked = flagAiInput,
                            onCheckedChange = { flagAiInput = it },
                            modifier = Modifier.testTag("flag_ai_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Enable Stories row")
                        Switch(
                            checked = flagStoriesInput,
                            onCheckedChange = { flagStoriesInput = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Enable Entertainment Games")
                        Switch(
                            checked = flagGamesInput,
                            onCheckedChange = { flagGamesInput = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Voice Chat (Future Ready)")
                        Switch(
                            checked = flagVoiceInput,
                            onCheckedChange = { flagVoiceInput = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateFeatureFlags(
                            FeatureFlags(
                                aiEnabled = flagAiInput,
                                storiesEnabled = flagStoriesInput,
                                gamesEnabled = flagGamesInput,
                                voiceChatEnabled = flagVoiceInput
                            )
                        )
                        showFlagsEditor = false
                    },
                    modifier = Modifier.testTag("save_feature_flags_button")
                ) {
                    Text("Save State")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFlagsEditor = false }) {
                    Text("Dismiss")
                }
            }
        )
    }

    // Support Ticket Responder Dialog (Part 2 Support Console Admin feature!)
    ticketToRespondTo?.let { ticket ->
        AlertDialog(
            onDismissRequest = { ticketToRespondTo = null },
            title = { Text("Respond to Ticket #${ticket.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Subject: ${ticket.subject}", fontWeight = FontWeight.Bold)
                    Text("Details: ${ticket.details}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    
                    OutlinedTextField(
                        value = adminReplyText,
                        onValueChange = { adminReplyText = it },
                        label = { Text("Admin Reply Text") },
                        modifier = Modifier.fillMaxWidth().height(100.dp).testTag("admin_reply_input")
                    )

                    Text("Update Status", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Answered", "Resolved", "Closed", "Pending").forEach { st ->
                            FilterChip(
                                selected = selectedReplyStatus == st,
                                onClick = { selectedReplyStatus = st },
                                label = { Text(st, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.replyToSupportTicket(ticket.id, adminReplyText, selectedReplyStatus)
                        ticketToRespondTo = null
                        adminReplyText = ""
                    },
                    modifier = Modifier.testTag("submit_admin_response_button")
                ) {
                    Text("Send Response")
                }
            },
            dismissButton = {
                TextButton(onClick = { ticketToRespondTo = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // User Report Action dialog (Part 3 Report Console Action!)
    reportToRespondTo?.let { rep ->
        AlertDialog(
            onDismissRequest = { reportToRespondTo = null },
            title = { Text("Moderate Violation Report #${rep.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Reason: ${rep.reason}", fontWeight = FontWeight.Bold)
                    Text("Reporter: ${rep.reporter} • Target: ${rep.targetType} (ID: ${rep.targetId})", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Details: ${rep.details}", fontSize = 12.sp)
                    HorizontalDivider()

                    OutlinedTextField(
                        value = reportResolutionNotes,
                        onValueChange = { reportResolutionNotes = it },
                        label = { Text("Resolution Notes") },
                        modifier = Modifier.fillMaxWidth().height(80.dp).testTag("report_resolution_input"),
                        placeholder = { Text("Warnings issued or content hidden.") }
                    )

                    OutlinedTextField(
                        value = assignedModName,
                        onValueChange = { assignedModName = it },
                        label = { Text("Assigned Moderator") },
                        modifier = Modifier.fillMaxWidth().testTag("report_moderator_input")
                    )

                    Text("Report Decision Status", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Investigating", "Resolved", "Rejected").forEach { rs ->
                            FilterChip(
                                selected = reportResolutionStatus == rs,
                                onClick = { reportResolutionStatus = rs },
                                label = { Text(rs, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateReport(rep.id, reportResolutionStatus, reportResolutionNotes, assignedModName)
                        reportToRespondTo = null
                        reportResolutionNotes = ""
                    },
                    modifier = Modifier.testTag("submit_report_action_button")
                ) {
                    Text("Apply Moderation")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportToRespondTo = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
