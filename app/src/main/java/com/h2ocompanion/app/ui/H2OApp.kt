package com.h2ocompanion.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.h2ocompanion.app.AppContainer
import com.h2ocompanion.app.R
import com.h2ocompanion.app.domain.ThemeMode
import com.h2ocompanion.app.domain.UserSettings
import com.h2ocompanion.app.ui.insights.InsightsScreen
import com.h2ocompanion.app.ui.learn.ArticleDetailScreen
import com.h2ocompanion.app.ui.learn.LearnScreen
import com.h2ocompanion.app.ui.onboarding.OnboardingScreen
import com.h2ocompanion.app.ui.settings.SettingsScreen
import com.h2ocompanion.app.ui.theme.H2OTheme
import com.h2ocompanion.app.ui.today.TodayScreen

private object Routes {
    const val TODAY = "today"
    const val INSIGHTS = "insights"
    const val LEARN = "learn"
    const val SETTINGS = "settings"
    const val ARTICLE = "article/{articleId}"
    fun article(id: String) = "article/$id"
}

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomDestinations = listOf(
    BottomDestination(Routes.TODAY, "Today", Icons.Rounded.WaterDrop),
    BottomDestination(Routes.INSIGHTS, "Insights", Icons.Rounded.Insights),
    BottomDestination(Routes.LEARN, "Learn", Icons.AutoMirrored.Rounded.MenuBook),
    BottomDestination(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
)

@Composable
fun H2OApp(container: AppContainer) {
    val settings by container.userPreferences.settings.collectAsStateWithLifecycle<UserSettings?>(
        initialValue = null,
    )
    val darkTheme = when (settings?.themeMode ?: ThemeMode.SYSTEM) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    H2OTheme(
        darkTheme = darkTheme,
        dynamicColor = settings?.dynamicColor ?: true,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            when {
                settings == null -> LoadingScreen()
                settings?.onboardingComplete != true -> OnboardingScreen(container)
                else -> MainScaffold(container)
            }
        }
    }
}

@Composable
private fun MainScaffold(container: AppContainer) {
    val navController = rememberNavController()
    val factory = remember(container) { AppViewModelFactory(container) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomDestinations.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                if (currentRoute != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label,
                                )
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            composable(Routes.TODAY) {
                TodayScreen(
                    factory = factory,
                    onOpenLearn = { navController.navigate(Routes.LEARN) },
                )
            }
            composable(Routes.INSIGHTS) {
                InsightsScreen(factory = factory)
            }
            composable(Routes.LEARN) {
                LearnScreen(
                    factory = factory,
                    onOpenArticle = { articleId -> navController.navigate(Routes.article(articleId)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(factory = factory)
            }
            composable(Routes.ARTICLE) { entry ->
                val articleId = entry.arguments?.getString("articleId").orEmpty()
                ArticleDetailScreen(
                    articleId = articleId,
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(88.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("H₂O Companion", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        }
    }
}
