package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.Friendship
import com.example.data.model.PublicProfile
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Locale

private enum class SocialTab(val labelBn: String) {
    FRIENDS("বন্ধুরা"),
    REQUESTS("রিকোয়েস্ট"),
    DISCOVER("খুঁজুন"),
    LEADERBOARD("লিডারবোর্ড")
}

@Composable
fun FriendsChatScreen(
    currentUserId: String,
    publicProfiles: List<PublicProfile>,
    friendships: List<Friendship>,
    activeChatFriendshipId: String?,
    activeChatMessages: List<ChatMessage>,
    onSendFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onRemoveOrDecline: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (Friendship, String) -> Unit,
    onDeleteMessage: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val profileByUid = remember(publicProfiles) {
        publicProfiles.associateBy { it.uid.ifBlank { it.id } }
    }
    val activeFriendship = remember(friendships, activeChatFriendshipId) {
        if (activeChatFriendshipId.isNullOrBlank()) null
        else friendships.firstOrNull { it.id == activeChatFriendshipId }
    }

    if (activeFriendship != null) {
        BackHandler { onCloseChat() }
        val peerUid = activeFriendship.peerUid(currentUserId)
        val peerProfile = profileByUid[peerUid]
        ChatThreadView(
            currentUserId = currentUserId,
            friendship = activeFriendship,
            peerProfile = peerProfile,
            peerUid = peerUid,
            messages = activeChatMessages,
            onBack = onCloseChat,
            onSendMessage = { text -> onSendMessage(activeFriendship, text) },
            onDeleteMessage = { msgId -> onDeleteMessage(activeFriendship.id, msgId) },
            onUnfriend = {
                onRemoveOrDecline(activeFriendship.id)
                onCloseChat()
            },
            modifier = modifier
        )
        return
    }

    var selectedTab by remember { mutableStateOf(SocialTab.FRIENDS) }
    var searchQuery by remember { mutableStateOf("") }
    var confirmRemoveId by remember { mutableStateOf<String?>(null) }

    val acceptedFriends = remember(friendships) {
        friendships.filter { it.isAccepted() }
    }
    val incomingRequests = remember(friendships, currentUserId) {
        friendships.filter { it.isPending() && it.recipientId == currentUserId }
    }
    val outgoingRequests = remember(friendships, currentUserId) {
        friendships.filter { it.isPending() && it.requesterId == currentUserId }
    }
    val friendshipByPeer = remember(friendships, currentUserId) {
        friendships.associateBy { it.peerUid(currentUserId) }
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val discoverList = remember(publicProfiles, currentUserId, normalizedQuery) {
        publicProfiles.filter { p ->
            val uid = p.uid.ifBlank { p.id }
            if (uid == currentUserId) return@filter false
            if (normalizedQuery.isBlank()) true
            else {
                p.displayName.lowercase().contains(normalizedQuery) ||
                    p.targetUnit.lowercase().contains(normalizedQuery) ||
                    p.batch.lowercase().contains(normalizedQuery) ||
                    p.bio.lowercase().contains(normalizedQuery) ||
                    uid.lowercase().contains(normalizedQuery)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header Banner
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            Icons.Outlined.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "বন্ধু, স্ট্রাইক ও চ্যাট",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${acceptedFriends.size} বন্ধু • ${incomingRequests.size} নতুন রিকোয়েস্ট",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    edgePadding = 0.dp,
                    containerColor = Color.Transparent,
                    divider = {}
                ) {
                    SocialTab.entries.forEach { tab ->
                        val title = if (tab == SocialTab.REQUESTS && incomingRequests.isNotEmpty()) {
                            "${tab.labelBn} (${incomingRequests.size})"
                        } else tab.labelBn
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("social_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Tab Content
        when (selectedTab) {
            SocialTab.FRIENDS -> {
                if (acceptedFriends.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Groups,
                            title = "এখনো কোনো বন্ধু যুক্ত নেই",
                            subtitle = "'খুঁজুন' ট্যাবে গিয়ে অন্য শিক্ষার্থীদের ফ্রেন্ড রিকোয়েস্ট পাঠান এবং পড়াশোনা নিয়ে সরাসরি চ্যাট করুন।",
                            actionLabel = "বন্ধু খুঁজুন",
                            onAction = { selectedTab = SocialTab.DISCOVER }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(acceptedFriends, key = { it.id }) { friendship ->
                            val peerUid = friendship.peerUid(currentUserId)
                            val peer = profileByUid[peerUid]
                            FriendThreadCard(
                                displayName = peer?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
                                photoData = peer?.photoData.orEmpty(),
                                photoUrl = peer?.photoUrl.orEmpty(),
                                targetUnit = peer?.targetUnit.orEmpty(),
                                streakDays = peer?.streakDays ?: 0L,
                                lastMessage = friendship.lastMessageText,
                                lastMessageFromMe = friendship.lastSenderId == currentUserId,
                                onOpenChat = { onOpenChat(friendship.id) },
                                onUnfriend = { confirmRemoveId = friendship.id }
                            )
                        }
                    }
                }
            }

            SocialTab.REQUESTS -> {
                if (incomingRequests.isEmpty() && outgoingRequests.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.PersonAdd,
                            title = "কোনো ফ্রেন্ড রিকোয়েস্ট নেই",
                            subtitle = "নতুন কোনো রিকোয়েস্ট আসলে বা আপনি কাউকে পাঠালে এখানে দেখাবে।",
                            actionLabel = "শিক্ষার্থী খুঁজুন",
                            onAction = { selectedTab = SocialTab.DISCOVER }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (incomingRequests.isNotEmpty()) {
                            item(key = "incoming_hdr") {
                                Text(
                                    text = "আগত রিকোয়েস্ট (${incomingRequests.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(incomingRequests, key = { "in_${it.id}" }) { req ->
                                val peer = profileByUid[req.requesterId]
                                RequestRowCard(
                                    displayName = peer?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
                                    photoData = peer?.photoData.orEmpty(),
                                    photoUrl = peer?.photoUrl.orEmpty(),
                                    subtitle = buildProfileSubtitle(peer),
                                    isIncoming = true,
                                    onAccept = { onAcceptFriendRequest(req) },
                                    onDeclineOrCancel = { onRemoveOrDecline(req.id) }
                                )
                            }
                        }
                        if (outgoingRequests.isNotEmpty()) {
                            item(key = "outgoing_hdr") {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "পাঠানো রিকোয়েস্ট (${outgoingRequests.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(outgoingRequests, key = { "out_${it.id}" }) { req ->
                                val peer = profileByUid[req.recipientId]
                                RequestRowCard(
                                    displayName = peer?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
                                    photoData = peer?.photoData.orEmpty(),
                                    photoUrl = peer?.photoUrl.orEmpty(),
                                    subtitle = buildProfileSubtitle(peer),
                                    isIncoming = false,
                                    onAccept = {},
                                    onDeclineOrCancel = { onRemoveOrDecline(req.id) }
                                )
                            }
                        }
                    }
                }
            }

            SocialTab.DISCOVER -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("নাম, ইউনিট (DU B/D), ব্যাচ বা UID দিয়ে খুঁজুন...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "সার্চ মুছুন")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("social_discover_search")
                    )

                    if (discoverList.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            BengaliEmptyState(
                                icon = Icons.Outlined.Search,
                                title = "কোনো শিক্ষার্থী পাওয়া যায়নি",
                                subtitle = "অন্য নাম বা ইউনিট দিয়ে সার্চ করে দেখুন।"
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(discoverList, key = { it.uid.ifBlank { it.id } }) { peer ->
                                val peerUid = peer.uid.ifBlank { peer.id }
                                val rel = friendshipByPeer[peerUid]
                                DiscoverStudentCard(
                                    profile = peer,
                                    friendship = rel,
                                    currentUserId = currentUserId,
                                    onAddFriend = { onSendFriendRequest(peerUid) },
                                    onAccept = { if (rel != null) onAcceptFriendRequest(rel) },
                                    onOpenChat = { if (rel != null) onOpenChat(rel.id) },
                                    onCancel = { if (rel != null) onRemoveOrDecline(rel.id) }
                                )
                            }
                            item(key = "disc_bottom_pad") { Spacer(Modifier.height(14.dp)) }
                        }
                    }
                }
            }

            SocialTab.LEADERBOARD -> {
                if (publicProfiles.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        BengaliEmptyState(
                            icon = Icons.Outlined.EmojiEvents,
                            title = "লিডারবোর্ড এখনো খালি",
                            subtitle = "প্রতিদিনের রুটিন, ভোকাবুলারি এবং QB/MT সম্পন্ন করলে এখানে আপনার অবস্থান দেখাবে।"
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(publicProfiles, key = { _, p -> "lb_${p.uid.ifBlank { p.id }}" }) { idx, peer ->
                            val isMe = (peer.uid.ifBlank { peer.id }) == currentUserId
                            LeaderboardCard(
                                rank = idx + 1,
                                profile = peer,
                                isMe = isMe
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmRemoveId != null) {
        AlertDialog(
            onDismissRequest = { confirmRemoveId = null },
            title = { Text("বন্ধু তালিকা থেকে বাদ দেবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("এই বন্ধুত্ব ও চ্যাট লিস্ট থেকে সরে যাবে। পরে চাইলে আবার রিকোয়েস্ট পাঠাতে পারবেন।") },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveOrDecline(confirmRemoveId!!)
                        confirmRemoveId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("বাদ দিন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveId = null }) { Text("না") }
            }
        )
    }
}

@Composable
private fun FriendThreadCard(
    displayName: String,
    photoData: String,
    photoUrl: String,
    targetUnit: String,
    streakDays: Long,
    lastMessage: String,
    lastMessageFromMe: Boolean,
    onOpenChat: () -> Unit,
    onUnfriend: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onOpenChat() }
            .testTag("friend_thread_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            StudentAvatar(
                displayName = displayName,
                photoData = photoData,
                photoUrl = photoUrl,
                size = 50.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (streakDays > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "$streakDays",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (targetUnit.isNotBlank()) {
                    Text(
                        text = targetUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = when {
                        lastMessage.isBlank() -> "কথোপকথন শুরু করতে ট্যাপ করুন..."
                        lastMessageFromMe -> "আপনি: $lastMessage"
                        else -> lastMessage
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpenChat) {
                Icon(
                    Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "$displayName এর সাথে চ্যাট",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onUnfriend) {
                Icon(
                    Icons.Outlined.PersonRemove,
                    contentDescription = "বন্ধু বাদ দিন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RequestRowCard(
    displayName: String,
    photoData: String,
    photoUrl: String,
    subtitle: String,
    isIncoming: Boolean,
    onAccept: () -> Unit,
    onDeclineOrCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isIncoming) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            StudentAvatar(
                displayName = displayName,
                photoData = photoData,
                photoUrl = photoUrl,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isIncoming) {
                FilledIconButton(
                    onClick = onAccept,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = "গ্রহণ করুন")
                }
                IconButton(onClick = onDeclineOrCancel) {
                    Icon(Icons.Outlined.Close, contentDescription = "বাতিল করুন", tint = MaterialTheme.colorScheme.error)
                }
            } else {
                OutlinedButton(
                    onClick = onDeclineOrCancel,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        }
    }
}

@Composable
private fun DiscoverStudentCard(
    profile: PublicProfile,
    friendship: Friendship?,
    currentUserId: String,
    onAddFriend: () -> Unit,
    onAccept: () -> Unit,
    onOpenChat: () -> Unit,
    onCancel: () -> Unit
) {
    val name = profile.displayName.ifBlank { "শিক্ষার্থী" }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            StudentAvatar(
                displayName = name,
                photoData = profile.photoData,
                photoUrl = profile.photoUrl,
                size = 48.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildProfileSubtitle(profile),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (profile.bio.isNotBlank()) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            when {
                friendship == null -> {
                    Button(
                        onClick = onAddFriend,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("যোগ", maxLines = 1)
                    }
                }
                friendship.isAccepted() -> {
                    OutlinedButton(
                        onClick = onOpenChat,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("চ্যাট", maxLines = 1)
                    }
                }
                friendship.recipientId == currentUserId -> {
                    Button(
                        onClick = onAccept,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(48.dp)
                    ) { Text("গ্রহণ", maxLines = 1) }
                }
                else -> {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(48.dp)
                    ) { Text("পাঠানো", maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardCard(
    rank: Int,
    profile: PublicProfile,
    isMe: Boolean
) {
    val medalColor = when (rank) {
        1 -> Color(0xFFF59E0B)
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (isMe || rank <= 3) 1.5.dp else 1.dp,
            if (isMe) MaterialTheme.colorScheme.primary else medalColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(medalColor.copy(alpha = if (rank <= 3) 0.22f else 0.35f))
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = if (rank <= 3) medalColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StudentAvatar(
                displayName = profile.displayName.ifBlank { "শিক্ষার্থী" },
                photoData = profile.photoData,
                photoUrl = profile.photoUrl,
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayName.ifBlank { "শিক্ষার্থী" } + if (isMe) " (আপনি)" else "",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${profile.completedRoutineDays}/২২ দিন সম্পন্ন • ${profile.totalMcqSolved} MCQ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Icon(
                        Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${profile.streakDays} দিন",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatThreadView(
    currentUserId: String,
    friendship: Friendship,
    peerProfile: PublicProfile?,
    peerUid: String,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onUnfriend: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    var showUnfriendConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val peerName = peerProfile?.displayName?.ifBlank { "বন্ধু" } ?: "বন্ধু (${peerUid.take(6)})"

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Thread Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "বন্ধু তালিকায় ফিরুন")
                }
                StudentAvatar(
                    displayName = peerName,
                    photoData = peerProfile?.photoData.orEmpty(),
                    photoUrl = peerProfile?.photoUrl.orEmpty(),
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = peerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildProfileSubtitle(peerProfile),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { showUnfriendConfirm = true }) {
                    Icon(
                        Icons.Outlined.PersonRemove,
                        contentDescription = "বন্ধু বাদ দিন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Messages List
        if (messages.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                BengaliEmptyState(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "কথোপকথন শুরু করুন!",
                    subtitle = "$peerName এর সাথে পড়াশোনা, নোট, টপিক বা পরীক্ষার প্রস্তুতি নিয়ে কথা বলুন।"
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    val ts = msg.createdAt?.toDate()?.let { timeFmt.format(it) }.orEmpty()
                    Row(
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!isMine) {
                            StudentAvatar(
                                displayName = peerName,
                                photoData = peerProfile?.photoData.orEmpty(),
                                photoUrl = peerProfile?.photoUrl.orEmpty(),
                                size = 28.dp
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Column(
                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (isMine) 18.dp else 4.dp,
                                    bottomEnd = if (isMine) 4.dp else 18.dp
                                ),
                                color = if (isMine) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                if (ts.isNotBlank()) {
                                    Text(
                                        text = ts,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isMine && msg.id.isNotBlank()) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "মেসেজ মুছুন",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onDeleteMessage(msg.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1500) draft = it },
                    placeholder = { Text("মেসেজ লিখুন...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                FilledIconButton(
                    onClick = {
                        val toSend = draft.trim()
                        if (toSend.isNotEmpty()) {
                            onSendMessage(toSend)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "পাঠান"
                    )
                }
            }
        }
    }

    if (showUnfriendConfirm) {
        AlertDialog(
            onDismissRequest = { showUnfriendConfirm = false },
            title = { Text("বন্ধু তালিকা থেকে বাদ দেবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("$peerName কে বন্ধু তালিকা থেকে বাদ দিতে চান?") },
            confirmButton = {
                Button(
                    onClick = {
                        showUnfriendConfirm = false
                        onUnfriend()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("বাদ দিন") }
            },
            dismissButton = {
                TextButton(onClick = { showUnfriendConfirm = false }) { Text("না") }
            }
        )
    }
}

private fun buildProfileSubtitle(profile: PublicProfile?): String {
    if (profile == null) return "রাহাত শিক্ষার্থী"
    val parts = buildList {
        if (profile.targetUnit.isNotBlank()) add(profile.targetUnit)
        if (profile.batch.isNotBlank()) add(profile.batch)
        if (profile.streakDays > 0) add("${profile.streakDays} দিন স্ট্রাইক")
    }
    return if (parts.isEmpty()) "রাহাত শিক্ষার্থী" else parts.joinToString(" • ")
}
