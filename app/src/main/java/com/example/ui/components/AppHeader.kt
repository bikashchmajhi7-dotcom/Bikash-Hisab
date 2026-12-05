package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.DarkCardBg
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.Slate400

@Composable
fun AppHeader(
    title: String,
    isDarkMode: Boolean,
    unreadNotificationCount: Int = 0,
    onNotificationClick: () -> Unit = {},
    userPhotoUrl: String? = null,
    userDisplayName: String? = null,
    isTitleEditable: Boolean = false,
    onTitleEdited: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val titleColor = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onBackground
    val bellTint = if (isDarkMode) Slate400 else Color(0xFF475569)

    var showEditTitleDialog by remember { mutableStateOf(false) }
    var draftTitle by remember(title) { mutableStateOf(title) }

    val headerShape = RoundedCornerShape(
        topStart = 0.dp,
        topEnd = 0.dp,
        bottomStart = 20.dp,
        bottomEnd = 20.dp
    )

    val baseGlassBrush = if (isDarkMode) {
        Brush.verticalGradient(
            listOf(
                Color(0xF008101D),
                Color(0xE40B1525),
                Color(0xD6101D32)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xF5FFFFFF),
                Color(0xEAEFF4F9),
                Color(0xDEF8FAFC)
            )
        )
    }

    // Full-bleed frosted glass header touching top, left, and right edges (lighting effects disabled)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = headerShape,
                ambientColor = if (isDarkMode) Color(0x40000000) else Color(0x220F172A),
                spotColor = if (isDarkMode) Color(0x33000000) else Color(0x1A0F172A)
            )
            .clip(headerShape)
            .background(baseGlassBrush)
    ) {
        // Subtle static hairline border hugging the rounded bottom corners
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cornerRadius = 20.dp.toPx()
            val rimY = h - 0.75.dp.toPx()
            val bottomRimPath = Path().apply {
                moveTo(0f, h - cornerRadius)
                quadraticTo(0f, rimY, cornerRadius, rimY)
                lineTo(w - cornerRadius, rimY)
                quadraticTo(w, rimY, w, h - cornerRadius)
            }
            drawPath(
                path = bottomRimPath,
                color = if (isDarkMode) Color.White.copy(alpha = 0.09f) else Color(0xFFCBD5E1).copy(alpha = 0.75f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 0.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Gmail profile photo when signed in, otherwise original green ₹ badge + Editable Screen Title
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!userPhotoUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MintPrimary)
                            .border(1.5.dp, MintPrimary, CircleShape)
                            .testTag("header_user_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "₹",
                            color = Color(0xFF062322),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp
                        )
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = userDisplayName ?: "Gmail Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintPrimary)
                            .testTag("header_brand_icon"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "₹",
                            color = Color(0xFF062322),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp
                        )
                    }
                }

                val canEdit = isTitleEditable && onTitleEdited != null
                val titleInteraction = remember { MutableInteractionSource() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (canEdit) {
                                Modifier
                                    .clickable(
                                        interactionSource = titleInteraction,
                                        indication = ripple(bounded = true, color = MintPrimary)
                                    ) {
                                        draftTitle = title
                                        showEditTitleDialog = true
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("header_title_edit_btn")
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (canEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit title",
                            tint = titleColor.copy(alpha = 0.50f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Right: Circular Liquid-Glass Notification Bell
            val bellInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (isDarkMode) {
                                listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color(0xFF131D30).copy(alpha = 0.85f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color(0xFFE2E8F0).copy(alpha = 0.55f)
                                )
                            }
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDarkMode) 0.22f else 0.75f),
                                MintPrimary.copy(alpha = if (unreadNotificationCount > 0) 0.35f else 0.16f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = bellInteraction,
                        indication = ripple(bounded = true, color = MintPrimary),
                        onClick = onNotificationClick
                    )
                    .testTag("header_notifications_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = if (unreadNotificationCount > 0) MintPrimary else bellTint,
                        modifier = Modifier.size(19.dp)
                    )
                    if (unreadNotificationCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(RoseExpense)
                        )
                    }
                }
            }
        }
    }

    if (showEditTitleDialog && onTitleEdited != null) {
        val dialogBg = if (isDarkMode) DarkCardBg else Color.White
        val dialogText = if (isDarkMode) Color.White else Color(0xFF0F172A)
        val dialogSubtext = if (isDarkMode) Slate400 else Color(0xFF64748B)
        val borderStroke = if (isDarkMode) DarkCardBorder else Color(0xFFCBD5E1)

        val saveTitle: () -> Unit = {
            val cleaned = draftTitle.trim().take(30)
            onTitleEdited(cleaned.ifBlank { "Bikash Hisab" })
            showEditTitleDialog = false
        }

        AlertDialog(
            onDismissRequest = { showEditTitleDialog = false },
            containerColor = dialogBg,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.testTag("edit_header_title_dialog"),
            title = {
                Text(
                    text = "নাম পরিবর্তন করুন",
                    fontWeight = FontWeight.Bold,
                    color = dialogText,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "উপরের বারে যে নামটি দেখাতে চান তা লিখুন:",
                        fontSize = 13.sp,
                        color = dialogSubtext
                    )
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { if (it.length <= 30) draftTitle = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Bikash Hisab",
                                color = dialogSubtext.copy(alpha = 0.7f)
                            )
                        },
                        trailingIcon = {
                            if (draftTitle.isNotEmpty()) {
                                IconButton(onClick = { draftTitle = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = dialogSubtext,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { saveTitle() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MintPrimary,
                            unfocusedBorderColor = borderStroke,
                            focusedTextColor = dialogText,
                            unfocusedTextColor = dialogText,
                            cursorColor = MintPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("header_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = saveTitle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintPrimary,
                        contentColor = Color(0xFF062322)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("save_header_title_btn")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (title != "Bikash Hisab") {
                        TextButton(
                            onClick = {
                                onTitleEdited("Bikash Hisab")
                                showEditTitleDialog = false
                            }
                        ) {
                            Text("Reset", color = dialogSubtext)
                        }
                    }
                    TextButton(onClick = { showEditTitleDialog = false }) {
                        Text("Cancel", color = dialogSubtext)
                    }
                }
            }
        )
    }
}
