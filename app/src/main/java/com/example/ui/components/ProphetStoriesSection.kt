package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.data.local.ProphetEraCategory
import com.example.data.local.ProphetStoryItem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens

fun LazyListScope.prophetStoriesSectionItems(
    stories: List<ProphetStoryItem>,
    totalCount: Int,
    selectedCategory: ProphetEraCategory,
    searchQuery: String,
    favoriteIds: Set<Int>,
    showFavoritesOnly: Boolean,
    onSearchChanged: (String) -> Unit,
    onCategorySelected: (ProphetEraCategory) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onSelectStory: (ProphetStoryItem) -> Unit
) {
    item(key = "prophet_stories_banner") {
        ProphetStoriesBanner(
            totalCount = totalCount,
            visibleCount = stories.size
        )
    }

    item(key = "prophet_stories_search_bar") {
        val tokens = LocalMiqatTokens.current
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChanged,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("prophet_stories_search_input"),
            placeholder = {
                Text(
                    text = "ابحث باسم النبي عليه السلام…",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "بحث في أسماء الأنبياء",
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

    item(key = "prophet_stories_category_filters") {
        val tokens = LocalMiqatTokens.current
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "prophet_fav_filter") {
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
                    modifier = Modifier.testTag("prophet_stories_filter_favorites")
                )
            }

            items(ProphetEraCategory.entries, key = { it.name }) { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category.arabicLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accentGold.copy(alpha = 0.24f),
                        selectedLabelColor = tokens.accentGold
                    ),
                    modifier = Modifier.testTag("prophet_category_${category.name.lowercase()}")
                )
            }
        }
    }

    if (stories.isEmpty()) {
        item(key = "prophet_stories_empty") {
            Glass3DCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = LocalMiqatTokens.current.accentGold,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "لا يوجد نبي مطابق لبحثك",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(onClick = onClearFilters) {
                        Text("عرض جميع الأنبياء (${totalCount.toArabicIndic()})")
                    }
                }
            }
        }
    } else {
        items(stories, key = { "prophet_${it.id}" }) { story ->
            ProphetNameListRow(
                story = story,
                isFavorite = story.id in favoriteIds,
                onClick = { onSelectStory(story) }
            )
        }
    }
}

@Composable
private fun ProphetStoriesBanner(
    totalCount: Int,
    visibleCount: Int
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(24.dp),
        isHighlighted = true,
        elevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF152922),
                            Color(0xFF0E1D18)
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(size = 48.dp, isHighlighted = true) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = Color(0xFF1A1305),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "قصص الأنبياء عليهم السلام",
                            fontFamily = AmiriFontFamily,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold
                        )
                        Text(
                            text = "اضغط على اسم أي نبي لفتح قصته بخط كبير واضح",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
                Glass3DPill(isHighlighted = true) {
                    Text(
                        text = "${visibleCount.toArabicIndic()} / ${totalCount.toArabicIndic()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProphetNameListRow(
    story: ProphetStoryItem,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val primaryText = if (tokens.isLight) tokens.onBackground else Color.White

    Glass3DCard(
        shape = RoundedCornerShape(22.dp),
        isHighlighted = false,
        elevation = 6.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("prophet_story_card_${story.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                OctagonalSurahBadge(
                    number = story.orderNumber,
                    size = 56.dp,
                    strokeColor = tokens.accentGold,
                    textColor = primaryText
                )
                Text(
                    text = story.prophetName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 28.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "في المفضلة",
                        tint = Color(0xFFFB7185),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "فتح قصة ${story.prophetName}",
                    tint = tokens.accentGold,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun ProphetStoryDetailView(
    story: ProphetStoryItem,
    allVisibleStories: List<ProphetStoryItem>,
    isFavorite: Boolean,
    isSpeakingThis: Boolean,
    onBack: () -> Unit,
    onSelectStory: (ProphetStoryItem) -> Unit,
    onToggleFavorite: () -> Unit,
    onSpeakToggle: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = LocalMiqatTokens.current
    val clipboard = LocalClipboardManager.current
    val primaryText = if (tokens.isLight) tokens.onBackground else Color.White
    val secondaryText = if (tokens.isLight) tokens.onSurfaceVariant else Color.White.copy(alpha = 0.88f)
    val scrollState = rememberScrollState()
    var storyFontSizeSp by remember { mutableFloatStateOf(25f) }

    LaunchedEffect(story.id) {
        scrollState.scrollTo(0)
    }

    val currentIndex = allVisibleStories.indexOfFirst { it.id == story.id }
    val prevStory = if (currentIndex > 0) allVisibleStories[currentIndex - 1] else null
    val nextStory = if (currentIndex in 0 until allVisibleStories.lastIndex) allVisibleStories[currentIndex + 1] else null
    val storyParagraphs = remember(story.id, story.fullStory) {
        story.fullStory.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 12.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top Detail Header Bar + Quick Font Size Stepper
            Glass3DCard(
                shape = RoundedCornerShape(22.dp),
                isHighlighted = true,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("prophet_story_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "الرجوع لقائمة الأنبياء",
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = story.prophetName,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = story.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = primaryText.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("prophet_favorite_${story.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                tint = if (isFavorite) Color(0xFFFB7185) else tokens.accentGold,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FormatSize,
                                contentDescription = null,
                                tint = tokens.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "حجم خط القصة (${storyFontSizeSp.toInt().toArabicIndic()})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { storyFontSizeSp = (storyFontSizeSp - 2f).coerceAtLeast(20f) },
                                enabled = storyFontSizeSp > 20f,
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("prophet_font_decrease")
                            ) {
                                Text(
                                    text = "أ-",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentGold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                            Surface(
                                onClick = { storyFontSizeSp = (storyFontSizeSp + 2f).coerceAtMost(34f) },
                                enabled = storyFontSizeSp < 34f,
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("prophet_font_increase")
                            ) {
                                Text(
                                    text = "أ+",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentGold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Ornate Quranic Ayah Plaque
                Glass3DCard(
                    shape = RoundedCornerShape(24.dp),
                    isHighlighted = true,
                    elevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ayahSize = (storyFontSizeSp + 1f).coerceAtLeast(24f)
                        Text(
                            text = "﴿${story.quranVerse}﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = ayahSize.sp,
                            lineHeight = (ayahSize * 1.72f).sp,
                            color = primaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = story.quranReference,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.accentGold,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Full Story Content Card (Large, Spacious Typography)
                Glass3DCard(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Glass3DIconOrb(size = 38.dp, shape = CircleShape, isHighlighted = true) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = Color(0xFF1A1305),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "قصة ${story.prophetName}",
                                fontFamily = AmiriFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold
                            )
                        }

                        val summarySize = (storyFontSizeSp - 5f).coerceIn(18f, 24f)
                        Text(
                            text = story.summary,
                            fontSize = summarySize.sp,
                            lineHeight = (summarySize * 1.55f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentGold.copy(alpha = 0.94f)
                        )

                        storyParagraphs.forEach { paragraph ->
                            Text(
                                text = paragraph,
                                fontFamily = AmiriFontFamily,
                                fontSize = storyFontSizeSp.sp,
                                lineHeight = (storyFontSizeSp * 1.72f).sp,
                                color = primaryText,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Key Lessons Card
                Glass3DCard(
                    shape = RoundedCornerShape(22.dp),
                    elevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "العِبر والدروس المستفادة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold
                            )
                            val lessonSize = (storyFontSizeSp - 4f).coerceIn(19f, 26f)
                            Text(
                                text = story.keyLessons,
                                fontFamily = AmiriFontFamily,
                                fontSize = lessonSize.sp,
                                lineHeight = (lessonSize * 1.62f).sp,
                                color = secondaryText
                            )
                        }
                    }
                }

                // Listen & Copy Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onSpeakToggle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSpeakingThis) Color(0xFFEF4444) else tokens.accentGold,
                            contentColor = if (isSpeakingThis) Color.White else Color(0xFF1A1305)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("prophet_listen_${story.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeakingThis) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSpeakingThis) "إيقاف القراءة" else "استماع للقصة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val copyText = buildString {
                                appendLine("${story.prophetName} — ${story.title}")
                                appendLine("﴿${story.quranVerse}﴾ (${story.quranReference})")
                                appendLine()
                                appendLine(story.fullStory)
                                appendLine()
                                appendLine("العبرة: ${story.keyLessons}")
                            }
                            clipboard.setText(AnnotatedString(copyText))
                            onShowMessage("تم نسخ قصة ${story.prophetName}")
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("prophet_copy_${story.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "نسخ القصة",
                            tint = tokens.accentGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "نسخ",
                            style = MaterialTheme.typography.titleSmall,
                            color = primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Previous / Next Prophet Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.surfaceVariant.copy(alpha = if (prevStory != null) 0.55f else 0.22f),
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = if (prevStory != null) 0.4f else 0.12f)),
                        enabled = prevStory != null,
                        onClick = { prevStory?.let(onSelectStory) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("prophet_prev_story_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = if (prevStory != null) tokens.accentGold else Color.Gray
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = prevStory?.prophetName ?: "البداية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (prevStory != null) primaryText else secondaryText.copy(alpha = 0.4f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.surfaceVariant.copy(alpha = if (nextStory != null) 0.55f else 0.22f),
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = if (nextStory != null) 0.4f else 0.12f)),
                        enabled = nextStory != null,
                        onClick = { nextStory?.let(onSelectStory) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("prophet_next_story_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = nextStory?.prophetName ?: "النهاية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (nextStory != null) primaryText else secondaryText.copy(alpha = 0.4f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = if (nextStory != null) tokens.accentGold else Color.Gray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(110.dp))
            }
        }
    }
}
