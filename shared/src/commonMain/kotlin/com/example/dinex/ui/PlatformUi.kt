package com.example.dinex

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Composable
internal expect fun Modifier.dinexBottomBarInsets(): Modifier

@Composable
internal expect fun Modifier.dinexFloatingControlInsets(bottom: Dp): Modifier

@Composable
internal expect fun Modifier.dinexImePadding(): Modifier

@Composable
internal expect fun Modifier.dinexFullScreenDialogInsets(): Modifier
