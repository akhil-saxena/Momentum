package com.momentum.app.ui.screens.onboarding

import com.momentum.app.ui.theme.checkRing
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.components.LookPreview
import com.momentum.app.ui.theme.onAccentFill
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.momentum.app.ui.theme.ThemeMode
import com.momentum.app.ui.screens.settings.ThemeFamily
import com.momentum.app.ui.components.MomentumSegmented
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.momentum.app.ui.theme.accentFill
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
 * Four swipeable pages say what the app is for, and a last one offers its two looks. Choosing
 * one changes the app at once, so the rest of the screen shows it.
 *
 * @param themeMode the theme in use, one of the values in [ThemeMode].
 * @param onThemeChange called with the theme that was picked.
 * @param onComplete called when the user taps "Get started" or "Skip".
 */
@Composable
fun OnboardingScreen(
    themeMode: String,
    onThemeChange: (String) -> Unit,
    onComplete: () -> Unit,
) {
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

    val pagerState = rememberPagerState(pageCount = { pages.size + 1 })
    val coroutineScope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.size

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
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                if (page < pages.size) Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.weight(3f)) { OnboardingPageContent(page = pages[page]) }
                }
                else ThemePage(themeMode, onThemeChange)
            }

            // Page indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.padding(bottom = Spacing.xxl),
            ) {
                repeat(pages.size + 1) { index ->
                    val isActive = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(if (isActive) 24.dp else 8.dp, label = "dot")
                    Box(
                        modifier = Modifier
                            .size(width = dotWidth, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) MaterialTheme.colorScheme.accentFill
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

/** Width over height of a look's picture: a phone, a little shorter than a real one. */
private const val PICTURE_RATIO = 0.56f

/**
 * The last page: the two looks side by side as small working-size pictures of the home screen,
 * and under them whether it is light, dark or like the phone. A tap changes the whole app.
 */
@Composable
private fun ThemePage(themeMode: String, onThemeChange: (String) -> Unit) {
    val current = ThemeFamily.entries.firstOrNull { f -> f.shades.any { it.first == themeMode } } ?: ThemeFamily.MEADOW
    val shade = current.shades.indexOfFirst { it.first == themeMode }.coerceAtLeast(0)
    val words: @Composable (TextAlign) -> Unit = { align ->
        Text(
            "Choose your look",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = align,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            "Change it any time in Settings",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = align,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val shades: @Composable () -> Unit = {
        MomentumSegmented(options = current.shades, selected = themeMode, onSelect = onThemeChange)
    }
    val looks: @Composable (Dp) -> Unit = { width ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            modifier = Modifier.selectableGroup(),
        ) {
            ThemeFamily.entries.forEach { family ->
                LookCard(
                    mode = family.shades[shade].first, name = family.label, line = family.line,
                    selected = family == current,
                    onClick = { onThemeChange(family.shades[shade].first) },
                    modifier = Modifier.width(width),
                )
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding()) {
        val high = maxHeight
        val wide = maxWidth
        // What the words, names and switch take, which grows with the phone's text size.
        val text = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val scroll = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .heightIn(min = high)
            .padding(horizontal = Spacing.screen, vertical = Spacing.md)
        if (high < 400.dp && wide > 520.dp) {
            // A phone on its side has no height for a stack, so the words go beside the pictures.
            Row(
                modifier = scroll,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xxxl, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                looks(((high - 80.dp * text) * PICTURE_RATIO).coerceIn(96.dp, 200.dp))
                Column(Modifier.widthIn(max = 300.dp)) {
                    words(TextAlign.Start)
                    Spacer(Modifier.height(Spacing.lg))
                    shades()
                }
            }
        } else {
            Column(
                modifier = scroll,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                words(TextAlign.Center)
                Spacer(Modifier.height(Spacing.xl))
                val widest = minOf((wide - Spacing.screen * 2 - Spacing.lg) / 2, 220.dp)
                // The pictures give way first on a short window; past that the page scrolls.
                val width = ((high - (150.dp + 120.dp * text)) * PICTURE_RATIO).coerceIn(minOf(104.dp, widest), widest)
                looks(width)
                Spacer(Modifier.height(Spacing.xl))
                Box(Modifier.width(width * 2 + Spacing.lg).widthIn(min = 240.dp)) { shades() }
            }
        }
    }
}

/** One look: its picture, a tick when it is the one in use, its name and a line about it. */
@Composable
private fun LookCard(
    mode: String,
    name: String,
    line: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(percent = 11)
    val size by animateFloatAsState(if (selected) 1f else 0.95f, MomentumMotion.bounce, label = "lookSize")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.selectable(
            selected = selected, role = Role.RadioButton,
            interactionSource = remember { MutableInteractionSource() }, indication = null,
            onClick = { if (!selected) { Sfx.play(SoundEvent.TOGGLE); onClick() } },
        ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(PICTURE_RATIO)
                .graphicsLayer { scaleX = size; scaleY = size },
        ) {
            Crossfade(targetState = mode, label = "lookShade") { shown ->
                LookPreview(shown, Modifier.fillMaxSize().clip(shape))
            }
            Box(
                Modifier.fillMaxSize().border(
                    if (selected) 3.dp else 1.dp, if (selected) scheme.accentFill else scheme.outline, shape,
                ),
            )
        }
        Spacer(Modifier.height(Spacing.md))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) scheme.accentFill else Color.Transparent)
                    .border(2.dp, if (selected) scheme.accentFill else scheme.checkRing, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(AppIcons.resolve("check"), null, Modifier.size(14.dp), tint = scheme.onAccentFill)
            }
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) scheme.onBackground else scheme.onSurfaceVariant,
            )
        }
        Text(
            line,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = scheme.onSurfaceVariant,
        )
    }
}
