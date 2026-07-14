package com.example.myapplication.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.local.WeightEntry
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightTrackerScreen(
    userId: String,
    viewModel: WeightViewModel,
    onBack: () -> Unit
) {
    val history by viewModel.weightHistory.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var weightInput by remember { mutableStateOf("") }

    LaunchedEffect(userId) {
        viewModel.loadWeightHistory(userId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("体重追踪", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加记录", tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFF8F8F8))
        ) {
            // 1. 体重趋势图 (商用感核心)
            if (history.isNotEmpty()) {
                WeightTrendCard(history.reversed())
            }

            // 2. 历史列表
            Text(
                text = "历史记录",
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            if (history.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无记录，快去开启第一步吧", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(history) { entry ->
                        WeightHistoryItem(entry)
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("记录体重") },
            text = {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text("当前体重 (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val w = weightInput.toFloatOrNull()
                    if (w != null) {
                        viewModel.addWeight(userId, w)
                        weightInput = ""
                        showDialog = false
                    }
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("取消") }
            }
        )
    }
}

@Composable
fun WeightTrendCard(history: List<WeightEntry>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("体重趋势", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Gray)
            val latest = history.lastOrNull()?.weight ?: 0f
            Text(text = "$latest kg", fontSize = 28.sp, fontWeight = FontWeight.Black)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            val primaryColor = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)) {
                if (history.size < 2) return@Canvas
                
                val maxW = history.maxOf { it.weight }
                val minW = history.minOf { it.weight }
                val range = (maxW - minW).coerceAtLeast(1f)
                
                val width = size.width
                val height = size.height
                val stepX = width / (history.size - 1)
                
                val path = Path()
                history.forEachIndexed { index, entry ->
                    val x = index * stepX
                    val y = height - ((entry.weight - minW) / range * height)
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(primaryColor, radius = 4.dp.toPx(), center = Offset(x, y))
                }
                drawPath(path, primaryColor, style = Stroke(width = 3.dp.toPx()))
            }
        }
    }
}

@Composable
fun WeightHistoryItem(entry: WeightEntry) {
    val date = SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = date, fontSize = 12.sp, color = Color.Gray)
                Text(text = "体重记录", fontWeight = FontWeight.Bold)
            }
            Text(
                text = "${entry.weight} kg",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
