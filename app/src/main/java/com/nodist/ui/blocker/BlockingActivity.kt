package com.nodist.ui.blocker

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.nodist.domain.model.BlockReason
import com.nodist.ui.theme.NodistTheme

data class BlockScreenArgs(
    val packageName: String,
    val appName: String,
    val reason: BlockReason,
    val limitMinutes: Int?,
    val unblockMinuteOfDay: Int?
)

class BlockingActivity : ComponentActivity() {

    private val argsState = mutableStateOf<BlockScreenArgs?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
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
                BlockingScreen(
                    args = argsState.value,
                    onReturnHome = ::navigateToHome
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isVisible = true
    }

    override fun onPause() {
        isVisible = false
        super.onPause()
    }

    override fun onDestroy() {
        isVisible = false
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        argsState.value = parseArgs(intent)
    }

    private fun navigateToHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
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
        val reasonName = intent.getStringExtra(EXTRA_BLOCK_REASON) ?: BlockReason.DAILY_LIMIT.name
        val reason = runCatching { BlockReason.valueOf(reasonName) }
            .getOrDefault(BlockReason.DAILY_LIMIT)
        val limitMinutes = intent.getIntExtra(EXTRA_LIMIT_MINUTES, -1).takeIf { it > 0 }
        val unblockMinute = intent.getIntExtra(EXTRA_UNBLOCK_MINUTE, -1).takeIf { it >= 0 }
        return BlockScreenArgs(
            packageName = packageName,
            appName = appName,
            reason = reason,
            limitMinutes = limitMinutes,
            unblockMinuteOfDay = unblockMinute
        )
    }

    companion object {
        @Volatile
        var isVisible: Boolean = false
            private set

        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_BLOCK_REASON = "extra_block_reason"
        const val EXTRA_LIMIT_MINUTES = "extra_limit_minutes"
        const val EXTRA_UNBLOCK_MINUTE = "extra_unblock_minute"

        fun createIntent(context: Context, args: BlockScreenArgs): Intent =
            Intent(context, BlockingActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
                putExtra(EXTRA_PACKAGE_NAME, args.packageName)
                putExtra(EXTRA_APP_NAME, args.appName)
                putExtra(EXTRA_BLOCK_REASON, args.reason.name)
                putExtra(EXTRA_LIMIT_MINUTES, args.limitMinutes ?: -1)
                putExtra(EXTRA_UNBLOCK_MINUTE, args.unblockMinuteOfDay ?: -1)
            }
    }
}
