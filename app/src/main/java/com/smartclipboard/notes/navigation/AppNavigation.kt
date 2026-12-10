package com.smartclipboard.notes.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.SmartNotesViewModel
import com.smartclipboard.notes.ui.screens.FolderDetailsScreen
import com.smartclipboard.notes.ui.screens.FoldersScreen
import com.smartclipboard.notes.ui.screens.HomeScreen
import com.smartclipboard.notes.ui.screens.NoteDetailsScreen
import com.smartclipboard.notes.ui.screens.SearchScreen
import com.smartclipboard.notes.ui.screens.SettingsScreen
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.BrandPurpleDark
import com.smartclipboard.notes.ui.theme.BrandPurpleLight
import com.smartclipboard.notes.ui.theme.LightSurface
import com.smartclipboard.notes.ui.theme.TextSecondary

object Routes {
    const val HOME = "home"
    const val FOLDERS = "folders"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val FOLDER_DETAILS = "folder/{folderId}"
    const val NOTE_DETAILS = "note/{noteId}"

    fun folderDetails(folderId: Long) = "folder/$folderId"
    fun noteDetails(noteId: Long) = "note/$noteId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomNavTabs = listOf(
    BottomNavTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(Routes.FOLDERS, "Folders", Icons.Filled.Folder, Icons.Outlined.Folder),
    BottomNavTab(Routes.SETTINGS, "Settings", Icons.Outlined.Settings, Icons.Outlined.Settings)
)

@Composable
fun AppNavigation(
    uiState: SmartNotesUiState,
    viewModel: SmartNotesViewModel,
    onManualReadClipboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    val showBottomBar = currentDestination?.route in setOf(
        Routes.HOME,
        Routes.FOLDERS,
        Routes.SETTINGS
    )

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            viewModel.clearStatusMessage()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateToTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = BrandPurpleDark,
                    contentColor = Color.White,
                    actionColor = BrandPurpleLight
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = LightSurface,
                    tonalElevation = 4.dp
                ) {
                    bottomNavTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTopLevel(tab.route) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color.Transparent,
                                selectedTextColor = BrandPurple,
                                unselectedTextColor = TextSecondary
                            ),
                            icon = {
                                if (selected) {
                                    Surface(
                                        modifier = Modifier.size(38.dp),
                                        shape = CircleShape,
                                        color = BrandPurple
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = tab.selectedIcon,
                                                contentDescription = tab.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = TextSecondary
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(180)) +
                    slideInHorizontally(animationSpec = tween(200)) { it / 12 }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(150))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(180))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(150)) +
                    slideOutHorizontally(animationSpec = tween(200)) { it / 12 }
            }
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    uiState = uiState,
                    onOpenSearch = {
                        navController.navigate(Routes.SEARCH) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSettings = { navigateToTopLevel(Routes.SETTINGS) },
                    onViewAllFolders = { navigateToTopLevel(Routes.FOLDERS) },
                    onOpenFolder = { folderId ->
                        navController.navigate(Routes.folderDetails(folderId)) {
                            launchSingleTop = true
                        }
                    },
                    onSetActiveFolder = viewModel::setActiveFolder,
                    onCreateFolder = viewModel::createFolder,
                    onRenameFolder = viewModel::renameFolder,
                    onDeleteFolder = viewModel::deleteFolder
                )
            }

            composable(Routes.FOLDERS) {
                FoldersScreen(
                    uiState = uiState,
                    onOpenFolder = { folderId ->
                        navController.navigate(Routes.folderDetails(folderId)) {
                            launchSingleTop = true
                        }
                    },
                    onSetActiveFolder = viewModel::setActiveFolder,
                    onCreateFolder = viewModel::createFolder,
                    onRenameFolder = viewModel::renameFolder,
                    onDeleteFolder = viewModel::deleteFolder
                )
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onOpenFolder = { folderId ->
                        navController.navigate(Routes.folderDetails(folderId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenNote = { noteId ->
                        navController.navigate(Routes.noteDetails(noteId)) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    onToggleAutoCapture = viewModel::setAutoCaptureEnabled,
                    onSetActiveFolder = viewModel::setActiveFolder,
                    onCreateFolder = { name, makeActive ->
                        viewModel.createFolder(name, makeActive, null)
                    },
                    onManualReadClipboard = onManualReadClipboard,
                    onCleanStorage = viewModel::cleanUnusedStorage
                )
            }

            composable(
                route = Routes.FOLDER_DETAILS,
                arguments = listOf(navArgument("folderId") { type = NavType.LongType })
            ) { backStackEntry ->
                val folderId = backStackEntry.arguments?.getLong("folderId") ?: -1L
                FolderDetailsScreen(
                    folderId = folderId,
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onFolderOpened = viewModel::markFolderOpened,
                    onOpenFolder = { targetId ->
                        if (targetId != folderId) {
                            navController.navigate(Routes.folderDetails(targetId))
                        }
                    },
                    onSetActiveFolder = viewModel::setActiveFolder,
                    onCreateSubfolder = { name, parentId ->
                        viewModel.createFolder(name, makeActive = false, parentFolderId = parentId)
                    },
                    onRenameFolder = viewModel::renameFolder,
                    onDeleteFolder = viewModel::deleteFolder,
                    onOpenNote = { noteId ->
                        navController.navigate(Routes.noteDetails(noteId)) {
                            launchSingleTop = true
                        }
                    },
                    onCreateNote = viewModel::createManualNote,
                    onTogglePinNote = viewModel::togglePinNote,
                    onEditNote = viewModel::updateNote,
                    onDeleteNote = { noteId -> viewModel.deleteNote(noteId) }
                )
            }

            composable(
                route = Routes.NOTE_DETAILS,
                arguments = listOf(navArgument("noteId") { type = NavType.LongType })
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
                NoteDetailsScreen(
                    noteId = noteId,
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onTogglePin = viewModel::togglePinNote,
                    onEditNote = viewModel::updateNote
                )
            }
        }
    }
}
