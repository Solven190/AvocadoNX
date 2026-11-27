package org.kenjinx.android.views

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.navigation.NavHostController
import androidx.preference.PreferenceManager
import kotlinx.coroutines.launch
import org.kenjinx.android.R
import org.kenjinx.android.ui.theme.glassPanel

private const val FIRST_RUN_KEY = "first_run_completed"
private const val PAGE_COUNT = 3

// First-run flag (default SharedPreferences, same store as the settings)
fun isFirstRunCompleted(context: Context): Boolean =
    PreferenceManager.getDefaultSharedPreferences(context).getBoolean(FIRST_RUN_KEY, false)

fun markFirstRunCompleted(context: Context) {
    PreferenceManager.getDefaultSharedPreferences(context).edit {
        putBoolean(FIRST_RUN_KEY, true)
    }
}

private fun finishAndGoHome(navController: NavHostController, context: Context) {
    markFirstRunCompleted(context)
    navController.navigate("home") {
        popUpTo("welcome") { inclusive = true }
    }
}

class WelcomeViews {
    companion object {
        @Composable
        fun Main(navController: NavHostController) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { PAGE_COUNT })
            val isLastPage = pagerState.currentPage == PAGE_COUNT - 1

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 24.dp),
            ) {
                val isWide = maxWidth > maxHeight
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LogoBlock()
                        }
                        Column(
                            modifier = Modifier.weight(1.2f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WelcomePager(
                                pagerState = pagerState,
                                modifier = Modifier.weight(1f),
                            )
                            PageIndicator(pagerState.currentPage, PAGE_COUNT)
                            Spacer(modifier = Modifier.height(16.dp))
                            WelcomeActions(
                                isLastPage = isLastPage,
                                onPrimary = {
                                    if (isLastPage) {
                                        finishAndGoHome(navController, context)
                                    } else {
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                        }
                                    }
                                },
                                onSkip = { finishAndGoHome(navController, context) },
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(modifier = Modifier.height(24.dp))
                        LogoBlock()
                        WelcomePager(
                            pagerState = pagerState,
                            modifier = Modifier.weight(1f),
                        )
                        PageIndicator(pagerState.currentPage, PAGE_COUNT)
                        Spacer(modifier = Modifier.height(16.dp))
                        WelcomeActions(
                            isLastPage = isLastPage,
                            onPrimary = {
                                if (isLastPage) {
                                    finishAndGoHome(navController, context)
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            onSkip = { finishAndGoHome(navController, context) },
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

// Logo with entrance animation
@Composable
private fun LogoBlock() {
    val scale = remember { Animatable(0.85f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        alpha.animateTo(1f, tween(500))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Logo
        Box(
            modifier = Modifier
                .size(120.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .clip(RoundedCornerShape(28.dp))
                .background(colorResource(R.color.ic_launcher_background)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.welcome_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

// Pager with the three welcome pages
@Composable
private fun WelcomePager(
    pagerState: androidx.compose.foundation.pager.PagerState,
    modifier: Modifier = Modifier,
) {
    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxWidth(),
    ) { page ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            WelcomePage(page)
        }
    }
}

// One welcome page
@Composable
private fun WelcomePage(page: Int) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        when (page) {
            0 -> {
                Text(
                    text = stringResource(R.string.welcome_page1_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.welcome_page1_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            1 -> {
                Text(
                    text = stringResource(R.string.welcome_page2_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.welcome_page2_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FeatureRow(
                    icon = Icons.Filled.GridView,
                    title = stringResource(R.string.welcome_feature_library),
                    description = stringResource(R.string.welcome_feature_library_desc),
                )
                FeatureRow(
                    icon = Icons.Outlined.Memory,
                    title = stringResource(R.string.welcome_feature_performance),
                    description = stringResource(R.string.welcome_feature_performance_desc),
                )
                FeatureRow(
                    icon = Icons.Outlined.VideogameAsset,
                    title = stringResource(R.string.welcome_feature_controls),
                    description = stringResource(R.string.welcome_feature_controls_desc),
                )
            }
            else -> {
                Text(
                    text = stringResource(R.string.welcome_page3_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.welcome_page3_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// Feature row with glass icon tile
@Composable
private fun FeatureRow(icon: ImageVector, title: String, description: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .glassPanel(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Animated page indicator
@Composable
private fun PageIndicator(currentPage: Int, pageCount: Int) {
    val indicatorDescription = stringResource(
        R.string.welcome_page_indicator,
        currentPage + 1,
        pageCount,
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = indicatorDescription
            },
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isActive) 24.dp else 8.dp,
                label = "dot width",
            )
            val color by animateColorAsState(
                targetValue = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                label = "dot color",
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

// Primary and secondary actions
@Composable
private fun WelcomeActions(
    isLastPage: Boolean,
    onPrimary: () -> Unit,
    onSkip: () -> Unit,
) {
    Button(
        onClick = onPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Text(
            text = if (isLastPage) {
                stringResource(R.string.welcome_get_started)
            } else {
                stringResource(R.string.welcome_next)
            },
        )
    }
    TextButton(
        onClick = onSkip,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
    ) {
        Text(text = stringResource(R.string.welcome_skip))
    }
}
