package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardAspectRatio
import com.example.domain.model.CardFontPairing
import com.example.domain.model.CardTemplateStyle
import com.example.domain.model.CommunityPostDoc
import com.example.domain.model.CommunitySortOrder
import com.example.domain.model.MotivationMode
import com.example.domain.model.PostCommentDoc
import com.example.domain.model.QuoteCategory
import com.example.domain.model.QuoteItem
import com.example.domain.model.QuoteMedium
import com.example.ui.UiState
import com.example.ui.components.QuoteCardVisual
import com.example.ui.theme.HeroNightGold
import com.example.ui.theme.VillainCrimson

@Composable
fun CommunityScreen(
    currentUserId: String,
    postsState: UiState<List<CommunityPostDoc>>,
    likedPostIds: Set<String>,
    favoriteIds: Set<String>,
    comments: List<PostCommentDoc>,
    isPro: Boolean,
    activeMode: MotivationMode,
    currentFeaturedQuote: QuoteItem?,
    onToggleLike: (CommunityPostDoc) -> Unit,
    onToggleSave: (QuoteItem) -> Unit,
    onPublishQuote: (QuoteItem, CardTemplateStyle) -> Unit,
    onClonePersona: (CommunityPostDoc) -> Unit,
    onOpenComments: (String) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortOrder by remember { mutableStateOf(CommunitySortOrder.NEWEST) }
    var modeFilter by remember { mutableStateOf<MotivationMode?>(null) }
    var categoryFilter by remember { mutableStateOf(QuoteCategory.ALL) }
    var activeCommentPost by remember { mutableStateOf<CommunityPostDoc?>(null) }
    var sharePostQuote by remember { mutableStateOf<QuoteItem?>(null) }
    var showComposerDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Community Feed",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Sort by popularity, time, Hero/Villain & category",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { showComposerDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("community_compose_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }

            // Sort + Side Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommunitySortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = sortOrder == order,
                        onClick = { sortOrder = order },
                        label = { Text(order.label) },
                        modifier = Modifier.testTag("community_sort_${order.name.lowercase()}")
                    )
                }
                FilterChip(
                    selected = modeFilter == null,
                    onClick = { modeFilter = null },
                    label = { Text("All Voices") }
                )
                FilterChip(
                    selected = modeFilter == MotivationMode.HERO,
                    onClick = { modeFilter = MotivationMode.HERO },
                    label = { Text("Hero") }
                )
                FilterChip(
                    selected = modeFilter == MotivationMode.VILLAIN,
                    onClick = { modeFilter = MotivationMode.VILLAIN },
                    label = { Text("Villain") }
                )
            }

            // Category Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    QuoteCategory.ALL,
                    QuoteCategory.FOCUS,
                    QuoteCategory.MINDFULNESS,
                    QuoteCategory.PRODUCTIVITY,
                    QuoteCategory.RESILIENCE
                ).forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("community_cat_${cat.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (postsState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = postsState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = postsState.data
                        .filter { post ->
                            val modeOk = modeFilter == null || post.mode == modeFilter?.name
                            val catOk = categoryFilter == QuoteCategory.ALL ||
                                post.category.equals(categoryFilter.label, ignoreCase = true)
                            modeOk && catOk
                        }
                        .let { list ->
                            when (sortOrder) {
                                CommunitySortOrder.NEWEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                                CommunitySortOrder.POPULAR -> list.sortedWith(
                                    compareByDescending<CommunityPostDoc> { it.likesCount * 2 + it.commentsCount }
                                        .thenByDescending { it.likesCount }
                                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                                )
                            }
                        }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No matching cards yet",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Adjust your filters or publish a favorite quote to inspire the community.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (currentFeaturedQuote != null) {
                                    Button(
                                        onClick = {
                                            val tpl = if (activeMode == MotivationMode.HERO) {
                                                CardTemplateStyle.MINIMAL_LIGHT
                                            } else CardTemplateStyle.MINIMAL_DARK
                                            onPublishQuote(currentFeaturedQuote, tpl)
                                        },
                                        modifier = Modifier.testTag("seed_first_community_post")
                                    ) {
                                        Text("Publish Current Quote")
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            items(filtered, key = { it.id }) { post ->
                                val mode = MotivationMode.entries.firstOrNull { it.name == post.mode }
                                    ?: MotivationMode.HERO
                                val quoteItem = QuoteItem(
                                    id = "comm_${post.id}",
                                    text = post.quoteText,
                                    author = post.quoteAuthor,
                                    category = QuoteCategory.fromRaw(post.category),
                                    mode = mode,
                                    medium = QuoteMedium.fromRaw(post.medium),
                                    aiGenerated = post.aiGenerated,
                                    personaTitle = post.personaTitle,
                                    personaDescription = post.personaDescription,
                                    personaStyle = post.personaStyle
                                )
                                val isLiked = likedPostIds.contains(post.id)
                                val isSaved = favoriteIds.contains(quoteItem.id)

                                CommunityPostCard(
                                    post = post,
                                    quoteItem = quoteItem,
                                    isOwnPost = post.authorId == currentUserId,
                                    isPro = isPro,
                                    isLiked = isLiked,
                                    isSaved = isSaved,
                                    onLike = { onToggleLike(post) },
                                    onComment = {
                                        activeCommentPost = post
                                        onOpenComments(post.id)
                                    },
                                    onSave = { onToggleSave(quoteItem) },
                                    onShare = { sharePostQuote = quoteItem },
                                    onClonePersona = { onClonePersona(post) },
                                    onDelete = { onDeletePost(post.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (activeCommentPost != null) {
        val post = activeCommentPost!!
        CommentsSheet(
            post = post,
            comments = comments,
            onDismiss = {
                onCloseComments()
                activeCommentPost = null
            },
            onSendComment = { text -> onAddComment(post.id, text) }
        )
    }

    if (sharePostQuote != null) {
        StudioCardSheet(
            quote = sharePostQuote!!,
            isPro = isPro,
            onDismiss = { sharePostQuote = null },
            onPublishToCommunity = onPublishQuote,
            onOpenPaywall = onOpenPaywall,
            onNotify = onNotify
        )
    }

    if (showComposerDialog) {
        CommunityComposeDialog(
            defaultMode = activeMode,
            onDismiss = { showComposerDialog = false },
            onPublish = { text, author, cat, mode ->
                showComposerDialog = false
                val quote = QuoteItem(
                    id = "custom_${System.currentTimeMillis()}",
                    text = text,
                    author = author,
                    category = cat,
                    mode = mode,
                    medium = QuoteMedium.ORIGINAL
                )
                val tpl = if (mode == MotivationMode.HERO) CardTemplateStyle.MINIMAL_LIGHT
                else CardTemplateStyle.MINIMAL_DARK
                onPublishQuote(quote, tpl)
            }
        )
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPostDoc,
    quoteItem: QuoteItem,
    isOwnPost: Boolean,
    isPro: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onClonePersona: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = if (quoteItem.mode == MotivationMode.HERO) HeroNightGold else VillainCrimson

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = post.authorName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (post.authorBadge.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = post.authorBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${quoteItem.mode.label} • ${post.category}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isOwnPost) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            QuoteCardVisual(
                quote = quoteItem,
                template = CardTemplateStyle.fromRaw(post.templateStyle),
                aspectRatio = CardAspectRatio.PORTRAIT,
                fontPairing = CardFontPairing.EDITORIAL_SERIF,
                showWatermark = false,
                modifier = Modifier.height(230.dp)
            )

            // AI-authored card banner + Pro "Clone Persona" CTA
            if (post.aiGenerated) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.11f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Voice · ${post.personaTitle.ifBlank { "Custom Persona" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                            if (post.personaStyle.isNotBlank()) {
                                Text(
                                    text = post.personaStyle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        TextButton(
                            onClick = onClonePersona,
                            modifier = Modifier.testTag("clone_persona_${post.id}")
                        ) {
                            Icon(
                                imageVector = if (isPro) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                                contentDescription = "Clone Persona",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isPro) "Clone Persona" else "Clone (Pro)",
                                color = accent,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onLike,
                        modifier = Modifier.testTag("community_like_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) VillainCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${post.likesCount}")
                    }

                    TextButton(
                        onClick = onComment,
                        modifier = Modifier.testTag("community_comment_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "Comments",
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${post.commentsCount}")
                    }
                }

                Row {
                    IconButton(onClick = onSave) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save quote offline",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    post: CommunityPostDoc,
    comments: List<PostCommentDoc>,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit
) {
    var commentText by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Discussion (${post.commentsCount})",
                style = MaterialTheme.typography.headlineMedium
            )

            if (comments.isEmpty()) {
                Text(
                    text = "Be the first to respond to this card.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = comment.mode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (comment.mode == MotivationMode.HERO.name) HeroNightGold else VillainCrimson
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = comment.body,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 300) commentText = it },
                    placeholder = { Text("Add a grounded thought...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field"),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onSendComment(commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send comment",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityComposeDialog(
    defaultMode: MotivationMode,
    onDismiss: () -> Unit,
    onPublish: (String, String, QuoteCategory, MotivationMode) -> Unit
) {
    var quoteText by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(defaultMode) }
    var category by remember { mutableStateOf(QuoteCategory.FOCUS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share to Community") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { if (it.length <= 300) quoteText = it },
                    label = { Text("Quote or personal mantra") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { if (it.length <= 60) author = it },
                    label = { Text("Attribution / Author") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MotivationMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        QuoteCategory.FOCUS,
                        QuoteCategory.MINDFULNESS,
                        QuoteCategory.PRODUCTIVITY,
                        QuoteCategory.RESILIENCE
                    ).forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (quoteText.isNotBlank()) {
                        onPublish(
                            quoteText.trim(),
                            author.trim().ifBlank { "Community Member" },
                            category,
                            mode
                        )
                    }
                },
                enabled = quoteText.isNotBlank()
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
