package com.ziptoapk.build

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ziptoapk.build.data.repository.ProjectRepository
import com.ziptoapk.build.data.security.SecureStorage
import com.ziptoapk.build.ui.screens.addproject.AddProjectScreen
import com.ziptoapk.build.ui.screens.ai.AiHealScreen
import com.ziptoapk.build.ui.screens.apk.ApkLibraryScreen
import com.ziptoapk.build.ui.screens.build.BuildMonitorScreen
import com.ziptoapk.build.ui.screens.github.GitHubConnectScreen
import com.ziptoapk.build.ui.screens.home.HomeScreen
import com.ziptoapk.build.ui.screens.lock.LockScreen
import com.ziptoapk.build.ui.screens.logs.LogsScreen
import com.ziptoapk.build.ui.screens.project.ProjectDetailScreen
import com.ziptoapk.build.ui.screens.repo.SelectRepoScreen
import com.ziptoapk.build.ui.screens.settings.SettingsScreen
import com.ziptoapk.build.ui.screens.splash.SplashScreen
import com.ziptoapk.build.ui.theme.Background
import com.ziptoapk.build.ui.theme.ZipToApkTheme
import java.util.Locale

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val secure = SecureStorage(this)
        val lang = secure.getLanguage()
        applyLanguage(lang)

        setContent {
            ZipToApkTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Background) {
                    AppNavigation(secure)
                }
            }
        }
    }

    private fun applyLanguage(lang: String) {
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = resources.configuration
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}

@Composable
fun AppNavigation(secure: SecureStorage) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val projectRepo = remember { ProjectRepository(context) }

    var projects by remember { mutableStateOf(projectRepo.getAllProjects()) }
    var unlocked by remember { mutableStateOf(!secure.isAppLockEnabled()) }

    fun refreshProjects() {
        projects = projectRepo.getAllProjects()
    }

    if (!unlocked) {
        LockScreen(onUnlocked = { unlocked = true })
        return
    }

    NavHost(navController = navController, startDestination = "splash") {

        composable("splash") {
            SplashScreen {
                navController.navigate("home") {
                    popUpTo("splash") { inclusive = true }
                }
            }
        }

        composable("home") {
            LaunchedEffect(Unit) { refreshProjects() }
            HomeScreen(
                projects = projects,
                onAddProject = { navController.navigate("add_project") },
                onProjectClick = { p -> navController.navigate("project/${p.id}") },
                onSettings = { navController.navigate("settings") },
                onGitHub = { navController.navigate("github") },
                onRefresh = { refreshProjects() }
            )
        }

        composable("github") {
            GitHubConnectScreen(
                onBack = { navController.popBackStack() },
                onConnected = { navController.popBackStack() }
            )
        }

        composable("add_project") {
            AddProjectScreen(
                onBack = { navController.popBackStack() },
                onProjectCreated = { id ->
                    refreshProjects()
                    navController.navigate("project/$id") {
                        popUpTo("home")
                    }
                }
            )
        }

        composable(
            "project/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            ProjectDetailScreen(
                projectId = id,
                onBack = { navController.popBackStack() },
                onLinkRepo = { navController.navigate("select_repo/$id") },
                onMonitorBuild = { owner, repo, runId ->
                    navController.navigate("build/$owner/$repo/$runId")
                },
                onViewLogs = { owner, repo, runId ->
                    navController.navigate("logs/$owner/$repo/$runId")
                },
                onDeleted = {
                    refreshProjects()
                    navController.popBackStack()
                }
            )
        }

        composable(
            "select_repo/{projectId}",
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            SelectRepoScreen(
                projectId = projectId,
                onBack = { navController.popBackStack() },
                onLinked = {
                    refreshProjects()
                    navController.popBackStack()
                }
            )
        }

        composable(
            "build/{owner}/{repo}/{runId}",
            arguments = listOf(
                navArgument("owner") { type = NavType.StringType },
                navArgument("repo") { type = NavType.StringType },
                navArgument("runId") { type = NavType.LongType }
            )
        ) { entry ->
            val owner = entry.arguments?.getString("owner") ?: return@composable
            val repo = entry.arguments?.getString("repo") ?: return@composable
            val runId = entry.arguments?.getLong("runId") ?: return@composable
            BuildMonitorScreen(
                owner = owner,
                repo = repo,
                runId = runId,
                onBack = { navController.popBackStack() },
                onViewLogs = { navController.navigate("logs/$owner/$repo/$runId") },
                onDownloadArtifacts = {
                    navController.navigate("apk/$owner/$repo/$runId")
                }
            )
        }

        composable(
            "logs/{owner}/{repo}/{runId}",
            arguments = listOf(
                navArgument("owner") { type = NavType.StringType },
                navArgument("repo") { type = NavType.StringType },
                navArgument("runId") { type = NavType.LongType }
            )
        ) { entry ->
            val owner = entry.arguments?.getString("owner") ?: return@composable
            val repo = entry.arguments?.getString("repo") ?: return@composable
            val runId = entry.arguments?.getLong("runId") ?: return@composable
            LogsScreen(
                owner = owner,
                repo = repo,
                runId = runId,
                onBack = { navController.popBackStack() },
                onAiHeal = { excerpt ->
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.set("log_excerpt", excerpt)
                    navController.navigate("ai_heal")
                }
            )
        }

        composable("ai_heal") {
            val excerpt = navController.previousBackStackEntry
                ?.savedStateHandle
                ?.get<String>("log_excerpt") ?: ""
            AiHealScreen(
                logExcerpt = excerpt,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            "apk/{owner}/{repo}/{runId}",
            arguments = listOf(
                navArgument("owner") { type = NavType.StringType },
                navArgument("repo") { type = NavType.StringType },
                navArgument("runId") { type = NavType.LongType }
            )
        ) { entry ->
            val owner = entry.arguments?.getString("owner")
            val repo = entry.arguments?.getString("repo")
            val runId = entry.arguments?.getLong("runId")
            ApkLibraryScreen(
                owner = owner,
                repo = repo,
                runId = runId,
                onBack = { navController.popBackStack() }
            )
        }

        composable("apk_library") {
            ApkLibraryScreen(onBack = { navController.popBackStack() })
        }

        composable("settings") {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onLanguageChanged = { }
            )
        }
    }
}
