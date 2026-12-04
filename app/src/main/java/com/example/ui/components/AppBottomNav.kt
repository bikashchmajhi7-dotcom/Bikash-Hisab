package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.Slate400

@Composable
fun AppBottomNav(
    currentTab: String,
    onTabSelected: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val navBg = if (isDarkMode) DarkBackground else MaterialTheme.colorScheme.surface
    val navBorder = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val inactiveTint = if (isDarkMode) Slate400 else Color(0xFF64748B)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(navBg)
            .navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            color = navBg,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top border line only: no bottom line, no left line, no right line
                androidx.compose.material3.HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = navBorder
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                // 1. Dashboard
                BottomNavItem(
                    label = "Dashboard",
                    icon = Icons.Default.Dashboard,
                    isSelected = currentTab == "dashboard",
                    inactiveTint = inactiveTint,
                    onClick = { onTabSelected("dashboard") },
                    testTag = "nav_dashboard",
                    modifier = Modifier.weight(1f)
                )

                // 2. Transactions
                BottomNavItem(
                    label = "Transactions",
                    icon = Icons.Default.Receipt,
                    isSelected = currentTab == "transactions",
                    inactiveTint = inactiveTint,
                    onClick = { onTabSelected("transactions") },
                    testTag = "nav_transactions",
                    modifier = Modifier.weight(1f)
                )

                // Center FAB space
                Spacer(modifier = Modifier.weight(1.1f))

                // 3. Reports
                BottomNavItem(
                    label = "Reports",
                    icon = Icons.Default.Assessment,
                    isSelected = currentTab == "reports" || currentTab == "analytics",
                    inactiveTint = inactiveTint,
                    onClick = { onTabSelected("reports") },
                    testTag = "nav_reports",
                    modifier = Modifier.weight(1f)
                )

                // 4. Settings
                BottomNavItem(
                    label = "Settings",
                    icon = Icons.Default.Settings,
                    isSelected = currentTab == "settings",
                    inactiveTint = inactiveTint,
                    onClick = { onTabSelected("settings") },
                    testTag = "nav_settings",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

        // Center Floating Add Button with "+Add" label below
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-11).dp)
        ) {
            FloatingActionButton(
                onClick = onOpenAddExpense,
                shape = CircleShape,
                containerColor = MintPrimary,
                contentColor = Color(0xFF062322),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 5.dp),
                modifier = Modifier
                    .size(42.dp)
                    .testTag("fab_add_expense")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Expense",
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "+Add",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = MintPrimary
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    inactiveTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(19.dp),
            tint = if (isSelected) MintPrimary else inactiveTint
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MintPrimary else inactiveTint,
            maxLines = 1
        )
    }
}
