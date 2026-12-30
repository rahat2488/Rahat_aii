package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyGroup
import com.example.ui.components.BengaliEmptyState
import org.json.JSONObject
import java.util.Locale

@Composable
fun StudyGroupScreen(
    myUid: String,
    groups: List<StudyGroup>,
    onCreateGroup: (name: String, weeklyGoalHours: Int) -> Unit,
    onJoinGroup: (joinCode: String) -> Unit,
    onSyncMyStats: (StudyGroup) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var newGroupName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("group_back_btn")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "পিছনে যান")
                }
                Column {
                    Text("স্টাডি গ্রুপ ও ক্ল্যান লিডারবোর্ড", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("সর্বোচ্চ ১০ জন বন্ধু মিলে পড়ার ঘণ্টা ও MCQ প্রতিযোগিতা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Create & Join cards
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Text("নতুন স্টাডি গ্রুপ তৈরি করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newGroupName,
                                onValueChange = { newGroupName = it },
                                placeholder = { Text("যেমন: ঢাবি বি-ইউনিট স্কোয়াড") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("group_create_name_input")
                            )
                            Button(
                                onClick = {
                                    onCreateGroup(newGroupName.trim(), 35)
                                    newGroupName = ""
                                },
                                enabled = newGroupName.trim().length >= 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp).testTag("group_create_btn")
                            ) {
                                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("তৈরি")
                            }
                        }

                        Text("অথবা কোড দিয়ে বন্ধুদের গ্রুপে যোগ দিন", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { joinCode = it.uppercase().take(8) },
                                placeholder = { Text("৬ অক্ষরের কোড (যেমন AB12CD)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("group_join_code_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    onJoinGroup(joinCode.trim())
                                    joinCode = ""
                                },
                                enabled = joinCode.trim().length >= 4,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp).testTag("group_join_btn")
                            ) {
                                Text("যোগ দিন")
                            }
                        }
                    }
                }
            }

            if (groups.isEmpty()) {
                item {
                    BengaliEmptyState(
                        icon = Icons.Outlined.Groups,
                        title = "এখনো কোনো স্টাডি গ্রুপে যুক্ত হননি",
                        subtitle = "বন্ধুদের নিয়ে একটি গ্রুপ তৈরি করুন অথবা জয়েন কোড দিয়ে ঢুকে পড়ার ঘণ্টা ও MCQ স্কোরে প্রতিযোগিতা শুরু করুন।"
                    )
                }
            } else {
                items(groups, key = { it.id }) { group ->
                    val members = remember(group.memberStatsJson, group.memberUids) {
                        val obj = runCatching { JSONObject(group.memberStatsJson.ifBlank { "{}" }) }.getOrDefault(JSONObject())
                        group.memberUids.map { uid ->
                            val mObj = obj.optJSONObject(uid)
                            Triple(
                                uid,
                                mObj?.optString("name", "শিক্ষার্থী").orEmpty().ifBlank { "শিক্ষার্থী" },
                                (mObj?.optInt("focusMin", 0) ?: 0) to (mObj?.optInt("mcqSolved", 0) ?: 0)
                            )
                        }.sortedByDescending { it.third.first * 2 + it.third.second }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "কোড: ${group.joinCode} • সদস্য: ${group.memberUids.size}/১০",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onSyncMyStats(group) }) {
                                        Icon(Icons.Outlined.Sync, contentDescription = "আমার স্কোর আপডেট করুন", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    if (group.creatorUid == myUid) {
                                        IconButton(onClick = { onDeleteGroup(group.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "গ্রুপ মুছুন", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }

                            members.forEachIndexed { idx, (uid, name, stats) ->
                                val (focusMin, mcqSolved) = stats
                                val hrs = String.format(Locale.US, "%.1f", focusMin / 60.0)
                                Surface(
                                    color = if (uid == myUid) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        ) {
                                            Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = if (uid == myUid) "$name (আপনি)" else name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${hrs}h • ${mcqSolved} MCQ",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
