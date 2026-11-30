package com.wattch.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// Delete this file if the project does not include ui-tooling-preview.

@Composable
private fun NavBarPreviewContent(selected: Screen) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(Color(0xFFF6F8F6))
    ) {
        PillNavBar(
            tabs = Screen.bottomTabs,
            isSelected = { it == selected },
            onSelect = {},
            reduceMotion = true,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Preview(name = "Light - Home", showBackground = true)
@Composable
private fun PillNavBarLightHome() = NavBarPreviewContent(selected = Screen.Dashboard)

@Preview(name = "Light - centre", showBackground = true)
@Composable
private fun PillNavBarLightCentre() = NavBarPreviewContent(selected = Screen.Appliances)