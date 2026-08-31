package com.gilgitlingo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.google.firebase.auth.FirebaseUser
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.gilgitlingo.app.ui.screens.*
import com.gilgitlingo.app.ui.theme.*
import com.gilgitlingo.app.viewmodel.*
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GilgitLingoTheme {
                GilgitLingoApp()
            }
        }
    }
}

@Composable
fun GilgitLingoApp() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val courseViewModel: CourseViewModel = hiltViewModel()
    val phrasebookViewModel: PhrasebookViewModel = hiltViewModel()
    val translatorViewModel: TranslatorViewModel = hiltViewModel()
    val voiceViewModel: VoiceViewModel = hiltViewModel()
    val contributeViewModel: ContributeViewModel = hiltViewModel()
    val profileViewModel: ProfileViewModel = hiltViewModel()
    val adminReviewViewModel: AdminReviewViewModel = hiltViewModel()

    val currentUser by authViewModel.currentUser.collectAsState()
    val isGuest by authViewModel.isGuest.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.route?.let { route ->
        bottomNavItems.any { it.screen.route == route }
    } ?: false

    val isUserAuthorized = currentUser != null || isGuest
    val startRoute = if (isUserAuthorized) Screen.Course.route else Screen.Auth.route

    LaunchedEffect(Unit) {
        val intent = (navController.context as? android.app.Activity)?.intent
        val data = intent?.data
        if (data != null && authViewModel.authRepo.isSignInWithEmailLink(data.toString())) {
            val email = data.getQueryParameter("email") ?: ""
            if (email.isNotBlank()) {
                authViewModel.handleSignInLink(data.toString(), email) {
                    navController.navigate(Screen.Phrasebook.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                GilgitLingoBottomBar(
                    navController = navController,
                    currentDestination = currentDestination
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(200)) + slideInHorizontally { it / 4 }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(200)) + slideOutHorizontally { -it / 4 }
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(200)) + slideInHorizontally { -it / 4 }
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(200)) + slideOutHorizontally { it / 4 }
            }
        ) {
            // Auth Screen
            composable(Screen.Auth.route) {
                AuthScreen(
                    viewModel = authViewModel,
                    onAuthSuccess = {
                        navController.navigate(Screen.Course.route) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    }
                )
            }

            // Tab 1: Phrasebook
            composable(Screen.Phrasebook.route) {
                PhrasebookScreen(
                    viewModel = phrasebookViewModel,
                    onNavigateToCourse = {
                        navController.navigate(Screen.Course.route)
                    },
                    onNavigateToContribute = {
                        navController.navigate(Screen.Contribute.route)
                    }
                )
            }

            // Tab 2: Course
            composable(Screen.Course.route) {
                CourseScreen(
                    onStartLesson = { node ->
                        navController.navigate(Screen.Lesson.createRoute(node))
                    },
                    onNavigateToContribute = { lang ->
                        contributeViewModel.setLanguage(lang)
                        navController.navigate(Screen.Contribute.route)
                    },
                    viewModel = courseViewModel
                )
            }

            // Tab 3: Contribute
            composable(Screen.Contribute.route) {
                ContributeScreen(
                    viewModel = contributeViewModel,
                    onNavigateToAuth = {
                        navController.navigate(Screen.Auth.route)
                    }
                )
            }

            // Tab 4: Profile
            composable(Screen.Profile.route) {
                ProfileScreen(
                    viewModel = profileViewModel,
                    onNavigateToAuth = {
                        navController.navigate(Screen.Auth.route)
                    },
                    onNavigateToAdminReview = {
                        navController.navigate(Screen.AdminReview.route)
                    }
                )
            }

            // Gated: Admin Review
            composable(Screen.AdminReview.route) {
                AdminReviewScreen(
                    viewModel = adminReviewViewModel,
                    onBack = { navController.navigateUp() }
                )
            }
            
            // Sub-screens
            composable(Screen.Translator.route) {
                TranslatorScreen(
                    onNavigateToVoice = { navController.navigate(Screen.Voice.route) },
                    viewModel = translatorViewModel
                )
            }
            
            composable(Screen.Voice.route) {
                VoiceAssistantScreen(
                    viewModel = voiceViewModel,
                    onBack = { navController.navigateUp() }
                )
            }

            composable(
                Screen.Lesson.route,
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("category") { type = NavType.StringType },
                    navArgument("icon") { type = NavType.StringType },
                    navArgument("status") { type = NavType.StringType },
                    navArgument("offset") { type = NavType.FloatType }
                )
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: ""
                val title = backStackEntry.arguments?.getString("title") ?: ""
                val category = backStackEntry.arguments?.getString("category") ?: ""
                val icon = backStackEntry.arguments?.getString("icon") ?: ""
                val statusStr = backStackEntry.arguments?.getString("status") ?: "LOCKED"
                val offset = backStackEntry.arguments?.getFloat("offset") ?: 0f
                
                val status = try { NodeStatus.valueOf(statusStr) } catch(_: Exception) { NodeStatus.LOCKED }

                val lessonNode = LessonNode(
                    id = id,
                    title = title,
                    category = category,
                    icon = icon,
                    status = status,
                    horizontalOffset = offset
                )

                LessonScreen(
                    lessonNode = lessonNode,
                    onBackToPath = { navController.navigateUp() },
                    viewModel = courseViewModel
                )
            }
        }
    }
}

@Composable
fun GilgitLingoBottomBar(
    navController: androidx.navigation.NavHostController,
    currentDestination: androidx.navigation.NavDestination?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomNavItems.forEach { item ->
                val isSelected = currentDestination?.hierarchy?.any {
                    it.route == item.screen.route
                } == true

                val icon = if (isSelected) item.selectedIcon else item.unselectedIcon
                val contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            navController.navigate(item.screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor
                    )
                }
            }
        }
    }
}

val bottomNavItems = listOf(
    BottomNavItem(Screen.Course, Icons.Filled.School, Icons.Outlined.School, "Learn"),
    BottomNavItem(Screen.Phrasebook, Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "Helpbook"),
    BottomNavItem(Screen.Translator, Icons.Filled.Translate, Icons.Outlined.Translate, "Translate"),
    BottomNavItem(Screen.Contribute, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "Contribute"),
    BottomNavItem(Screen.Profile, Icons.Filled.Person, Icons.Outlined.Person, "Profile"),
)

sealed class Screen(val route: String) {
    object Auth : Screen("auth")
    object Course : Screen("course")
    object Phrasebook : Screen("phrasebook")
    object Translator : Screen("translator")
    object Voice : Screen("voice")
    object Contribute : Screen("contribute")
    object Profile : Screen("profile")
    object AdminReview : Screen("admin_review")
    object Lesson : Screen("lesson/{id}/{title}/{category}/{icon}/{status}/{offset}") {
        fun createRoute(node: LessonNode) =
            "lesson/${node.id}/${node.title}/${node.category}/${node.icon}/${node.status.name}/${node.horizontalOffset}"
    }
}

data class BottomNavItem(
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String
)
