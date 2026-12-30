package com.momentum.app.ui.screens.onboarding

import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.theme.Hue
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.getValue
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
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val color: Color,
    val title: String,
    val subtitle: String,
)

/**
 * Multi-page welcome screen shown on first launch.
 *
 * Presents three swipeable pages introducing the app's core value propositions,
 * with animated content transitions, page indicator dots, a skip button, and
 * a "Get started" button on the final page.
 *
 * @param onComplete called when the user taps "Get started" or "Skip".
 */
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = AppIcons.resolve("sun"),
                color = Hue.Sun,
                title = "One list for the day",
                subtitle = "Today gathers the day\u2019s tasks, habits and goals in one place",
            ),
            OnboardingPage(
                icon = AppIcons.resolve("target"),
                color = Hue.Berry,
                title = "Goals and habits",
                subtitle = "Goals count towards a finish line. Habits are done most days.",
            ),
            OnboardingPage(
                icon = AppIcons.resolve("check-circle"),
                color = Hue.Sky,
                title = "Tasks and notes",
                subtitle = "Write down what needs doing, and anything worth remembering",
            ),
            OnboardingPage(
                icon = AppIcons.resolve("journal"),
                color = Hue.Grape,
                title = "A few lines a day",
                subtitle = "End the day with a mood and a line or two about how it went",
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
                    style = MaterialTheme.typography.labelLarge,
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
                    val dotWidth by animateDpAsState(if (isActive) 24.dp else 8.dp, label = "dot")
                    Box(
                        modifier = Modifier
                            .size(width = dotWidth, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            ),
                    )
                }
            }

            // One button in the same place on every page, so nothing jumps on the last one
            MomentumButton(
                text = if (isLastPage) "Get started" else "Next",
                onClick = {
                    if (isLastPage) onComplete()
                    else coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier.padding(horizontal = Spacing.screen),
            )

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
        IconBadge(
            icon = page.icon,
            color = page.color,
            size = 120.dp,
            modifier = Modifier.graphicsLayer {
                alpha = iconAlpha.value
                scaleX = iconScale.value
                scaleY = iconScale.value
            },
        )

        Spacer(modifier = Modifier.height(Spacing.xxxl))

        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.graphicsLayer { alpha = titleAlpha.value },
        )

        Spacer(modifier = Modifier.height(Spacing.md))

        Text(
            text = page.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            // Always two lines tall, whatever the text, so the icon and title sit in the same
            // place on every page instead of shifting with the length of the sentence.
            minLines = 2,
            maxLines = 2,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = Spacing.screen)
                .graphicsLayer { alpha = subtitleAlpha.value },
        )
    }
}
