package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isCreateCenter: Boolean = false,
    val testTag: String
)

private val navItems = listOf(
    NavItemSpec(AppTab.DISCOVER, "Home", Icons.Filled.Home, Icons.Outlined.Home, testTag = "nav_discover"),
    NavItemSpec(AppTab.LIVE, "Live", Icons.Filled.Sensors, Icons.Outlined.Sensors, testTag = "nav_live"),
    NavItemSpec(AppTab.STUDIO, "Create", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, isCreateCenter = true, testTag = "nav_studio"),
    NavItemSpec(AppTab.CREATORS, "Subs", Icons.Filled.Subscriptions, Icons.Outlined.Subscriptions, testTag = "nav_creators"),
    NavItemSpec(AppTab.LIBRARY, "You", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle, testTag = "nav_library")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyOutletApp(viewModel: MyOutletViewModel) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showRoleMenu by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }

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
                    Spacer(Modifier.height(12.dp))
                    navItems.forEach { item ->
                        val selected = ui.activeTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MoText,
                                selectedTextColor = MoText,
                                indicatorColor = MoPanel2,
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
                            contentColor = MoText
                        )
                    }
                },
                topBar = {
                    Surface(color = MoNavBg, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            if (searchExpanded) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = {
                                        searchExpanded = false
                                        viewModel.updateSearch("")
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search", tint = MoText)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MoPanel2)
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (ui.searchQuery.isEmpty()) {
                                                    Text(
                                                        "Search MyOutlet",
                                                        color = MoMuted,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                                androidx.compose.foundation.text.BasicTextField(
                                                    value = ui.searchQuery,
                                                    onValueChange = {
                                                        viewModel.updateSearch(it)
                                                        if (ui.activeTab != AppTab.DISCOVER) viewModel.selectTab(AppTab.DISCOVER)
                                                    },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MoText),
                                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MoChipActive),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("discover_search_input")
                                                )
                                            }
                                            if (ui.searchQuery.isNotEmpty()) {
                                                Icon(
                                                    Icons.Filled.Close,
                                                    contentDescription = "Clear search",
                                                    tint = MoMuted,
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clickable { viewModel.updateSearch("") }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BrandWordmark(modifier = Modifier.weight(1f))

                                    IconButton(
                                        onClick = {
                                            viewModel.selectTab(AppTab.LIBRARY)
                                        },
                                        modifier = Modifier.testTag("notifications_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotifications > 0) {
                                                    Badge(containerColor = MoLiveRed, contentColor = Color.White) {
                                                        Text(unreadNotifications.toString(), fontSize = 9.sp)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = MoText)
                                        }
                                    }

                                    IconButton(
                                        onClick = { searchExpanded = true },
                                        modifier = Modifier.testTag("top_search_button")
                                    ) {
                                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = MoText)
                                    }

                                    Box {
                                        IconButton(
                                            onClick = { showRoleMenu = true },
                                            modifier = Modifier.testTag("session_role_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(MoHeroGlow),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = ui.db.activeRole.displayName.take(1).uppercase(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MoAccent
                                                )
                                            }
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
                                            HorizontalDivider(color = MoLine)
                                            DropdownMenuItem(
                                                text = { Text("FAQ & Help", color = MoText) },
                                                leadingIcon = { Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = MoMuted) },
                                                onClick = {
                                                    showRoleMenu = false
                                                    viewModel.setShowFaq(true)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        // Authentic flat YouTube bottom navigation bar on #0F0F0F with hairline top border
                        Surface(
                            color = MoNavBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                HorizontalDivider(color = MoLine, thickness = 0.5.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .height(54.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    navItems.forEach { item ->
                                        val selected = ui.activeTab == item.tab
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag(item.testTag)
                                                .clickable { viewModel.selectTab(item.tab) }
                                        ) {
                                            if (item.isCreateCenter) {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label,
                                                    tint = MoText,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            } else {
                                                BadgedBox(
                                                    badge = {
                                                        if (item.tab == AppTab.LIVE && liveCount > 0) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(7.dp)
                                                                    .clip(CircleShape)
                                                                    .background(MoLiveRed)
                                                            )
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = item.label,
                                                        tint = if (selected) MoText else MoMuted,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = item.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                    ),
                                                    color = if (selected) MoText else MoMuted,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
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

        ui.activeCreatorHandle?.let { handle ->
            CreatorProfileOverlay(handle = handle, ui = ui, viewModel = viewModel, onDismiss = viewModel::closeCreatorProfile)
        }

        ui.activeMediaId?.let { mediaId ->
            MediaPlayerOverlay(mediaId = mediaId, liveStreamId = ui.activeLiveStreamId, ui = ui, viewModel = viewModel, onDismiss = viewModel::closePlayer)
        }

        ui.showSongRequestStreamId?.let { streamId ->
            SongRequestDialog(streamId = streamId, ui = ui, viewModel = viewModel, onDismiss = viewModel::closeSongRequests)
        }

        if (ui.showFaq) {
            FaqOverlay(onDismiss = { viewModel.setShowFaq(false) })
        }
    }
}
