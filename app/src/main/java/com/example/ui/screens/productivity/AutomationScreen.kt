package com.example.ui.screens.productivity

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.database.AutomationLogEntity
import com.example.core.database.AutomationRuleEntity
import com.example.domain.model.AutomationActionType
import com.example.domain.model.AutomationTriggerType
import com.example.domain.model.FormatUtils
import com.example.ui.theme.TygramEmptyState
import com.example.ui.theme.TygramNoticeBanner
import com.example.ui.theme.TygramPrimaryButton
import com.example.ui.theme.TygramTheme
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationScreen(
    rules: List<AutomationRuleEntity>,
    logs: List<AutomationLogEntity>,
    onBack: () -> Unit,
    onSaveRule: (AutomationRuleEntity) -> Unit,
    onToggleRule: (AutomationRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit,
    onClearLogs: () -> Unit,
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("RULES") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            if (tab == "RULES") {
                FloatingActionButton(
                    onClick = { showCreateSheet = true },
                    containerColor = TygramTheme.colors.accentBlue,
                    contentColor = Color.White,
                    shape = CircleShape,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create automation rule")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("Automation Engine", style = MaterialTheme.typography.headlineMedium)
                }
                if (tab == "LOGS" && logs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) { Text("Clear Logs") }
                }
            }

            TygramNoticeBanner(
                text = "Local-first rules run when messages or posts are processed inside Tygram within Android background execution limits.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = tab == "RULES", onClick = { tab = "RULES" }, label = { Text("Rules (${rules.size})") })
                FilterChip(selected = tab == "LOGS", onClick = { tab = "LOGS" }, label = { Text("History (${logs.size})") })
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (tab == "RULES") {
                    if (rules.isEmpty()) {
                        item(key = "empty_rules") {
                            TygramEmptyState(
                                icon = Icons.Outlined.AutoMode,
                                title = "No automation rules yet",
                                subtitle = "Automatically bookmark keywords, apply local labels, or create reminders.",
                            )
                        }
                    } else {
                        items(rules, key = { it.id }) { rule ->
                            val trigLabel = AutomationTriggerType.entries.find { it.name == rule.triggerType }?.label ?: rule.triggerType
                            val actLabel = AutomationActionType.entries.find { it.name == rule.actionType }?.label ?: rule.actionType
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(rule.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        Switch(checked = rule.isEnabled, onCheckedChange = { onToggleRule(rule) })
                                    }
                                    Text(
                                        text = "When: $trigLabel (${rule.triggerValue})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Then: $actLabel → ${rule.actionValue}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TygramTheme.colors.accentBlue,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Executed ${rule.executionCount}x" +
                                                if (rule.lastTriggeredAt > 0) " · Last ${FormatUtils.relativeTime(rule.lastTriggeredAt)}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete rule")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (logs.isEmpty()) {
                        item(key = "empty_logs") {
                            TygramEmptyState(
                                icon = Icons.Outlined.AutoMode,
                                title = "No execution history",
                                subtitle = "Send a message containing 'checklist' to see your rule fire in real time.",
                            )
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(log.ruleName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            FormatUtils.relativeTime(log.timestamp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        log.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (log.isError) TygramTheme.colors.accentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        var name by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf(AutomationTriggerType.KEYWORD_CONTAINS) }
        var triggerVal by remember { mutableStateOf("urgent") }
        var action by remember { mutableStateOf(AutomationActionType.CREATE_REMINDER) }
        var actionVal by remember { mutableStateOf("Priority") }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("New Automation Rule", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Text("Trigger", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AutomationTriggerType.entries.forEach { t ->
                        FilterChip(selected = trigger == t, onClick = { trigger = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(
                    value = triggerVal,
                    onValueChange = { triggerVal = it },
                    label = { Text("Trigger Match Value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Text("Action", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AutomationActionType.entries.forEach { a ->
                        FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a.label) })
                    }
                }
                OutlinedTextField(
                    value = actionVal,
                    onValueChange = { actionVal = it },
                    label = { Text("Action Parameter (label / collection)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                TygramPrimaryButton(
                    text = "Save Rule",
                    enabled = name.trim().isNotBlank() && triggerVal.trim().isNotBlank(),
                    onClick = {
                        showCreateSheet = false
                        onSaveRule(
                            AutomationRuleEntity(
                                id = "rule_${UUID.randomUUID().toString().take(8)}",
                                name = name.trim(),
                                triggerType = trigger.name,
                                triggerValue = triggerVal.trim(),
                                actionType = action.name,
                                actionValue = actionVal.trim(),
                            )
                        )
                    },
                )
            }
        }
    }
}
