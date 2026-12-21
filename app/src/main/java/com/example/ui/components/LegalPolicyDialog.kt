package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppStrings

enum class LegalDocumentTab {
    PRIVACY_POLICY,
    TERMS_AND_CONDITIONS
}

@Immutable
private data class LegalSection(
    val title: String,
    val body: String
)

private val LegalDialogShape = RoundedCornerShape(26.dp)
private val LegalCardShape = RoundedCornerShape(16.dp)
private val LegalTabShape = RoundedCornerShape(13.dp)
private val LegalIconShape = RoundedCornerShape(11.dp)
private val LegalButtonShape = RoundedCornerShape(14.dp)

private const val DEVELOPER_EMAIL = "bikashchmajhi7@gmail.com"
private const val POLICY_EFFECTIVE_DATE_EN = "21 December 2026"
private const val POLICY_EFFECTIVE_DATE_BN = "২১ ডিসেম্বর ২০২৬"
private const val POLICY_EFFECTIVE_DATE_HI = "21 दिसंबर 2026"

@Composable
fun LegalPolicyDialog(
    initialTab: LegalDocumentTab,
    currentLanguage: String,
    isDarkMode: Boolean,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val scrollState = rememberScrollState()
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentColor = if (isDarkMode) MintPrimary else Color(0xFF047857)

    val sections = remember(selectedTab, currentLanguage) {
        when (selectedTab) {
            LegalDocumentTab.PRIVACY_POLICY -> buildPrivacySections(currentLanguage)
            LegalDocumentTab.TERMS_AND_CONDITIONS -> buildTermsSections(currentLanguage)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxDialogHeight = (maxHeight * 0.88f).coerceAtLeast(360.dp)

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
                    .liquidGlassDialog(isDarkMode = isDarkMode, shape = LegalDialogShape)
                    .padding(18.dp)
                    .testTag("legal_policy_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .liquidGlassIconBox(isDarkMode, MintPrimary, LegalIconShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedTab == LegalDocumentTab.PRIVACY_POLICY) {
                                Icons.Default.PrivacyTip
                            } else {
                                Icons.Default.Description
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedTab == LegalDocumentTab.PRIVACY_POLICY) {
                                AppStrings.t("privacy_policy", currentLanguage)
                            } else {
                                AppStrings.t("terms_conditions", currentLanguage)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = AppStrings.pick(
                                currentLanguage,
                                "Bikash Hisab v${BuildConfig.VERSION_NAME} · Updated $POLICY_EFFECTIVE_DATE_EN",
                                "Bikash Hisab v${BuildConfig.VERSION_NAME} · আপডেট: $POLICY_EFFECTIVE_DATE_BN",
                                "Bikash Hisab v${BuildConfig.VERSION_NAME} · अपडेट: $POLICY_EFFECTIVE_DATE_HI"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("legal_dialog_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppStrings.pick(currentLanguage, "Close", "বন্ধ করুন", "बंद करें"),
                            tint = textSecondary
                        )
                    }
                }

                // Segmented Switcher: Privacy Policy | Terms & Conditions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isPrivacy = selectedTab == LegalDocumentTab.PRIVACY_POLICY
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(LegalTabShape)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = LegalTabShape,
                                isSelected = isPrivacy,
                                accentColor = MintPrimary
                            )
                            .clickable { selectedTab = LegalDocumentTab.PRIVACY_POLICY }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("legal_tab_privacy"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.t("privacy_policy", currentLanguage),
                            fontSize = 12.sp,
                            fontWeight = if (isPrivacy) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isPrivacy) accentColor else textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val isTerms = selectedTab == LegalDocumentTab.TERMS_AND_CONDITIONS
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(LegalTabShape)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = LegalTabShape,
                                isSelected = isTerms,
                                accentColor = MintPrimary
                            )
                            .clickable { selectedTab = LegalDocumentTab.TERMS_AND_CONDITIONS }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("legal_tab_terms"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.t("terms_conditions", currentLanguage),
                            fontSize = 12.sp,
                            fontWeight = if (isTerms) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isTerms) accentColor else textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Scrollable Policy / Terms Sections
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sections.forEach { section ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassInset(isDarkMode = isDarkMode, shape = LegalCardShape)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                            Text(
                                text = section.body,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                color = textPrimary
                            )
                        }
                    }

                    // Developer Contact Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassInset(
                                isDarkMode = isDarkMode,
                                shape = LegalCardShape,
                                accentTint = MintPrimary
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .liquidGlassIconBox(isDarkMode, MintPrimary, LegalIconShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.pick(
                                    currentLanguage,
                                    "Developer Contact",
                                    "ডেভেলপার যোগাযোগ",
                                    "डेवलपर संपर्क"
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = DEVELOPER_EMAIL,
                                fontSize = 12.sp,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Close Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .liquidGlassButton(isDarkMode, LegalButtonShape, MintPrimary)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 12.dp)
                        .testTag("legal_dialog_close_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = AppStrings.pick(
                            currentLanguage,
                            "I Understand",
                            "বুঝেছি / বন্ধ করুন",
                            "समझ गया / बंद करें"
                        ),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF062322)
                    )
                }
            }
        }
    }
}

private fun buildPrivacySections(lang: String): List<LegalSection> = when (lang) {
    "bn" -> listOf(
        LegalSection(
            title = "১. ১০০% ডিভাইস-ভিত্তিক ও ব্যক্তিগত ডাটা",
            body = "Bikash Hisab-এ আপনার সকল খরচ, বাজেট, ক্যাটাগরি, ফিক্সড বিল, নোট, সেল্ফ-অ্যাটেনডেন্স, রিসেন্টলি ডিলিটেড আইটেম এবং এআই অ্যাসিস্ট্যান্ট মেমোরি সরাসরি আপনার ডিভাইসের লোকাল স্টোরেজে (Room SQLite ও অ্যাপ প্রেফারেন্স) সংরক্ষিত থাকে। আমাদের কোনো নিজস্ব সার্ভারে আপনার ব্যক্তিগত বা আর্থিক তথ্য সংগ্রহ বা সংরক্ষণ করা হয় না।"
        ),
        LegalSection(
            title = "২. ঐচ্ছিক Google Sign-In ও Google Drive ব্যাকআপ",
            body = "গুগল সাইন-ইন সম্পূর্ণ ঐচ্ছিক। আপনি সাইন-ইন করলে শুধুমাত্র আপনার নিজের গুগল অ্যাকাউন্টের গোপন App Data ফোল্ডারে (drive.appdata স্কোপ) ব্যাকআপ ফাইল (.zip) সেভ ও রিস্টোর করা হয়। এই অ্যাপ আপনার Google Drive-এর অন্য কোনো ব্যক্তিগত ফাইল বা ফোল্ডার দেখতে বা পড়তে পারে না।"
        ),
        LegalSection(
            title = "৩. ব্যবহৃত অনুমতি (Permissions)",
            body = "• মাইক্রোফোন (RECORD_AUDIO): ভয়েস ইনপুট ব্যবহার করলে Android-এর ভয়েস রিকগনিশন ও TTS চালানোর জন্য ব্যবহৃত হয়; কোনো অডিও ডেভেলপার সার্ভারে পাঠানো হয় না।\n• ছবি নির্বাচন (Photo Picker): রসিদ বা নোটের ছবি যোগ করতে জিরো-পারমিশন Android Photo Picker ব্যবহৃত হয়।\n• নোটিফিকেশন (POST_NOTIFICATIONS): ঐচ্ছিক দৈনিক রিমাইন্ডার ও বাজেট সতর্কতার জন্য।\n• ইন্টারনেট: শুধুমাত্র আপনার অনুমতিক্রমে Google Sign-In ও Google Drive ব্যাকআপের জন্য ব্যবহৃত হয়।"
        ),
        LegalSection(
            title = "৪. তথ্য নিয়ন্ত্রণ ও স্থায়ী ডিলিট",
            body = "আপনি যেকোনো সময় অফলাইন .zip ব্যাকআপ এক্সপোর্ট করতে পারেন। ডিলিট করা আইটেম ৩০ দিন পর্যন্ত 'সম্প্রতি মুছে ফেলা' অংশে থাকে এবং চাইলে পাসওয়ার্ড সুরক্ষিত 'সকল ডাটা মুছুন' অপশনের মাধ্যমে সব তথ্য স্থায়ীভাবে মুছে ফেলতে পারেন।"
        ),
        LegalSection(
            title = "৫. তৃতীয়-পক্ষ বিজ্ঞাপন ও ডাটা বিক্রি",
            body = "Bikash Hisab কোনো তৃতীয়-পক্ষ বিজ্ঞাপন নেটওয়ার্ক ব্যবহার করে না এবং আপনার আর্থিক বা ব্যক্তিগত তথ্য কোনো প্রতিষ্ঠান বা ব্যক্তির কাছে বিক্রি বা শেয়ার করে না।"
        )
    )

    "hi" -> listOf(
        LegalSection(
            title = "1. 100% लोकल और निजी डेटा स्टोरेज",
            body = "Bikash Hisab में आपके सभी खर्च, बजट, श्रेणियां, बिल, नोट्स, अटेंडेंस रिकॉर्ड, ट्रैश आइटम और AI मेमोरी सीधे आपके फोन की लोकल स्टोरेज (Room SQLite और ऐप प्रेफरेंस) में सेव रहते हैं। डेवलपर के किसी भी सर्वर पर आपका व्यक्तिगत या वित्तीय डेटा एकत्र नहीं किया जाता।"
        ),
        LegalSection(
            title = "2. वैकल्पिक Google Sign-In और Google Drive बैकअप",
            body = "Google साइन-इन पूरी तरह वैकल्पिक है। लॉगिन करने पर आपका बैकअप केवल आपके अपने Google खाते के छिपे हुए App Data फ़ोल्डर (drive.appdata) में सेव होता है। ऐप आपके Google Drive की अन्य किसी भी फ़ाइल को देख या पढ़ नहीं सकता।"
        ),
        LegalSection(
            title = "3. ऐप अनुमतियां (Permissions)",
            body = "• माइक्रोफ़ोन (RECORD_AUDIO): केवल वॉइस इनपुट और TTS सुविधाओं के लिए डिवाइस पर उपयोग होता है।\n• फ़ोटो चयन (Photo Picker): रसीद या नोट की तस्वीर जोड़ने के लिए बिना स्टोरेज अनुमति वाला Android Photo Picker उपयोग किया जाता है।\n• नोटिफिकेशन (POST_NOTIFICATIONS): वैकल्पिक दैनिक रिमाइंडर और बजट अलर्ट के लिए।\n• इंटरनेट: केवल Google साइन-इन और Google Drive बैकअप/रीस्टोर के लिए।"
        ),
        LegalSection(
            title = "4. डेटा नियंत्रण और स्थायी डिलीट",
            body = "आप कभी भी ऑफलाइन .zip बैकअप एक्सपोर्ट कर सकते हैं। हटाए गए आइटम 30 दिनों तक 'हाल ही में हटाए गए' में रहते हैं, या आप पासवर्ड-सुरक्षित विकल्प से सभी डेटा स्थायी रूप से हटा सकते हैं।"
        ),
        LegalSection(
            title = "5. कोई डेटा बिक्री या विज्ञापन नहीं",
            body = "Bikash Hisab कोई थर्ड-पार्टी विज्ञापन नेटवर्क उपयोग नहीं करता और आपका कोई भी डेटा किसी तीसरे पक्ष के साथ साझा या बेचा नहीं जाता।"
        )
    )

    else -> listOf(
        LegalSection(
            title = "1. Local-First & Private Storage",
            body = "All expenses, budgets, categories, recurring bills, notes, attendance logs, recently deleted items, and assistant memory in Bikash Hisab are stored locally on your device using Room (SQLite) and app preferences. No central developer server collects, tracks, or stores your financial records."
        ),
        LegalSection(
            title = "2. Optional Google Sign-In & Google Drive Backup",
            body = "Google Sign-In is completely optional. When you sign in, backup archives (.zip) are stored exclusively inside your own Google Account's hidden App Data folder (drive.appdata scope). Bikash Hisab cannot view, list, or access any other files in your Google Drive."
        ),
        LegalSection(
            title = "3. Permissions & Hardware Access",
            body = "• Microphone (RECORD_AUDIO): Used only when you tap voice commands, processed via Android speech services.\n• Photos (Photo Picker): Uses Android's zero-permission Photo Picker for receipts and notes without requesting broad storage access.\n• Notifications (POST_NOTIFICATIONS): Used for optional daily reminders and budget alerts.\n• Internet: Used only for optional Google Sign-In and Google Drive backup/restore."
        ),
        LegalSection(
            title = "4. User Control & Permanent Deletion",
            body = "You can export an offline .zip backup anytime, restore deleted entries from Recently Deleted within 30 days, or permanently wipe all local records using your Data Delete Password."
        ),
        LegalSection(
            title = "5. No Ads or Data Selling",
            body = "Bikash Hisab contains no third-party ad networks and never sells, rents, or shares your personal or financial information with third parties."
        )
    )
}

private fun buildTermsSections(lang: String): List<LegalSection> = when (lang) {
    "bn" -> listOf(
        LegalSection(
            title = "১. ব্যবহারের সম্মতি",
            body = "Bikash Hisab ব্যবহার করার মাধ্যমে আপনি এই শর্তাবলীতে সম্মত হচ্ছেন। এটি ব্যক্তিগত খরচ, বাজেট (INR ₹), নোট এবং অ্যাটেনডেন্স হিসাব রাখার একটি ইউটিলিটি অ্যাপ।"
        ),
        LegalSection(
            title = "২. আর্থিক ও হিসাব সংক্রান্ত সতর্কতা",
            body = "অ্যাপের সকল বাজেট সতর্কতা, রিপোর্ট, স্যালারি/অ্যাটেনডেন্স হিসাব এবং অফলাইন এআই পরামর্শ কেবল ব্যক্তিগত সুবিধার জন্য। কোনো গুরুত্বপূর্ণ আর্থিক বা অ্যাকাউন্টিং সিদ্ধান্ত নেওয়ার আগে তথ্যগুলো নিজে যাচাই করে নিন।"
        ),
        LegalSection(
            title = "৩. ডাটার মালিকানা ও ব্যাকআপের দায়িত্ব",
            body = "অ্যাপে আপনার সংরক্ষিত সকল তথ্যের সম্পূর্ণ মালিকানা আপনার। যেহেতু ডাটা আপনার ডিভাইসে বা আপনার নিজস্ব Google Drive App Data ফোল্ডারে থাকে, তাই ফোন পরিবর্তন বা অ্যাপ আনইনস্টল করার আগে নিয়মিত Google Drive অথবা অফলাইন .zip ব্যাকআপ রাখা ব্যবহারকারীর দায়িত্ব।"
        ),
        LegalSection(
            title = "৪. ডিলিট পাসওয়ার্ড সুরক্ষা",
            body = "ডাটা ডিলিট করার জন্য সেট করা পাসওয়ার্ডটি শুধুমাত্র আপনার ডিভাইসে (এবং আপনার ব্যাকআপে) সংরক্ষিত থাকে। নিরাপত্তার স্বার্থে ডেভেলপারের কাছে কোনো পাসওয়ার্ড রিসেট বা রিকভারি সার্ভার নেই—তাই পাসওয়ার্ডটি নিরাপদে সংরক্ষণ করুন।"
        ),
        LegalSection(
            title = "৫. সেবা ও দায়বদ্ধতার সীমা",
            body = "অ্যাপটি 'যেমন আছে' (as-is) ভিত্তিতে প্রদান করা হয়েছে। ডিভাইসের ক্ষতি, সিস্টেম রিসেট, তৃতীয়-পক্ষ গুগল অ্যাকাউন্টের অ্যাক্সেস হারানো বা অনিচ্ছাকৃত ডাটা ডিলিটের কারণে কোনো ক্ষতির জন্য ডেভেলপার দায়ী থাকবেন না।"
        )
    )

    "hi" -> listOf(
        LegalSection(
            title = "1. शर्तों की स्वीकृति",
            body = "Bikash Hisab का उपयोग करके आप इन नियमों और शर्तों से सहमत होते हैं। यह ऐप व्यक्तिगत खर्च, बजट (INR ₹), नोट्स और अटेंडेंस प्रबंधन के लिए बनाया गया है।"
        ),
        LegalSection(
            title = "2. वित्तीय जानकारी संबंधी अस्वीकरण",
            body = "ऐप में दिखाए गए बजट अलर्ट, रिपोर्ट, वेतन/अटेंडेंस गणना और ऑफलाइन AI सुझाव केवल व्यक्तिगत सहायता के लिए हैं। किसी भी महत्वपूर्ण वित्तीय निर्णय से पहले आंकड़ों की स्वयं जांच अवश्य करें।"
        ),
        LegalSection(
            title = "3. डेटा स्वामित्व और बैकअप जिम्मेदारी",
            body = "आपके द्वारा दर्ज किए गए सभी डेटा पर पूरा अधिकार आपका है। चूंकि डेटा आपके फोन या आपके Google Drive App Data फ़ोल्डर में रहता है, इसलिए फोन बदलने या ऐप हटाने से पहले बैकअप (Google Drive या ऑफलाइन .zip) सुरक्षित रखना आपकी जिम्मेदारी है।"
        ),
        LegalSection(
            title = "4. डेटा डिलीट पासवर्ड",
            body = "डेटा सुरक्षा के लिए सेट किया गया डिलीट पासवर्ड केवल आपके डिवाइस और बैकअप में सेव होता है। डेवलपर के पास इसे रीसेट करने का कोई सर्वर नहीं है, इसलिए कृपया अपना पासवर्ड सुरक्षित रखें।"
        ),
        LegalSection(
            title = "5. देयता की सीमा",
            body = "यह ऐप 'जैसा है' (as-is) आधार पर प्रदान किया जाता है। डिवाइस खराब होने, OS रीसेट, या अकाउंट एक्सेस खोने से होने वाले किसी भी डेटा नुकसान के लिए डेवलपर उत्तरदायी नहीं होगा।"
        )
    )

    else -> listOf(
        LegalSection(
            title = "1. Acceptance of Terms",
            body = "By using Bikash Hisab, you agree to these Terms and Conditions. This application is provided for personal expense tracking, budgeting (INR ₹), notes, and attendance management."
        ),
        LegalSection(
            title = "2. Informational Disclaimer",
            body = "Budget alerts, reports, salary/attendance calculations, and offline AI responses are informational utilities for personal organization. You are responsible for independently verifying important financial or payroll figures."
        ),
        LegalSection(
            title = "3. Data Ownership & Backup Responsibility",
            body = "You retain full ownership of all records created in the app. Because data resides locally on your device or in your personal Google Drive App Data folder, you are responsible for keeping backups (via Google Drive or offline .zip export) before uninstalling or switching devices."
        ),
        LegalSection(
            title = "4. Wipe Password Responsibility",
            body = "Your Data Delete Password is stored locally (and inside your backups) using salted hashing. For privacy, the developer has no server access to recover or bypass a forgotten password."
        ),
        LegalSection(
            title = "5. Limitation of Liability",
            body = "Bikash Hisab is provided \"as-is\" without warranties of uninterrupted operation. The developer is not liable for loss of records due to hardware failure, OS resets, or lost Google Account access."
        )
    )
}
