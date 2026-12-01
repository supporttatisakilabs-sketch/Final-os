package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SystemTelemetry
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PcBootSplashScreen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("pc_boot_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Win11StartLogo(modifier = Modifier.size(72.dp))
            CircularProgressIndicator(
                color = CyanAccent,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "DeskDroid OS • Windows 11 Pro",
                style = MaterialTheme.typography.titleSmall,
                color = CoolGray
            )
        }
    }
}

@Composable
fun Win11SignInScreen(
    userName: String,
    wallpaperVariant: Int,
    telemetry: SystemTelemetry,
    requiredPin: String = "",
    onSignIn: () -> Unit,
    onRestart: () -> Unit,
    onShutdown: () -> Unit
) {
    var timeStr by remember { mutableStateOf("12:00") }
    var dateStr by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            timeStr = timeFmt.format(now)
            dateStr = dateFmt.format(now)
            delay(5000L)
        }
    }

    fun attemptSignIn() {
        if (requiredPin.isEmpty() || enteredPin == requiredPin) {
            pinError = false
            onSignIn()
        } else {
            pinError = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("win11_signin_screen")
    ) {
        DesktopWallpaper(variant = wallpaperVariant)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x660A0A0A))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
            ) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 56.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = IceWhite
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite.copy(alpha = 0.88f)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0x44202020))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = userName,
                        tint = IceWhite,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Text(
                    text = userName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = IceWhite
                )

                if (requiredPin.isNotEmpty()) {
                    Win11TextBox(
                        value = enteredPin,
                        onValueChange = {
                            enteredPin = it
                            pinError = false
                        },
                        placeholder = "Windows Hello PIN",
                        isPassword = true,
                        isError = pinError,
                        errorText = if (pinError) "The PIN is incorrect. Try again." else null,
                        onSubmit = { attemptSignIn() },
                        testTag = "win11_signin_pin_input",
                        modifier = Modifier.width(230.dp)
                    )
                }

                Win11FluentButton(
                    text = if (requiredPin.isNotEmpty()) "Unlock" else "Sign in",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    isPrimary = true,
                    onClick = { attemptSignIn() },
                    testTag = "win11_signin_button"
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                Icon(
                    imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = telemetry.networkLabel,
                    tint = IceWhite,
                    modifier = Modifier.size(19.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery",
                        tint = IceWhite,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhite
                    )
                }

                IconButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x662B2B2B))
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Restart", tint = IceWhite)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(ShutdownRed)
                        .clickable(onClick = onShutdown)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("signin_shutdown_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Shut Down",
                        tint = IceWhite,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Shut down", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                }
            }
        }
    }
}
