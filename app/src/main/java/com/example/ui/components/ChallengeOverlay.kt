package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CoinGold
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val TOTAL_COINS = 50
private const val CHALLENGE_DURATION_SECONDS = 60
private const val MATRIX_DURATION_SECONDS = 10

private data class CoinNode(
    val id: Int,
    val xFraction: Float,
    val yFraction: Float
)

private enum class ChallengeStage {
    COIN_HUNT,
    MATRIX_RAIN
}

@Composable
fun ChallengeOverlay(
    onReturnToNormal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnReturn by rememberUpdatedState(onReturnToNormal)
    val haptics = LocalHapticFeedback.current

    var stage by remember { mutableStateOf(ChallengeStage.COIN_HUNT) }
    var secondsRemaining by remember { mutableIntStateOf(CHALLENGE_DURATION_SECONDS) }
    var collectedCoins by remember { mutableIntStateOf(0) }
    val activeCoins = remember { mutableStateListOf<CoinNode>() }

    // Spawn 50 coins progressively across the screen
    LaunchedEffect(Unit) {
        val rng = Random(System.currentTimeMillis())
        for (i in 1..TOTAL_COINS) {
            if (stage != ChallengeStage.COIN_HUNT) break
            // Distribute coins in the safe playfield below the message popup
            val xFrac = 0.06f + rng.nextFloat() * 0.80f
            val yFrac = 0.38f + rng.nextFloat() * 0.50f
            activeCoins.add(CoinNode(id = i, xFraction = xFrac, yFraction = yFrac))
            val delayMs = if (i <= 4) 180L else 680L
            delay(delayMs)
        }
    }

    // 1-minute countdown timer
    LaunchedEffect(stage) {
        if (stage == ChallengeStage.COIN_HUNT) {
            while (secondsRemaining > 0 && collectedCoins < TOTAL_COINS) {
                delay(1000L)
                secondsRemaining -= 1
            }
            if (collectedCoins < TOTAL_COINS && secondsRemaining <= 0) {
                activeCoins.clear()
                stage = ChallengeStage.MATRIX_RAIN
            }
        } else if (stage == ChallengeStage.MATRIX_RAIN) {
            delay(MATRIX_DURATION_SECONDS * 1000L)
            currentOnReturn()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "coin_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coin_scale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = stage == ChallengeStage.COIN_HUNT,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val screenW = maxWidth
                val screenH = maxHeight

                // Floating Message.png sized like a compact message popup
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 24.dp, start = 16.dp, end = 16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    MessagePopupCard(
                        collectedCoins = collectedCoins,
                        totalCoins = TOTAL_COINS,
                        secondsRemaining = secondsRemaining,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 360.dp)
                    )
                }

                // Spawning collectible coin emojis
                activeCoins.forEach { coin ->
                    Box(
                        modifier = Modifier
                            .offset(
                                x = screenW * coin.xFraction,
                                y = screenH * coin.yFraction
                            )
                            .size(56.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        CoinGold.copy(alpha = 0.42f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .semantics {
                                contentDescription = "Moneda ${coin.id}"
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, color = CoinGold),
                                role = Role.Button
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (activeCoins.remove(coin)) {
                                    collectedCoins += 1
                                    if (collectedCoins >= TOTAL_COINS) {
                                        activeCoins.clear()
                                        currentOnReturn()
                                    }
                                }
                            }
                            .testTag("coin_emoji_${coin.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "\uD83E\uDE99",
                            fontSize = 34.sp
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = stage == ChallengeStage.MATRIX_RAIN,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 1.04f),
            exit = fadeOut(tween(300)) + scaleOut()
        ) {
            MatrixRainScreen(modifier = Modifier.fillMaxSize())
        }
    }
}
