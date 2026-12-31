package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SessionRole
import com.example.ui.AppTab
import com.example.ui.MyOutletViewModel
import com.example.ui.components.BrandWordmark
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    private val viewModel: MyOutletViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            MyOutletTheme {
                MyOutletApp(viewModel)
            }
        }
    }
}

private data class NavItemSpec(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItemSpec(AppTab.DISCOVER, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    NavItemSpec(AppTab.LIVE, Icons.Filled.Sensors, Icons.Outlined.Sensors, "nav_live"),
    NavItemSpec(AppTab.CREATORS, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_creators"),
    NavItemSpec(AppTab.LIBRARY, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_library"),
    NavItemSpec(AppTab.STUDIO, Icons.Filled.VideoSettings, Icons.Outlined.VideoSettings, "nav_studio")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyOutletApp(viewModel: MyOutletViewModel) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showRoleMenu by remember { mutableStateOf(false) }

    val unreadNotifications = remember(ui.db) {
        val id = ui.db.activeRole.memberId ?: return@remember 0
        ui.db.notifications.count { it.recipientMemberId == id && it.readAt == null }
    }

    val liveCount = remember(ui.db.liveStreams) {
        ui.db.liveStreams.count { it.status == "live" }
    }

    LaunchedEffect(ui.statusMessage) {
        val msg = ui.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearStatus()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MoBg)
    ) {
        val useRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MoNavBg,
                    contentColor = MoText,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                ) {
                    Spacer(Modifier.height(16.dp))
                    navItems.forEach { item ->
                        val selected = ui.activeTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (item.tab == AppTab.LIBRARY && unreadNotifications > 0) {
                                            Badge(containerColor = MoAccent, contentColor = MoOnAccent) {
                                                Text(unreadNotifications.toString())
                                            }
                                        } else if (item.tab == AppTab.LIVE && liveCount > 0) {
                                            Badge(containerColor = MoLiveRed)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                }
                            },
                            label = { Text(item.tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MoOnAccent,
                                selectedTextColor = MoAccent,
                                indicatorColor = MoAccent,
                                unselectedIconColor = MoMuted,
                                unselectedTextColor = MoMuted
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Scaffold(
                containerColor = MoBg,
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (ui.isErrorStatus) MoDanger else MoPanel2,
                            contentColor = if (ui.isErrorStatus) MoBg else MoText
                        )
                    }
                },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MoNavBg,
                            titleContentColor = MoText,
                            actionIconContentColor = MoMuted
                        ),
                        title = { BrandWordmark() },
                        actions = {
                            Box {
                                TextButton(
                                    onClick = { showRoleMenu = true },
                                    modifier = Modifier.testTag("session_role_button")
                                ) {
                                    Icon(
                                        Icons.Filled.AccountCircle,
                                        contentDescription = null,
                                        tint = MoAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = ui.db.activeRole.label,
                                        color = MoText,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                DropdownMenu(
                                    expanded = showRoleMenu,
                                    onDismissRequest = { showRoleMenu = false },
                                    containerColor = MoPanel
                                ) {
                                    SessionRole.entries.forEach { role ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(role.label, color = if (role == ui.db.activeRole) MoAccent else MoText)
                                                    Text(role.displayName, style = MaterialTheme.typography.bodySmall, color = MoMuted)
                                                }
                                            },
                                            leadingIcon = {
                                                if (role == ui.db.activeRole) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, tint = MoAccent)
                                                }
                                            },
                                            onClick = {
                                                showRoleMenu = false
                                                viewModel.switchRole(role)
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { viewModel.setShowFaq(true) },
                                modifier = Modifier.testTag("faq_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = "Frequently asked questions",
                                    tint = MoMuted
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MoNavBg,
                            contentColor = MoText,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = ui.activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (item.tab == AppTab.LIBRARY && unreadNotifications > 0) {
                                                    Badge(containerColor = MoAccent, contentColor = MoOnAccent) {
                                                        Text(unreadNotifications.toString())
                                                    }
                                                } else if (item.tab == AppTab.LIVE && liveCount > 0) {
                                                    Badge(containerColor = MoLiveRed)
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.tab.label
                                            )
                                        }
                                    },
                                    label = { Text(item.tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MoOnAccent,
                                        selectedTextColor = MoAccent,
                                        indicatorColor = MoAccent,
                                        unselectedIconColor = MoMuted,
                                        unselectedTextColor = MoMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (ui.activeTab) {
                        AppTab.DISCOVER -> DiscoverScreen(ui = ui, viewModel = viewModel)
                        AppTab.LIVE -> LiveScreen(ui = ui, viewModel = viewModel)
                        AppTab.CREATORS -> CreatorsScreen(ui = ui, viewModel = viewModel)
                        AppTab.LIBRARY -> LibraryScreen(ui = ui, viewModel = viewModel)
                        AppTab.STUDIO -> StudioScreen(ui = ui, viewModel = viewModel)
                    }
                }
            }
        }

        // Full-screen modals & overlays with BackHandler
        ui.activeCreatorHandle?.let { handle ->
            CreatorProfileOverlay(
                handle = handle,
                ui = ui,
                viewModel = viewModel,
                onDismiss = viewModel::closeCreatorProfile
            )
        }

        ui.activeMediaId?.let { mediaId ->
            MediaPlayerOverlay(
                mediaId = mediaId,
                liveStreamId = ui.activeLiveStreamId,
                ui = ui,
                viewModel = viewModel,
                onDismiss = viewModel::closePlayer
            )
        }

        ui.showSongRequestStreamId?.let { streamId ->
            SongRequestDialog(
                streamId = streamId,
                ui = ui,
                viewModel = viewModel,
                onDismiss = viewModel::closeSongRequests
            )
        }

        if (ui.showFaq) {
            FaqOverlay(onDismiss = { viewModel.setShowFaq(false) })
        }
    }
}
