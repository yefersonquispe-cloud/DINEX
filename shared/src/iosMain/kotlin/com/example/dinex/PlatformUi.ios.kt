package com.example.dinex

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
private fun floatingBarBottomInset(): Dp =
    (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() - 20.dp)
        .coerceAtLeast(8.dp)

@Composable
internal actual fun Modifier.dinexBottomBarInsets(): Modifier =
    padding(bottom = floatingBarBottomInset())

@Composable
internal actual fun Modifier.dinexFloatingControlInsets(bottom: Dp): Modifier =
    padding(bottom = bottom - 6.dp + floatingBarBottomInset())

@Composable
internal actual fun Modifier.dinexImePadding(): Modifier = imePadding()

@Composable
internal actual fun Modifier.dinexFullScreenDialogInsets(): Modifier =
    statusBarsPadding().navigationBarsPadding().imePadding()
