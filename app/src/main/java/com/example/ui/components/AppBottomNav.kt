package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    Box(modifier = modifier) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            // 1. Dashboard
            NavigationBarItem(
                selected = currentTab == "dashboard",
                onClick = { onTabSelected("dashboard") },
                icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                label = {
                    Text(
                        text = AppStrings.t("dashboard", language),
                        fontSize = 11.sp,
                        fontWeight = if (currentTab == "dashboard") FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldPrimary,
                    selectedTextColor = EmeraldPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("nav_dashboard")
            )

            // 2. Transactions
            NavigationBarItem(
                selected = currentTab == "transactions",
                onClick = { onTabSelected("transactions") },
                icon = { Icon(Icons.Default.Receipt, contentDescription = "Transactions") },
                label = {
                    Text(
                        text = AppStrings.t("transactions", language),
                        fontSize = 11.sp,
                        fontWeight = if (currentTab == "transactions") FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldPrimary,
                    selectedTextColor = EmeraldPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("nav_transactions")
            )

            // Center Spacer for FAB
            NavigationBarItem(
                selected = false,
                onClick = onOpenAddExpense,
                icon = { Box(modifier = Modifier.size(24.dp)) },
                label = { Text("", fontSize = 11.sp) },
                enabled = false
            )

            // 3. Analytics & Reports
            NavigationBarItem(
                selected = currentTab == "analytics" || currentTab == "reports",
                onClick = { onTabSelected("reports") },
                icon = { Icon(Icons.Default.BarChart, contentDescription = "Reports") },
                label = {
                    Text(
                        text = AppStrings.t("reports", language),
                        fontSize = 11.sp,
                        fontWeight = if (currentTab == "analytics" || currentTab == "reports") FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldPrimary,
                    selectedTextColor = EmeraldPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("nav_reports")
            )

            // 4. Budgets / Settings Menu
            NavigationBarItem(
                selected = currentTab in listOf("budgets", "categories", "recurring", "settings"),
                onClick = { onTabSelected("settings") },
                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                label = {
                    Text(
                        text = AppStrings.t("settings", language),
                        fontSize = 11.sp,
                        fontWeight = if (currentTab in listOf("budgets", "categories", "recurring", "settings")) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldPrimary,
                    selectedTextColor = EmeraldPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("nav_settings")
            )
        }

        // Center Elevated Floating Action Button (+)
        FloatingActionButton(
            onClick = onOpenAddExpense,
            shape = CircleShape,
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(56.dp)
                .testTag("fab_add_expense")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Expense",
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
