package com.example.myapplication.ui.order_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.local.Order
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    viewModel: OrderDetailViewModel,
    orderId: Int,
    onBack: () -> Unit
) {
    val order by viewModel.order.collectAsState()

    LaunchedEffect(orderId) {
        viewModel.loadOrder(orderId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("订单详情", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        order?.let { o ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(Color(0xFFF8F8F8))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. 状态卡片
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = o.status, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                            Text(text = "订单编号: #${o.id}", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }

                // 2. 进度追踪 (修正了状态名以匹配 Repository)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        OrderTrackingSteps(o.status)
                    }
                }

                // 3. 评价区域 (仅在已送达后显示)
                if (o.status == "已送达") {
                    RatingCard(
                        currentRating = o.rating,
                        onRate = { viewModel.rateOrder(o.id, it) }
                    )
                }

                // 4. 详细信息
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("配送信息", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                        DetailItem("餐品名称", o.mealName)
                        DetailItem("支付方式", o.paymentMethod)
                        DetailItem("下单时间", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(o.timestamp)))
                        DetailItem("收货地址", o.address)
                        HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("合计实付", fontWeight = FontWeight.Bold)
                            Text("¥${"%.2f".format(o.price)}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                        }
                    }
                }
            }
        } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Composable
fun OrderTrackingSteps(currentStatus: String) {
    // 状态需与 OrderRepository 保持严格一致
    val steps = listOf("已支付", "厨房制作中", "骑手配送中", "已送达")
    val currentIndex = steps.indexOf(currentStatus).takeIf { it != -1 } ?: 0

    Column(modifier = Modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (index <= currentIndex) MaterialTheme.colorScheme.primary else Color(0xFFEEEEEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (index < currentIndex) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp), tint = Color.White)
                        } else {
                            Box(modifier = Modifier.size(8.dp).background(if (index == currentIndex) Color.White else Color.Transparent, CircleShape))
                        }
                    }
                    if (index < steps.size - 1) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(30.dp)
                                .background(if (index < currentIndex) MaterialTheme.colorScheme.primary else Color(0xFFEEEEEE))
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = step,
                        fontWeight = if (index == currentIndex) FontWeight.Bold else FontWeight.Normal,
                        color = if (index <= currentIndex) MaterialTheme.colorScheme.onSurface else Color.Gray,
                        fontSize = 14.sp
                    )
                    if (index == currentIndex) {
                        Text(
                            text = when(step) {
                                "已支付" -> "等待厨房接单"
                                "厨房制作中" -> "厨师正在精心准备您的美味"
                                "骑手配送中" -> "骑手正在火速赶往您的地址"
                                "已送达" -> "感谢您的支持，请评价"
                                else -> ""
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailItem(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, color = Color.Gray, fontSize = 13.sp)
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value, 
            fontWeight = FontWeight.Medium, 
            fontSize = 13.sp,
            modifier = Modifier.weight(1f), 
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

@Composable
fun RatingCard(currentRating: Int, onRate: (Int) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("您对本次服务的评价", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (i in 1..5) {
                    Icon(
                        imageVector = if (i <= currentRating) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = if (i <= currentRating) Color(0xFFFFC107) else Color(0xFFE0E0E0),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { onRate(i) }
                    )
                }
            }
            if (currentRating > 0) {
                Text(
                    text = "感谢您的反馈！",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
