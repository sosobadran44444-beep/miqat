package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HadithCategory
import com.example.data.local.HadithItem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens

fun LazyListScope.hadithSectionItems(
    hadiths: List<HadithItem>,
    totalHadithCount: Int,
    selectedCategory: HadithCategory,
    searchQuery: String,
    favoriteIds: Set<Int>,
    showFavoritesOnly: Boolean,
    isSpeakingVoice: Boolean,
    activeVoiceTitle: String?,
    onSearchChanged: (String) -> Unit,
    onCategorySelected: (HadithCategory) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onSpeakHadith: (HadithItem) -> Unit,
    onStopVoice: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    item(key = "hadith_header_banner") {
        HadithLibraryBanner(
            totalCount = totalHadithCount,
            visibleCount = hadiths.size,
            favoritesCount = favoriteIds.size
        )
    }

    item(key = "hadith_search_bar") {
        val tokens = LocalMiqatTokens.current
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChanged,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hadith_search_input"),
            placeholder = {
                Text(
                    text = "ابحث في الحديث، القصة، الراوي، أو الفائدة…",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "بحث في الأحاديث",
                    tint = tokens.accentGold
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChanged("") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "مسح البحث"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accentGold,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
            )
        )
    }

    item(key = "hadith_category_filters") {
        val tokens = LocalMiqatTokens.current
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "hadith_fav_filter") {
                FilterChip(
                    selected = showFavoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    leadingIcon = {
                        Icon(
                            imageVector = if (showFavoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("المفضلة (${favoriteIds.size.toArabicIndic()})")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accentGold.copy(alpha = 0.24f),
                        selectedLabelColor = tokens.accentGold,
                        selectedLeadingIconColor = tokens.accentGold
                    ),
                    modifier = Modifier.testTag("hadith_filter_favorites")
                )
            }

            items(HadithCategory.entries, key = { it.name }) { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category.arabicLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accentGold.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentGold
                    ),
                    modifier = Modifier.testTag("hadith_category_${category.name.lowercase()}")
                )
            }
        }
    }

    if (hadiths.isEmpty()) {
        item(key = "hadith_empty_state") {
            Glass3DCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = LocalMiqatTokens.current.accentGold,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "لا توجد أحاديث مطابقة لبحثك",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "جرّب تغيير التصنيف أو مسح نص البحث",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onClearFilters,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("عرض جميع الأحاديث")
                    }
                }
            }
        }
    } else {
        items(hadiths, key = { "hadith_${it.id}" }) { hadith ->
            val isSpeakingThis = isSpeakingVoice && activeVoiceTitle == hadith.title
            HadithCard(
                hadith = hadith,
                isFavorite = hadith.id in favoriteIds,
                isSpeakingThis = isSpeakingThis,
                onToggleFavorite = { onToggleFavorite(hadith.id) },
                onSpeakOrStop = {
                    if (isSpeakingThis) {
                        onStopVoice()
                    } else {
                        onSpeakHadith(hadith)
                        onShowMessage("جاري قراءة الحديث: ${hadith.title}")
                    }
                },
                onShowMessage = onShowMessage
            )
        }
    }
}

@Composable
private fun HadithLibraryBanner(
    totalCount: Int,
    visibleCount: Int,
    favoritesCount: Int
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(24.dp),
        isHighlighted = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            MashrabiyaLatticeOverlay(
                modifier = Modifier.matchParentSize(),
                lineColor = tokens.accentGold.copy(alpha = 0.08f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Glass3DPill(isHighlighted = true) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = tokens.accentGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "جوامع الكلم وقصصها • بدون نت",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "مكتبة الحديث الشريف",
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "معروض ${visibleCount.toArabicIndic()} من أصل ${totalCount.toArabicIndic()} حديثاً صحيحاً مع قصته • المفضلة ${favoritesCount.toArabicIndic()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Glass3DIconOrb(
                    size = 54.dp,
                    shape = RoundedCornerShape(16.dp),
                    isHighlighted = true,
                    onClick = {}
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = "مكتبة الحديث الشريف",
                        tint = Color(0xFF1A1305),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HadithCard(
    hadith: HadithItem,
    isFavorite: Boolean,
    isSpeakingThis: Boolean,
    onToggleFavorite: () -> Unit,
    onSpeakOrStop: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val clipboardManager = LocalClipboardManager.current
    var storyExpanded by remember(hadith.id) { mutableStateOf(true) }

    Glass3DCard(
        shape = RoundedCornerShape(24.dp),
        isHighlighted = isSpeakingThis,
        elevation = if (isSpeakingThis) 14.dp else 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_card_${hadith.id}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            MashrabiyaLatticeOverlay(
                modifier = Modifier.matchParentSize(),
                lineColor = tokens.accentGold.copy(alpha = 0.045f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Ornate Top Cartouche Header: Star Badge + Category + Source + Favorite
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        OctagonalSurahBadge(
                            number = hadith.id,
                            size = 40.dp,
                            strokeColor = tokens.accentGold,
                            fillColor = tokens.surfaceVariant.copy(alpha = 0.65f),
                            textColor = Color.White
                        )
                        Column {
                            Text(
                                text = hadith.title,
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hadith.category.arabicLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accentGold
                                )
                                Text(
                                    text = hadith.source,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_fav_${hadith.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                            tint = if (isFavorite) Color(0xFFFF6B81) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ContemporaryArchDivider(
                    lineColor = tokens.accentGold.copy(alpha = 0.28f),
                    ornamentColor = tokens.accentGold
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Ornate Calligraphy Hadith Frame ("بخط واضح ومزخرف")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.1.dp, tokens.accentGold.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        tokens.accentGold.copy(alpha = 0.08f),
                                        Color.Black.copy(alpha = 0.14f),
                                        tokens.accentGold.copy(alpha = 0.06f)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "﴿ ${hadith.text} ﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            color = Color(0xFFFDF8EE),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Narrator Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = tokens.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "الراوي: عن ${hadith.narrator}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.accentGold.copy(alpha = 0.92f),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Expandable Story & Context Card ("قصة الحديث ومناسبة الورود")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { storyExpanded = !storyExpanded }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "قصة الحديث ومناسبته",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentGold
                                )
                            }
                            Icon(
                                imageVector = if (storyExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (storyExpanded) "طي القصة" else "عرض القصة",
                                tint = tokens.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = storyExpanded) {
                            Text(
                                text = hadith.story,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 22.sp,
                                color = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Extracted Benefit Pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.accentGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp)
                        )
                        Text(
                            text = "الفائدة: ${hadith.benefit}",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Action Buttons: Voice Recitation + Copy Hadith & Story
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSpeakOrStop,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSpeakingThis) MaterialTheme.colorScheme.errorContainer else tokens.accentGold.copy(alpha = 0.24f),
                            contentColor = if (isSpeakingThis) MaterialTheme.colorScheme.onErrorContainer else tokens.accentGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_speak_${hadith.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeakingThis) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSpeakingThis) "إيقاف القراءة" else "استماع بصوت",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val copyText = buildString {
                                append(hadith.title)
                                append("\n")
                                append("عن ${hadith.narrator}: «${hadith.text}»")
                                append("\nقصة الحديث: ${hadith.story}")
                                append("\nالفائدة: ${hadith.benefit}")
                                append("\n[${hadith.source}]")
                            }
                            clipboardManager.setText(AnnotatedString(copyText))
                            onShowMessage("تم نسخ الحديث الشريف وقصته")
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_copy_${hadith.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نسخ الحديث")
                    }
                }
            }
        }
    }
}
