package com.example

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.system.SystemLockController
import com.example.ui.DesktopShellScreen
import com.example.ui.components.DesktopMouseOverlayLayer
import com.example.ui.components.MouseOverlayHostFrameLayout
import com.example.ui.theme.DeskDroidTheme
import com.example.viewmodel.DeskDroidViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DeskDroidViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SystemLockController.applyImmersiveFullscreen(this)

        // Ensure Compose views inside custom container resolve Activity lifecycle/state/VM owners cleanly
        window.decorView.setViewTreeLifecycleOwner(this)
        window.decorView.setViewTreeViewModelStoreOwner(this)
        window.decorView.setViewTreeSavedStateRegistryOwner(this)

        val osTargetComposeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        }
        viewModel.mouseController.targetHostView = osTargetComposeView
        viewModel.mouseController.isSplitHostAttached = true

        osTargetComposeView.setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.orientationPreference) {
                SystemLockController.applyOrientationPreference(
                    this@MainActivity,
                    preferences.orientationPreference
                )
            }

            LaunchedEffect(preferences.strictLockOnStart) {
                if (preferences.strictLockOnStart &&
                    !viewModel.isShuttingDown.value &&
                    !viewModel.isShutdownInProgress.value &&
                    (SystemLockController.isDeviceOwner(this@MainActivity) ||
                        SystemLockController.isDefaultHomeLauncher(this@MainActivity))
                ) {
                    SystemLockController.startStrictLockTask(this@MainActivity)
                    viewModel.refreshSystemState()
                }
            }

            DeskDroidTheme(
                isDarkTheme = preferences.isDarkTheme,
                accentPreset = preferences.accentPreset
            ) {
                DesktopShellScreen(
                    viewModel = viewModel,
                    onRequestShutdownExit = { mode ->
                        SystemLockController.executeReliableShutdownExit(this@MainActivity, mode)
                    }
                )
            }
        }

        val mouseOverlayComposeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            isFocusable = false
            isFocusableInTouchMode = false
            setContent {
                val preferences by viewModel.preferences.collectAsStateWithLifecycle()
                DeskDroidTheme(
                    isDarkTheme = preferences.isDarkTheme,
                    accentPreset = preferences.accentPreset
                ) {
                    DesktopMouseOverlayLayer(
                        viewModel = viewModel,
                        targetView = osTargetComposeView
                    )
                }
            }
        }

        val mouseOverlayContainer = MouseOverlayHostFrameLayout(this, viewModel.mouseController).apply {
            addView(
                mouseOverlayComposeView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        val rootSplitContainer = object : FrameLayout(this) {
            override fun dispatchApplyWindowInsets(insets: WindowInsets): WindowInsets {
                for (i in 0 until childCount) {
                    getChildAt(i).dispatchApplyWindowInsets(WindowInsets(insets))
                }
                return insets
            }
        }.apply {
            addView(
                osTargetComposeView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            addView(
                mouseOverlayContainer,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        setContentView(rootSplitContainer)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.onActivityForegrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onActivityForegrounded()
    }

    override fun onResume() {
        super.onResume()
        SystemLockController.applyImmersiveFullscreen(this)
        if (viewModel.preferences.value.strictLockOnStart &&
            SystemLockController.isDefaultHomeLauncher(this) &&
            !SystemLockController.isInLockTaskMode(this) &&
            !viewModel.shouldSuppressAutoLock()
        ) {
            SystemLockController.startStrictLockTask(this)
        }
        viewModel.refreshSystemState()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onActivityStopped()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            SystemLockController.applyImmersiveFullscreen(this)
            viewModel.refreshSystemState()
        }
    }
}
