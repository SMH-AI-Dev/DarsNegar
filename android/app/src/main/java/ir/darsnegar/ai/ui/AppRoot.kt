package ir.darsnegar.ai.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.ui.screens.AssetsScreen
import ir.darsnegar.ai.ui.screens.CreateWizardScreen
import ir.darsnegar.ai.ui.screens.DashboardScreen
import ir.darsnegar.ai.ui.screens.EditorScreen
import ir.darsnegar.ai.ui.screens.GuideScreen
import ir.darsnegar.ai.ui.screens.LibraryScreen
import ir.darsnegar.ai.ui.screens.OnboardingScreen
import ir.darsnegar.ai.ui.screens.ProjectsScreen
import ir.darsnegar.ai.ui.screens.SettingsScreen
import ir.darsnegar.ai.ui.screens.VoiceStudioScreen
import ir.darsnegar.ai.ui.screens.AboutScreen

object Routes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val CREATE = "create"
    const val PROJECTS = "projects"
    const val LIBRARY = "library"
    const val VOICE = "voice"
    const val ASSETS = "assets"
    const val SETTINGS = "settings"
    const val GUIDE = "guide"
    const val ABOUT = "about"
    const val EDITOR = "editor/{projectId}"
    fun editor(projectId: String) = "editor/$projectId"
    const val LESSON = "lesson/{bookId}/{lessonId}"
    fun lesson(bookId: String, lessonId: String) = "lesson/$bookId/$lessonId"
}

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomDestinations = listOf(
    BottomDestination(Routes.DASHBOARD, "خانه", Icons.Filled.Home),
    BottomDestination(Routes.PROJECTS, "پروژه‌ها", Icons.Filled.Movie),
    BottomDestination(Routes.CREATE, "ساخت", Icons.Filled.AddCircle),
    BottomDestination(Routes.LIBRARY, "کتاب‌ها", Icons.AutoMirrored.Filled.MenuBook),
    BottomDestination(Routes.VOICE, "صدا", Icons.Filled.Mic),
    BottomDestination(Routes.GUIDE, "راهنما", Icons.Filled.Info),
    BottomDestination(Routes.ABOUT, "درباره", Icons.Filled.Info),
)

@Composable
fun AppRoot(container: AppContainer, mainViewModel: MainViewModel) {
    val profile by mainViewModel.profile.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    if (!profile.onboardingDone && currentRoute != Routes.ONBOARDING) {
        OnboardingScreen(
            existingName = profile.name,
            existingSchool = profile.school,
            existingGrade = profile.grade,
            onComplete = { name, school, grade, gender ->
                mainViewModel.completeOnboarding(name, school, grade, gender)
            },
        )
        return
    }

    val showBottomBar = currentRoute in bottomDestinations.map { it.route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                ) {
                    bottomDestinations.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        container = container,
                        mainViewModel = mainViewModel,
                        onOpenProjects = { navController.navigate(Routes.PROJECTS) },
                        onCreate = { navController.navigate(Routes.CREATE) },
                        onOpenLibrary = { navController.navigate(Routes.LIBRARY) },
                        onOpenVoice = { navController.navigate(Routes.VOICE) },
                        onOpenAssets = { navController.navigate(Routes.ASSETS) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenGuide = { navController.navigate(Routes.GUIDE) },
                        onOpenProject = { id -> navController.navigate(Routes.editor(id)) },
                    )
                }
                composable(Routes.CREATE) {
                    CreateWizardScreen(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onCreated = { id ->
                            navController.navigate(Routes.editor(id)) {
                                popUpTo(Routes.CREATE) { inclusive = true }
                            }
                        },
                    )
                }
                composable(Routes.PROJECTS) {
                    ProjectsScreen(
                        container = container,
                        onCreate = { navController.navigate(Routes.CREATE) },
                        onOpen = { id -> navController.navigate(Routes.editor(id)) },
                    )
                }
                composable(Routes.LIBRARY) {
                    LibraryScreen(
                        container = container,
                        onOpenLesson = { bookId, lessonId ->
                            navController.navigate(Routes.lesson(bookId, lessonId))
                        },
                    )
                }
                composable(
                    Routes.LESSON,
                    arguments = listOf(
                        navArgument("bookId") { type = NavType.StringType },
                        navArgument("lessonId") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val bookId = entry.arguments?.getString("bookId").orEmpty()
                    val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                    ir.darsnegar.ai.ui.screens.LessonDetailScreen(
                        container = container,
                        bookId = bookId,
                        lessonId = lessonId,
                        onBack = { navController.popBackStack() },
                        onCreateVideo = { navController.navigate(Routes.CREATE) },
                    )
                }
                composable(Routes.VOICE) {
                    VoiceStudioScreen(
                        container = container,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.GUIDE) {
                    GuideScreen(
                        container = container,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ABOUT) {
                    AboutScreen(
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ASSETS) {
                    AssetsScreen(
                        container = container,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        container = container,
                        mainViewModel = mainViewModel,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    Routes.EDITOR,
                    arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
                ) { entry ->
                    val projectId = entry.arguments?.getString("projectId").orEmpty()
                    EditorScreen(
                        container = container,
                        projectId = projectId,
                        onBack = { navController.popBackStack() },
                        onOpenAssets = { navController.navigate(Routes.ASSETS) },
                    )
                }
            }
        }
    }
}
