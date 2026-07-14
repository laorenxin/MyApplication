package com.example.myapplication.ui.profile

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.OrderRepository
import com.example.myapplication.data.local.Order
import com.example.myapplication.data.local.UserProfile
import com.example.myapplication.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userPrefs: UserPreferencesRepository,
    orderRepository: OrderRepository,
    onNavigateToAddresses: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToWeight: () -> Unit,
    onNavigateToWater: () -> Unit,
    onOrderClick: (Int) -> Unit,
    onLogout: () -> Unit
) {
    val userProfileState by userPrefs.userProfileFlow.collectAsState(initial = UserProfile())
    val userId = userProfileState.userId
    
    val orders by if (userId.isNotEmpty()) {
        orderRepository.getAllOrdersFlow(userId).collectAsState(initial = emptyList())
    } else {
        remember { mutableStateOf(emptyList<Order>()) }
    }
    
    val scope = rememberCoroutineScope()

    // 统计今日数据
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
    }.timeInMillis
    val todayOrders = orders.filter { it.timestamp >= today }
    val totalCal = todayOrders.sumOf { it.calories }
    
    // 使用商用级模型计算的建议值
    val targetCal = userProfileState.suggestedDailyCalories

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("健康中心", fontWeight = FontWeight.Black) },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(Color(0xFFFBFBFB)),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. 个人卡片 (集成积分与会员)
            item { UserHeaderCard(userProfileState) }
            
            // 2. 核心体征 (BMI 仪表盘)
            item { 
                HealthStatsDashboard(userProfileState) 
            }

            // 3. 营养日报
            item {
                NutritionDashboard(
                    currentCal = totalCal,
                    targetCal = targetCal,
                    currentProtein = todayOrders.sumOf { it.protein },
                    targetProtein = (userProfileState.weight.toFloatOrNull() ?: 65f).toInt() * 2
                )
            }

            // 4. 功能网格 (商用精简版)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 0.5.dp
                ) {
                    Column {
                        FunctionRow(Icons.Default.Stars, "积分商城", { /* 积分兑换详情 */ }, trailing = "${userProfileState.points} pt")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                        FunctionRow(Icons.Default.LocationOn, "收货地址管理", onNavigateToAddresses)
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                        FunctionRow(Icons.Default.MonitorWeight, "体重趋势", onNavigateToWeight)
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                        FunctionRow(Icons.Default.WaterDrop, "饮水记录", onNavigateToWater)
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("最近订单", fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text("全部 >", fontSize = 12.sp, color = Color.Gray)
                }
            }

            if (orders.isEmpty()) {
                item { EmptyOrderState() }
            } else {
                items(orders.take(3)) { order ->
                    OrderCard(order = order, onClick = { onOrderClick(order.id) })
                }
            }

            item {
                TextButton(
                    onClick = { scope.launch { userPrefs.setLoginSession("", false); onLogout() } },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("退出当前账号", color = Color.Gray)
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun HealthStatsDashboard(profile: UserProfile) {
    val bmi = profile.bmi
    val bmiStatus = when {
        bmi <= 0 -> "数据未完善"
        bmi < 18.5 -> "偏瘦"
        bmi < 24 -> "健康"
        bmi < 28 -> "过重"
        else -> "肥胖"
    }
    val statusColor = when(bmiStatus) {
        "健康" -> MaterialTheme.colorScheme.primary
        "数据未完善" -> Color.Gray
        else -> Color(0xFFFF9800)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("BMI 指数", fontSize = 12.sp, color = Color.Gray)
                Text(text = if(bmi > 0) "%.1f".format(bmi) else "--", fontSize = 28.sp, fontWeight = FontWeight.Black)
            }
            Surface(
                color = statusColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = bmiStatus,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("建议摄入", fontSize = 12.sp, color = Color.Gray)
                Text(text = "${profile.suggestedDailyCalories} kcal", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun UserHeaderCard(profile: UserProfile) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, null, modifier = Modifier.size(36.dp), tint = Color.White)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = profile.name.ifEmpty { "健康管家用户" }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    // 会员勋章
                    Surface(color = Color(0xFFFFD700), shape = RoundedCornerShape(4.dp)) {
                        Text("GOLD", modifier = Modifier.padding(horizontal = 4.dp), fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color(0xFF5D4037))
                    }
                }
                Text(text = "目标：${profile.goal}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
fun FunctionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, 
    title: String, 
    onClick: () -> Unit,
    trailing: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        Spacer(modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(Icons.Default.ChevronRight, null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun NutritionDashboard(currentCal: Int, targetCal: Int, currentProtein: Int, targetProtein: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("今日摄入 vs 目标", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.DarkGray)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                NutritionGaugeItem("热量", currentCal, targetCal, "kcal", MaterialTheme.colorScheme.primary)
                NutritionGaugeItem("蛋白质", currentProtein, targetProtein, "g", Color(0xFF4CAF50))
            }
        }
    }
}

@Composable
fun NutritionGaugeItem(label: String, current: Int, target: Int, unit: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(75.dp)) {
            CircularProgressIndicator(progress = { 1f }, color = color.copy(alpha = 0.1f), strokeWidth = 6.dp)
            CircularProgressIndicator(
                progress = { if(target > 0) (current.toFloat()/target).coerceIn(0f,1f) else 0f }, 
                color = color, 
                strokeWidth = 6.dp, 
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "$current", fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text(text = unit, fontSize = 9.sp, color = Color.Gray)
            }
        }
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.DarkGray, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun OrderCard(order: Order, onClick: () -> Unit) {
    val date = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(order.timestamp))
    val statusColor = when(order.status) {
        "已支付" -> Color(0xFF2196F3)
        "厨房制作中" -> Color(0xFFFF9800)
        "骑手配送中" -> Color(0xFF9C27B0)
        "已送达" -> Color(0xFF4CAF50)
        else -> Color.Gray
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = order.mealName, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1)
                Surface(color = statusColor.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                    Text(text = order.status, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(text = date, fontSize = 12.sp, color = Color.Gray)
                Text(text = "¥${"%.2f".format(order.price)}", fontWeight = FontWeight.Black, fontSize = 17.sp)
            }
        }
    }
}

@Composable
fun EmptyOrderState() {
    Column(modifier = Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.ShoppingBag, null, tint = Color.LightGray, modifier = Modifier.size(40.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("暂无订单，开启第一顿健康餐吧", color = Color.Gray, fontSize = 13.sp)
    }
}
