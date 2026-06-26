package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MillerViewModel
import com.example.ui.viewmodel.MillerViewModelFactory

class MainActivity : ComponentActivity() {

  // Initialize ViewModel using custom factory with access to database repository
  private val viewModel: MillerViewModel by viewModels {
    MillerViewModelFactory(application, (application as MillerApplication).repository)
  }

  @OptIn(ExperimentalMaterial3Api::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      MyApplicationTheme {
        val navController = rememberNavController()
        val currentUser by viewModel.currentUserState.collectAsState()
        val posts by viewModel.feedPostsState.collectAsState()
        val messages by viewModel.chatMessagesState.collectAsState()
        val systemLogs by viewModel.systemLogsState.collectAsState()

        val remoteConfig = viewModel.remoteConfig
        val featureFlags = viewModel.featureFlags

        var selectedTab by remember { mutableStateOf("feed") }

        // Live Maintenance Mode block (simulates remote control without compilation!)
        if (remoteConfig.isMaintenanceMode) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.background)
              .padding(32.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(
                Icons.Default.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(80.dp)
              )
              Spacer(modifier = Modifier.height(24.dp))
              Text(
                text = "${remoteConfig.appTitle} is under maintenance",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = remoteConfig.maintenanceMessage,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(24.dp))
              Button(
                onClick = { 
                  // Reset maintenance state locally from owner shortcut (for easier demo verification)
                  viewModel.updateRemoteConfig(remoteConfig.copy(isMaintenanceMode = false))
                },
                modifier = Modifier.testTag("exit_maintenance_debug")
              ) {
                Text("Dismiss Maintenance (Owner bypass)")
              }
            }
          }
        } else {
          Scaffold(
            topBar = {
              Column {
                // Main Header
                TopAppBar(
                  title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        imageVector = Icons.Default.AllInclusive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = remoteConfig.appTitle, // Remotely configurable title!
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp
                      )
                    }
                  },
                  actions = {
                    // Quick Action Badge for active Owner status
                    Badge(
                      containerColor = MaterialTheme.colorScheme.primaryContainer,
                      contentColor = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(end = 16.dp)
                    ) {
                      Text(
                        text = currentUser?.role ?: "OWNER",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  },
                  colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                  )
                )

                // Optional Broadcast announcement banner
                if (remoteConfig.announcements.isNotEmpty()) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(
                        Brush.horizontalGradient(
                          colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                          )
                        )
                      )
                      .padding(horizontal = 16.dp, vertical = 8.dp)
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Icon(
                        Icons.Default.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = remoteConfig.announcements,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                      )
                    }
                  }
                }

                // Optional maintenance banner
                if (remoteConfig.showMaintenanceBanner) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(Color(0xFFE65100))
                      .padding(horizontal = 16.dp, vertical = 6.dp)
                  ) {
                    Text(
                      text = "⚠️ Warning: ${remoteConfig.maintenanceMessage}",
                      color = Color.White,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.fillMaxWidth()
                    )
                  }
                }
              }
            },
            bottomBar = {
              // Custom Bottom Navigation Bar satisfying insets & style rules
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars,
                modifier = Modifier.testTag("main_navigation_bar")
              ) {
                // Tab items
                val navItems = mutableListOf(
                  NavigationTabItem("feed", "Feed", Icons.Default.Feed),
                  NavigationTabItem("chat", "Chat", Icons.Default.Forum)
                )

                if (featureFlags.aiEnabled) {
                  navItems.add(NavigationTabItem("ai", "AI Learn", Icons.Default.AutoAwesome))
                }

                if (featureFlags.gamesEnabled) {
                  navItems.add(NavigationTabItem("games", "Games", Icons.Default.SportsEsports))
                }

                // Always include Admin & Profile tabs
                navItems.add(NavigationTabItem("admin", "Admin", Icons.Default.AdminPanelSettings))
                navItems.add(NavigationTabItem("profile", "Profile", Icons.Default.AccountCircle))

                navItems.forEach { item ->
                  val isSelected = selectedTab == item.route
                  NavigationBarItem(
                    selected = isSelected,
                    onClick = {
                      selectedTab = item.route
                      navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                      }
                    },
                    icon = {
                      Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                      )
                    },
                    label = {
                      Text(
                        text = item.label,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 10.sp
                      )
                    },
                    colors = NavigationBarItemDefaults.colors(
                      selectedIconColor = MaterialTheme.colorScheme.primary,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                  )
                }
              }
            }
          ) { innerPadding ->
            // Host navigation graph
            NavHost(
              navController = navController,
              startDestination = "feed",
              modifier = Modifier.fillMaxSize()
            ) {
              composable("feed") {
                FeedScreen(
                  viewModel = viewModel,
                  currentUser = currentUser,
                  posts = posts,
                  modifier = Modifier.padding(innerPadding)
                )
              }
              composable("chat") {
                ChatScreen(
                  viewModel = viewModel,
                  currentUser = currentUser,
                  messages = messages,
                  modifier = Modifier.padding(innerPadding)
                )
              }
              composable("ai") {
                AiScreen(
                  viewModel = viewModel,
                  modifier = Modifier.padding(innerPadding)
                )
              }
              composable("games") {
                GameScreen(
                  viewModel = viewModel,
                  modifier = Modifier.padding(innerPadding)
                )
              }
              composable("admin") {
                AdminScreen(
                  viewModel = viewModel,
                  currentUser = currentUser,
                  logs = systemLogs,
                  modifier = Modifier.padding(innerPadding)
                )
              }
              composable("profile") {
                ProfileScreen(
                  viewModel = viewModel,
                  currentUser = currentUser,
                  modifier = Modifier.padding(innerPadding)
                )
              }
            }
          }
        }
      }
    }
  }
}

data class NavigationTabItem(val route: String, val label: String, val icon: ImageVector)
