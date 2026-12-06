package com.hikmat.familytree.ui

import androidx.compose.runtime.Composable
import com.hikmat.familytree.ui.components.AppLockContent

@Composable
fun AppLockScreen(onUnlock: () -> Unit) = AppLockContent(onUnlock)
