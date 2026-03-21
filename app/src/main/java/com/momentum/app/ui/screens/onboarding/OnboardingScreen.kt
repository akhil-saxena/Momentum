package com.momentum.app.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
)

/**
 * Multi-page welcome screen shown on first launch.
 *
 * Presents three swipeable pages introducing the app's core value propositions,
 * with animated content transitions, page indicator dots, a skip button, and
 * a "Get Started" button on the final page.
 *
 * @param onComplete called when the user taps "Get Started" or "Skip".
 */
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = FeatherIcon.resolve("target"),
                title = "Track What Matters",
                subtitle = "Set goals for reading, fitness, learning \u2014 anything with measurable progress",
            ),
            OnboardingPage(
                icon = FeatherIcon.resolve("trending-up"),
                title = "Build Consistency",
                subtitle = "Log daily progress, build streaks, and watch your habits stick",
            ),
            OnboardingPage(
                icon = FeatherIcon.resolve("award"),
                title = "See Your Growth",
                subtitle = "Charts, heatmaps, and insights show how far you\u2019ve come",
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val coroutineScope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.size - 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Skip button — top-right, hidden on last page
        if (!isLastPage) {
            TextButton(
                onClick = onComplete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = Spacing.xxl, end = Spacing.lg)
                    .statusBarsPadding(),
            ) {
                Text(
                    "Skip",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(1f))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(3f),
            ) { page ->
                OnboardingPageContent(page = pages[page])
            }

            // Page indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.padding(bottom = Spacing.xxl),
            ) {
                repeat(pages.size) { index ->
                    val isActive = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (isActive) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            ),
                    )
                }
            }

            // Get Started button — last page only
            if (isLastPage) {
                Button(
                    onClick = onComplete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.xxxl)
                        .height(ComponentSize.buttonHeight)
                        .bounceOnClick(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text(
                        "Get Started",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xxxl))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage) {
    // Staggered fade-in: icon, then title, then subtitle
    val iconAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val iconScale = remember { Animatable(0.8f) }

    LaunchedEffect(Unit) {
        launch {
            iconAlpha.animateTo(1f, animationSpec = tween(MomentumMotion.ENTER_DURATION))
        }
        launch {
            iconScale.animateTo(1f, animationSpec = MomentumMotion.bounce)
        }
        delay(100)
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(MomentumMotion.ENTER_DURATION))
        }
        delay(100)
        launch {
            subtitleAlpha.animateTo(1f, animationSpec = tween(MomentumMotion.ENTER_DURATION))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = page.icon,
            contentDescription = null,
            modifier = Modifier
                .size(80.dp)
                .graphicsLayer {
                    alpha = iconAlpha.value
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                },
            tint = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(Spacing.xxxl))

        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.graphicsLayer { alpha = titleAlpha.value },
        )

        Spacer(modifier = Modifier.height(Spacing.lg))

        Text(
            text = page.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = Spacing.lg)
                .graphicsLayer { alpha = subtitleAlpha.value },
        )
    }
}
