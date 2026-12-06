package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AlertRedBox
import com.example.ui.theme.CoinGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MatrixNeon
import java.util.Locale

@Composable
fun MessagePopupCard(
    collectedCoins: Int,
    totalCoins: Int,
    secondsRemaining: Int,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = (collectedCoins.toFloat() / totalCoins.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "coin_progress"
    )

    val mins = (secondsRemaining / 60).coerceAtLeast(0)
    val secs = (secondsRemaining % 60).coerceAtLeast(0)
    val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)

    BoxWithConstraints(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(4.dp))
            .aspectRatio(358f / 225f)
            .testTag("message_popup_card")
    ) {
        val cardWidth = maxWidth
        val cardHeight = maxHeight

        Image(
            painter = painterResource(id = R.drawable.message_popup),
            contentDescription = stringResource(id = R.string.cd_message_popup),
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // Cover the "1" inside the bottom-left black box with "0/50" and the filling bar
        Box(
            modifier = Modifier
                .offset(x = cardWidth * 0.135f, y = cardHeight * 0.782f)
                .size(width = cardWidth * 0.168f, height = cardHeight * 0.158f)
                .background(Color.Black)
                .padding(horizontal = 2.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = "$collectedCoins/$totalCoins",
                    color = CoinGold,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.testTag("coin_counter_text")
                )
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth(0.92f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF2B2B2B))
                        .border(0.5.dp, Color(0xFF555555), RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(CoinGold, MatrixNeon)
                                )
                            )
                    )
                }
            }
        }

        // Cover the "00:30" inside the bottom-right red box with the 1-minute countdown
        Box(
            modifier = Modifier
                .offset(x = cardWidth * 0.612f, y = cardHeight * 0.806f)
                .size(width = cardWidth * 0.348f, height = cardHeight * 0.128f)
                .background(AlertRedBox),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formattedTime,
                color = Color(0xFF120202),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.testTag("countdown_timer_text")
            )
        }
    }
}
