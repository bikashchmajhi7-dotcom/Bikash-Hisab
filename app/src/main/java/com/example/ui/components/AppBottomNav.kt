package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.util.AppStrings

@Composable
fun AppBottomNav(
    currentTab: String,
    onTabSelected: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    language: String,
    modifier: Modifier = Modifier
) {
    // Custom slim & sleek Bottom Navigation Bar
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp) // space for floating center button
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp), // Slimmer, thinner height as requested
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Dashboard
                SlimNavItem(
                    label = AppStrings.t("dashboard", language),
                    icon = Icons.Default.Dashboard,
                    isSelected = currentTab == "dashboard",
                    onClick = { onTabSelected("dashboard") },
                    testTag = "nav_dashboard",
                    modifier = Modifier.weight(1f)
                )

                // 2. Transactions
                SlimNavItem(
                    label = AppStrings.t("transactions", language),
                    icon = Icons.Default.Receipt,
                    isSelected = currentTab == "transactions",
                    onClick = { onTabSelected("transactions") },
                    testTag = "nav_transactions",
                    modifier = Modifier.weight(1f)
                )

                // Center Spacer for the floating Add Button
                Box(modifier = Modifier.weight(0.9f))

                // 3. Reports
                SlimNavItem(
                    label = AppStrings.t("reports", language),
                    icon = Icons.Default.BarChart,
                    isSelected = currentTab == "reports" || currentTab == "analytics",
                    onClick = { onTabSelected("reports") },
                    testTag = "nav_reports",
                    modifier = Modifier.weight(1f)
                )

                // 4. Settings
                SlimNavItem(
                    label = AppStrings.t("settings", language),
                    icon = Icons.Default.Settings,
                    isSelected = currentTab in listOf("settings", "budgets", "categories", "recurring"),
                    onClick = { onTabSelected("settings") },
                    testTag = "nav_settings",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Sleek Center Floating Add Button (+) positioned gently
        FloatingActionButton(
            onClick = onOpenAddExpense,
            shape = CircleShape,
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 4.dp,
                pressedElevation = 2.dp
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
                .size(46.dp) // Sleek compact 46dp FAB
                .testTag("fab_add_expense")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Expense",
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun SlimNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            tint = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
