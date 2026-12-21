package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.Slate400
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors

private val HeaderBrandShape11 = RoundedCornerShape(11.dp)
private val HeaderTitleShape10 = RoundedCornerShape(10.dp)
private val HeaderDialogShape24 = RoundedCornerShape(24.dp)
private val HeaderFieldShape14 = RoundedCornerShape(14.dp)
private val HeaderSaveShape12 = RoundedCornerShape(12.dp)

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

    // Full-bleed Liquid Glass header with translucent sheen and prismatic bottom rim
    // Drawn and cached in an isolated GPU graphicsLayer Spacer with zero container clip overhead
    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val cornerRadius = 20.dp.toPx().coerceAtMost(minOf(w * 0.5f, h))
                    val fillPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, (h - cornerRadius).coerceAtLeast(0f))
                        quadraticTo(w, h, (w - cornerRadius).coerceAtLeast(0f), h)
                        lineTo(cornerRadius, h)
                        quadraticTo(0f, h, 0f, (h - cornerRadius).coerceAtLeast(0f))
                        close()
                    }
                    val fillBrush = if (isDarkMode) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xF206080C),
                                Color(0xE00A0E14),
                                Color(0xD6080B10)
                            ),
                            endY = h.coerceAtLeast(1f)
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFAFFFFFF),
                                Color(0xF5FFFFFF),
                                Color(0xF0F9FBFD)
                            ),
                            endY = h.coerceAtLeast(1f)
                        )
                    }
                    val rimY = h - 0.75.dp.toPx()
                    val bottomRimPath = Path().apply {
                        moveTo(0f, (h - cornerRadius).coerceAtLeast(0f))
                        quadraticTo(0f, rimY, cornerRadius, rimY)
                        lineTo((w - cornerRadius).coerceAtLeast(cornerRadius), rimY)
                        quadraticTo(w, rimY, w, (h - cornerRadius).coerceAtLeast(0f))
                    }
                    val depthColor = if (isDarkMode) Color.Black.copy(alpha = 0.30f) else Color(0x140F172A)
                    val depthStroke = Stroke(width = 3.dp.toPx())
                    val rimBrush = Brush.horizontalGradient(
                        colors = if (isDarkMode) {
                            listOf(
                                Color.White.copy(alpha = 0.22f),
                                MintPrimary.copy(alpha = 0.34f),
                                Color(0xFF38BDF8).copy(alpha = 0.20f),
                                Color.White.copy(alpha = 0.18f)
                            )
                        } else {
                            listOf(
                                Color(0xFFCBD5E1),
                                MintPrimary.copy(alpha = 0.45f),
                                Color(0xFF38BDF8).copy(alpha = 0.30f),
                                Color(0xFFCBD5E1)
                            )
                        }
                    )
                    val rimStroke = Stroke(width = 1.15.dp.toPx())
                    onDrawBehind {
                        drawPath(path = fillPath, brush = fillBrush)
                        drawPath(
                            path = bottomRimPath,
                            color = depthColor,
                            style = depthStroke
                        )
                        drawPath(
                            path = bottomRimPath,
                            brush = rimBrush,
                            style = rimStroke
                        )
                    }
                }
        )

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
                    val context = LocalContext.current
                    val avatarPx = with(LocalDensity.current) { 36.dp.roundToPx() }
                    val avatarRequest = remember(context, userPhotoUrl, avatarPx) {
                        ImageRequest.Builder(context)
                            .data(userPhotoUrl)
                            .size(avatarPx)
                            .crossfade(false)
                            .build()
                    }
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
                            model = avatarRequest,
                            contentDescription = userDisplayName ?: "Gmail Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .liquidGlassButton(
                                isDarkMode = isDarkMode,
                                shape = HeaderBrandShape11,
                                accentColor = MintPrimary
                            )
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
                val headerRipple = remember { ripple(bounded = true, color = MintPrimary) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(HeaderTitleShape10)
                        .then(
                            if (canEdit) {
                                Modifier
                                    .clickable(
                                        interactionSource = titleInteraction,
                                        indication = headerRipple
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
                }
            }

            // Right: Circular Liquid-Glass Notification Bell
            val bellInteraction = remember { MutableInteractionSource() }
            val bellRipple = remember { ripple(bounded = true, color = MintPrimary) }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = CircleShape,
                        isSelected = unreadNotificationCount > 0,
                        accentColor = MintPrimary
                    )
                    .clickable(
                        interactionSource = bellInteraction,
                        indication = bellRipple,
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
                                .background(RoseExpense, CircleShape)
                        )
                    }
                }
            }
        }
    }

    if (showEditTitleDialog && onTitleEdited != null) {
        val dialogText = if (isDarkMode) Color.White else Color(0xFF0F172A)
        val dialogSubtext = if (isDarkMode) Slate400 else Color(0xFF64748B)

        val saveTitle: () -> Unit = {
            val cleaned = draftTitle.trim().take(30)
            onTitleEdited(cleaned.ifBlank { "Bikash Hisab" })
            showEditTitleDialog = false
        }

        Dialog(onDismissRequest = { showEditTitleDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassDialog(isDarkMode = isDarkMode, shape = HeaderDialogShape24)
                    .padding(20.dp)
                    .testTag("edit_header_title_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "নাম পরিবর্তন করুন",
                    fontWeight = FontWeight.Bold,
                    color = dialogText,
                    fontSize = 18.sp
                )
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
                    colors = liquidGlassTextFieldColors(isDarkMode),
                    shape = HeaderFieldShape14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("header_title_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    Box(
                        modifier = Modifier
                            .liquidGlassButton(isDarkMode, HeaderSaveShape12, MintPrimary)
                            .clickable(onClick = saveTitle)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("save_header_title_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = Color(0xFF062322), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
