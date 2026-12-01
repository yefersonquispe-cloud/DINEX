package com.example.dinex

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal actual fun Modifier.dinexBottomBarInsets(): Modifier =
    navigationBarsPadding().padding(bottom = 6.dp)

@Composable
internal actual fun Modifier.dinexFloatingControlInsets(bottom: Dp): Modifier =
    padding(bottom = bottom).navigationBarsPadding()

@Composable
internal actual fun Modifier.dinexImePadding(): Modifier = this

@Composable
internal actual fun Modifier.dinexFullScreenDialogInsets(): Modifier = this
