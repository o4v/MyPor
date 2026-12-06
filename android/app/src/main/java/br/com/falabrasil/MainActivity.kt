package br.com.falabrasil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import br.com.falabrasil.audio.Speaker
import br.com.falabrasil.data.Content
import br.com.falabrasil.data.Progress
import br.com.falabrasil.data.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Before the first frame, so no screen can render a raw dictionary key.
        Strings.init(this)
        setContent { FalaBrasilTheme { AppRoot() } }
    }
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFF35C07E),
    onPrimary = Color(0xFF04241A),
    secondary = Color(0xFFF7C948),
    onSecondary = Color(0xFF2A1F00),
    background = Color(0xFF0E1216),
    onBackground = Color(0xFFE7EDF3),
    surface = Color(0xFF161C22),
    onSurface = Color(0xFFE7EDF3),
    surfaceVariant = Color(0xFF20303A),
    onSurfaceVariant = Color(0xFFB6C4CE),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF12734A),
    secondary = Color(0xFF8A6100),
    background = Color(0xFFF7F9FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE6EEF3),
    onSurfaceVariant = Color(0xFF41525C),
)

@Composable
fun FalaBrasilTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

sealed class Screen {
    data object Home : Screen()
    data object CourseMap : Screen()
    data class StageView(val stageId: Int) : Screen()
    data class LessonView(val stageId: Int, val lessonId: String) : Screen()
    data object Review : Screen()
    data object Lab : Screen()
    data object Library : Screen()
    data class AssignmentView(val id: String) : Screen()
    data object ProgressView : Screen()
    data object Settings : Screen()
}

/** Labels are dictionary keys so the tab bar follows the interface language. */
private data class TabSpec(val labelKey: String, val icon: ImageVector, val screen: Screen)

private val Tabs = listOf(
    TabSpec("nav.home", Icons.Filled.Home, Screen.Home),
    TabSpec("nav.course", Icons.Filled.Menu, Screen.CourseMap),
    TabSpec("nav.review", Icons.Filled.Refresh, Screen.Review),
    TabSpec("nav.sounds", Icons.Filled.PlayArrow, Screen.Lab),
    TabSpec("nav.extra", Icons.Filled.Star, Screen.Library),
)

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val progress = remember { Progress(context) }
    val speaker = remember { Speaker(context) }

    DisposableEffect(Unit) {
        onDispose { speaker.shutdown() }
    }

    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            Content.load(context)
            Content.preloadStages(context)
        }
        loaded = true
    }

    var stack by remember { mutableStateOf(listOf<Screen>(Screen.Home)) }
    fun push(screen: Screen) { stack = stack + screen }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun root(screen: Screen) { stack = listOf(screen) }

    val current = stack.last()

    Scaffold(
        bottomBar = {
            if (stack.size == 1) {
                NavigationBar {
                    Tabs.forEach { tab ->
                        val label = Strings.s(tab.labelKey)
                        NavigationBarItem(
                            selected = current == tab.screen,
                            onClick = { root(tab.screen) },
                            icon = { Icon(tab.icon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        if (!loaded) {
            LoadingScreen(modifier)
        } else {
            when (current) {
                Screen.Home -> HomeScreen(modifier, progress, speaker, onOpen = { push(it) })
                Screen.CourseMap -> CourseMapScreen(modifier, progress, onOpenStage = { push(Screen.StageView(it)) })
                is Screen.StageView -> StageScreen(
                    modifier = modifier,
                    stageId = current.stageId,
                    progress = progress,
                    onBack = { pop() },
                    onOpenLesson = { push(Screen.LessonView(current.stageId, it)) },
                )
                is Screen.LessonView -> LessonScreen(
                    modifier = modifier,
                    stageId = current.stageId,
                    lessonId = current.lessonId,
                    progress = progress,
                    speaker = speaker,
                    onBack = { pop() },
                )
                Screen.Review -> ReviewScreen(modifier, progress, speaker)
                Screen.Lab -> LabScreen(modifier, speaker)
                Screen.Library -> LibraryScreen(modifier, speaker)
                is Screen.AssignmentView -> AssignmentScreen(
                    modifier = modifier,
                    assignmentId = current.id,
                    progress = progress,
                    speaker = speaker,
                    onBack = { pop() },
                    onOpenLibrary = { push(Screen.Library) },
                )
                Screen.ProgressView -> ProgressScreen(
                    modifier = modifier,
                    progress = progress,
                    speaker = speaker,
                    onBack = { pop() },
                    onOpenSettings = { push(Screen.Settings) },
                )
                Screen.Settings -> SettingsScreen(modifier, progress, speaker, onBack = { pop() })
            }
        }
    }
}

