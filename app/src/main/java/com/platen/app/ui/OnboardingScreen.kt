package com.platen.app.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.platen.app.ui.paper.WoodDeskBackground
import com.platen.app.ui.theme.CourierPrimeFamily
import com.platen.app.ui.theme.PlatenColors
import com.platen.app.ui.theme.SpecialEliteFamily

/**
 * Clean onboarding & system-keyboard setup guide that walks the user through enabling
 * Platen Typewriter in Android Settings and selecting it as their active keyboard.
 */
@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isEnabled by remember { mutableStateOf(isPlatenImeEnabled(context)) }
    var isSelected by remember { mutableStateOf(isPlatenImeSelected(context)) }

    // Re-check IME status whenever the user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isEnabled = isPlatenImeEnabled(context)
                isSelected = isPlatenImeSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        WoodDeskBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "PLATEN · 1930",
                color = PlatenColors.BrassBright,
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 3.sp,
            )

            Text(
                text = "Type on a mechanical keyboard in every app.",
                color = PlatenColors.PaperLight,
                fontFamily = SpecialEliteFamily,
                fontSize = 24.sp,
                lineHeight = 32.sp,
            )

            Text(
                text = "Platen works both as a dedicated distraction-free typewriter studio and as a system-wide Android keyboard for WhatsApp, Messages, Notes, and Email.",
                color = PlatenColors.KeySubLegend,
                fontFamily = CourierPrimeFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Step 1: Enable in Android Settings
            SetupStepCard(
                stepNumber = "STEP 01",
                title = "Enable Platen Typewriter",
                description = "Turn on 'Platen Typewriter' in Android's On-Screen Keyboard settings.",
                statusLabel = if (isEnabled) "ENABLED ✓" else "NOT ENABLED",
                done = isEnabled,
                buttonLabel = "OPEN KEYBOARD SETTINGS",
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                },
            )

            // Step 2: Select as active keyboard
            SetupStepCard(
                stepNumber = "STEP 02",
                title = "Switch to Platen Keyboard",
                description = "Choose 'Platen Typewriter' from Android's input method picker to replace your default phone keyboard.",
                statusLabel = if (isSelected) "ACTIVE ✓" else "TAP TO SWITCH",
                done = isSelected,
                buttonLabel = "CHOOSE KEYBOARD",
                onClick = {
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.showInputMethodPicker()
                },
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Enter writing studio button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PlatenColors.BrassBright, RoundedCornerShape(6.dp))
                    .clickable(onClick = onDone)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isEnabled && isSelected) "ENTER TYPEWRITER STUDIO" else "START WRITING NOW",
                    color = PlatenColors.EnamelDeep,
                    fontFamily = CourierPrimeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 1.4.sp,
                )
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    stepNumber: String,
    title: String,
    description: String,
    statusLabel: String,
    done: Boolean,
    buttonLabel: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xDD15110E), RoundedCornerShape(8.dp))
            .border(
                width = 1.2.dp,
                color = if (done) PlatenColors.BrassBright else PlatenColors.BrassDark,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stepNumber,
                color = PlatenColors.BrassMid,
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
            )
            Text(
                text = statusLabel,
                color = if (done) Color(0xFF9CD17B) else PlatenColors.BrassBright,
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )
        }

        Text(
            text = title,
            color = PlatenColors.PaperLight,
            fontFamily = SpecialEliteFamily,
            fontSize = 17.sp,
        )

        Text(
            text = description,
            color = PlatenColors.KeySubLegend,
            fontFamily = CourierPrimeFamily,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )

        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .fillMaxWidth()
                .background(Color(0xFF282018), RoundedCornerShape(5.dp))
                .border(1.dp, PlatenColors.BrassMid, RoundedCornerShape(5.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = buttonLabel,
                color = PlatenColors.BrassBright,
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

private fun isPlatenImeEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}

private fun isPlatenImeSelected(context: Context): Boolean {
    val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
    return current.startsWith(context.packageName)
}
