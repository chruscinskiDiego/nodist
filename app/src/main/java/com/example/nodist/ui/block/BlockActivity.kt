package com.example.nodist.ui.block

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.nodist.domain.model.BlockReason
import com.example.nodist.ui.theme.NodistTheme

data class BlockScreenArgs(
    val packageName: String,
    val appName: String,
    val reason: BlockReason,
    val dailyLimitMinutes: Int?,
    val blockedUntilMinuteOfDay: Int?
)

class BlockActivity : ComponentActivity() {

    private val argsState = mutableStateOf<BlockScreenArgs?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        disableTransitionAnimation()

        argsState.value = parseArgs(intent)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    navigateToHome()
                }
            }
        )

        setContent {
            NodistTheme {
                BlockScreen(
                    args = argsState.value,
                    onReturnHome = { navigateToHome() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        argsState.value = parseArgs(intent)
    }

    private fun navigateToHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(homeIntent)
        finish()
        disableTransitionAnimation()
    }

    private fun disableTransitionAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun parseArgs(intent: Intent?): BlockScreenArgs? {
        if (intent == null) return null
        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: return null
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: packageName
        val reasonName = intent.getStringExtra(EXTRA_REASON) ?: BlockReason.DAILY_LIMIT.name
        val reason = runCatching { BlockReason.valueOf(reasonName) }
            .getOrDefault(BlockReason.DAILY_LIMIT)
        val dailyLimit = intent.getIntExtra(EXTRA_DAILY_LIMIT_MINUTES, -1).takeIf { it > 0 }
        val blockedUntil = intent.getIntExtra(EXTRA_BLOCKED_UNTIL_MINUTE, -1).takeIf { it >= 0 }
        return BlockScreenArgs(
            packageName = packageName,
            appName = appName,
            reason = reason,
            dailyLimitMinutes = dailyLimit,
            blockedUntilMinuteOfDay = blockedUntil
        )
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_DAILY_LIMIT_MINUTES = "extra_daily_limit_minutes"
        const val EXTRA_BLOCKED_UNTIL_MINUTE = "extra_blocked_until_minute"

        fun createIntent(context: Context, args: BlockScreenArgs): Intent =
            Intent(context, BlockActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
                putExtra(EXTRA_PACKAGE_NAME, args.packageName)
                putExtra(EXTRA_APP_NAME, args.appName)
                putExtra(EXTRA_REASON, args.reason.name)
                putExtra(EXTRA_DAILY_LIMIT_MINUTES, args.dailyLimitMinutes ?: -1)
                putExtra(EXTRA_BLOCKED_UNTIL_MINUTE, args.blockedUntilMinuteOfDay ?: -1)
            }
    }
}
