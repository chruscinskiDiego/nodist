package com.nodist.ui.blocker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nodist.R
import com.nodist.domain.model.BlockReason
import com.nodist.ui.components.NodistIcons
import com.nodist.ui.theme.NodistBlockerBackground
import com.nodist.ui.theme.NodistNavyDeep
import com.nodist.ui.theme.NodistRedContainer
import com.nodist.ui.theme.NodistRedLock
import com.nodist.ui.theme.NodistRedText
import com.nodist.ui.theme.NodistShapes
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSpacing
import com.nodist.ui.theme.NodistTextPrimary
import com.nodist.ui.theme.NodistTheme
import com.nodist.ui.util.TimeFormatters

@Composable
fun BlockingScreen(
    args: BlockScreenArgs?,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {
        onReturnHome()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = NodistBlockerBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = NodistSpacing.lg, vertical = NodistSpacing.xl),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(NodistSpacing.md))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.nodist_logo),
                    contentDescription = stringResource(R.string.cd_nodist_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(132.dp)
                )

                Spacer(modifier = Modifier.height(NodistSpacing.lg))

                Text(
                    text = stringResource(R.string.blocker_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = NodistTextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(NodistSpacing.sm))

                Text(
                    text = args?.appName.orEmpty().ifBlank {
                        stringResource(R.string.blocker_fallback_app_name)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = NodistSilver,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = NodistShapes.medium,
                    color = NodistRedContainer,
                    border = BorderStroke(1.dp, NodistRedLock.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = NodistIcons.Lock,
                            contentDescription = null,
                            tint = NodistRedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = resolveBlockReasonText(args),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodistRedText
                        )
                    }
                }
            }

            Button(
                onClick = onReturnHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = NodistShapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NodistNavyDeep,
                    contentColor = NodistTextPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.blocker_action_home),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun resolveBlockReasonText(args: BlockScreenArgs?): String {
    if (args == null) return stringResource(R.string.blocker_title)
    return when (args.reason) {
        BlockReason.DAILY_LIMIT -> {
            val limit = args.limitMinutes
            if (limit != null) {
                stringResource(R.string.blocker_reason_daily_limit_format, limit)
            } else {
                stringResource(R.string.blocker_reason_daily_limit_generic)
            }
        }

        BlockReason.SCHEDULE -> {
            val until = args.unblockMinuteOfDay
            if (until != null) {
                stringResource(
                    R.string.blocker_reason_schedule_format,
                    TimeFormatters.formatMinuteOfDay(until)
                )
            } else {
                stringResource(R.string.blocker_reason_schedule_generic)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0D)
@Composable
private fun BlockingScreenDailyLimitPreview() {
    NodistTheme {
        BlockingScreen(
            args = BlockScreenArgs(
                packageName = "com.instagram.android",
                appName = "Instagram",
                reason = BlockReason.DAILY_LIMIT,
                limitMinutes = 30,
                unblockMinuteOfDay = null
            ),
            onReturnHome = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0D)
@Composable
private fun BlockingScreenSchedulePreview() {
    NodistTheme {
        BlockingScreen(
            args = BlockScreenArgs(
                packageName = "com.zhiliaoapp.musically",
                appName = "TikTok",
                reason = BlockReason.SCHEDULE,
                limitMinutes = null,
                unblockMinuteOfDay = 1080
            ),
            onReturnHome = {}
        )
    }
}
