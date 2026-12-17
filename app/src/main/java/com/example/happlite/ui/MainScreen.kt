package com.example.happlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.happlite.core.ProxyNode
import com.example.happlite.core.SingBoxConfigGenerator
import com.example.happlite.core.SubscriptionFetcher
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    isConnected: Boolean,
    onConnectClick: (configJson: String) -> Unit,
    onDisconnectClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Вставьте ссылку-подписку или ключ") }
    var nodes by remember { mutableStateOf<List<ProxyNode>>(emptyList()) }
    var selectedIndex by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }

    val bgColor = Color(0xFF0E1015)
    val cardColor = Color(0xFF171A21)
    val accentColor = if (isConnected) Color(0xFF22C55E) else Color(0xFF3B82F6)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "HappLite",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp)
        )

        Box(
            modifier = Modifier
                .size(144.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f))
                .clickable(enabled = !isLoading) {
                    if (isConnected) {
                        onDisconnectClick()
                        statusMessage = "Отключено"
                    } else {
                        val activeNode = nodes.getOrNull(selectedIndex)
                        if (activeNode != null) {
                            val config = SingBoxConfigGenerator.buildFullConfig(activeNode)
                            statusMessage = "Подключение: ${activeNode.name}"
                            onConnectClick(config)
                        } else {
                            scope.launch {
                                isLoading = true
                                statusMessage = "Загрузка подписки..."
                                SubscriptionFetcher.loadNodes(input)
                                    .onSuccess { list ->
                                        nodes = list
                                        selectedIndex = 0
                                        val config = SingBoxConfigGenerator.buildFullConfig(list[0])
                                        statusMessage = "Найдено серверов: ${list.size}"
                                        onConnectClick(config)
                                    }
                                    .onFailure { err ->
                                        statusMessage = err.message ?: "Ошибка загрузки"
                                    }
                                isLoading = false
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isConnected) "СТОП" else "СТАРТ",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (isConnected) "Подключено: ${nodes.getOrNull(selectedIndex)?.name ?: "VPN"}" else statusMessage,
            color = Color(0xFF9CA3AF),
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("https://подписка или vless://") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardColor,
                    unfocusedContainerColor = cardColor,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        statusMessage = "Обновление..."
                        SubscriptionFetcher.loadNodes(input)
                            .onSuccess { list ->
                                nodes = list
                                selectedIndex = 0
                                statusMessage = "Загружено серверов: ${list.size}"
                            }
                            .onFailure { err ->
                                statusMessage = err.message ?: "Ошибка"
                            }
                        isLoading = false
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(54.dp)
            ) {
                Text("OK")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(nodes) { index, node ->
                val isSelected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFF1F2937) else cardColor)
                        .clickable { selectedIndex = index }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = node.name,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = node.protocol,
                        color = if (isSelected) Color(0xFF22C55E) else Color(0xFF60A5FA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
