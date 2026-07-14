package com.example.myapplication.ui.profile

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.local.WaterEntry
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterTrackerScreen(
    userId: String,
    viewModel: WaterViewModel,
    onBack: () -> Unit
) {
    val history by viewModel.todayWaterHistory.collectAsState()
    val totalAmount = history.sumOf { it.amountMl }
    val targetAmount = 2000 
    val context = LocalContext.current

    LaunchedEffect(userId) {
        viewModel.loadTodayWater(userId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("今日饮水目标", fontWeight = FontWeight.Black) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFF8FCFF)) 
        ) {
            WaterGoalPanel(totalAmount, targetAmount)

            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                QuickAddCard(amount = 250, label = "小杯水", modifier = Modifier.weight(1f)) {
                    viewModel.addWater(userId, 250)
                    Toast.makeText(context, "补充 250ml 水分", Toast.LENGTH_SHORT).show()
                }
                QuickAddCard(amount = 500, label = "大瓶装", modifier = Modifier.weight(1f)) {
                    viewModel.addWater(userId, 500)
                    Toast.makeText(context, "补充 500ml 水分", Toast.LENGTH_SHORT).show()
                }
            }

            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                color = Color.White,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("饮水日志", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.DarkGray)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (history.isEmpty()) {
                        EmptyWaterState()
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(history.reversed()) { entry ->
                                WaterHistoryRow(entry)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WaterGoalPanel(current: Int, target: Int) {
    val progress = (current.toFloat() / target).coerceIn(0f, 1.2f)
    
    Card(
        modifier = Modifier.padding(16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFE3F2FD),
                    strokeWidth = 12.dp,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                CircularProgressIndicator(
                    progress = { progress.coerceAtMost(1f) },
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF2196F3),
                    strokeWidth = 12.dp,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.WaterDrop, null, tint = Color(0xFF2196F3), modifier = Modifier.size(32.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(text = "$current", fontSize = 36.sp, fontWeight = FontWeight.Black)
                        Text(text = " ml", fontSize = 14.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Text(text = "目标: $target ml", fontSize = 12.sp, color = Color.Gray)
                }
            }
            
            if (progress >= 1f) {
                Text(
                    text = "🏆 目标达成！身体水分充盈",
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
    }
}

@Composable
fun QuickAddCard(amount: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable { onClick() },
        color = if (amount == 250) Color(0xFFE3F2FD) else Color(0xFFBBDEFB),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.LocalDrink, null, tint = Color(0xFF1976D2))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "+$amount ml", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0D47A1))
            Text(text = label, fontSize = 11.sp, color = Color(0xFF0D47A1).copy(alpha = 0.7f))
        }
    }
}

@Composable
fun WaterHistoryRow(entry: WaterEntry) {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(8.dp), color = Color(0xFF2196F3), shape = CircleShape) {}
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = "饮水 $time", fontSize = 15.sp, color = Color.DarkGray)
        }
        Text(text = "+${entry.amountMl} ml", fontWeight = FontWeight.Bold, color = Color(0xFF1976D2))
    }
}

@Composable
fun EmptyWaterState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("💧", fontSize = 40.sp)
        Text("今天还没喝水哦，快喝一杯吧", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
    }
}
