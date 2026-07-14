package com.example.myapplication.ui.cart

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.data.local.Address
import com.example.myapplication.data.local.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    viewModel: CartViewModel,
    userProfile: UserProfile,
    addresses: List<Address>,
    onBack: () -> Unit,
    onNavigateToAddresses: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val sheetState = rememberModalBottomSheetState()
    var showAddressSheet by remember { mutableStateOf(false) }
    
    var selectedAddress by remember(addresses) { 
        mutableStateOf(addresses.find { it.isDefault } ?: addresses.firstOrNull()) 
    }
    
    var paymentMethod by remember { mutableStateOf("支付宝") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("确认订单", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF8F8F8))
                    .verticalScroll(scrollState)
            ) {
                AddressSection(selectedAddress) {
                    if (addresses.isEmpty()) {
                        onNavigateToAddresses()
                    } else {
                        showAddressSheet = true
                    }
                }

                OrderItemsSection(uiState.items)

                NutritionSummaryCard(uiState.totalCalories, uiState.totalProtein)

                PaymentMethodSection(paymentMethod) { paymentMethod = it }

                Spacer(modifier = Modifier.height(100.dp))
            }

            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                shadowElevation = 16.dp,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).navigationBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("实付款", fontSize = 12.sp, color = Color.Gray)
                        Text("¥${"%.2f".format(uiState.totalPrice)}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }
                    Button(
                        onClick = { viewModel.checkout(selectedAddress, paymentMethod) },
                        modifier = Modifier.height(50.dp).width(160.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = selectedAddress != null && !uiState.isLoading
                    ) {
                        Text("立即支付", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // 模拟支付跳转弹窗 (针对支付宝/微信跳转体验)
    if (uiState.isPaying) {
        Dialog(
            onDismissRequest = { },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            Surface(
                modifier = Modifier.size(280.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = if (paymentMethod == "支付宝") Color(0xFF00A0E9) else Color(0xFF07C160)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "正在唤起${paymentMethod}...",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "支付完成后将自动返回",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }

    if (showAddressSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddressSheet = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxHeight(0.6f)) {
                Text("选择收货地址", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(addresses) { addr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    selectedAddress = addr
                                    showAddressSheet = false 
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedAddress?.id == addr.id, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("${addr.receiverName} ${addr.phoneNumber}", fontWeight = FontWeight.Medium)
                                Text(addr.detailAddress, fontSize = 13.sp, color = Color.Gray)
                            }
                        }
                        HorizontalDivider(color = Color(0xFFEEEEEE))
                    }
                }
                TextButton(onClick = { showAddressSheet = false; onNavigateToAddresses() }, modifier = Modifier.fillMaxWidth()) {
                    Text("+ 管理收货地址")
                }
            }
        }
    }

    if (uiState.orderSuccess) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDialog(); onBack() },
            icon = { Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(48.dp)) },
            title = { Text("支付成功") },
            text = { Text("您的订单已提交，正在同步至后端系统。") },
            confirmButton = {
                Button(onClick = { viewModel.dismissDialog(); onBack() }) { Text("完成") }
            }
        )
    }

    if (uiState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("支付提示") },
            text = { Text(uiState.errorMessage!!) },
            confirmButton = { TextButton(onClick = { viewModel.clearError() }) { Text("我知道了") } }
        )
    }
}

@Composable
fun AddressSection(address: Address?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.padding(16.dp).fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                shape = CircleShape
            ) {
                Icon(Icons.Default.LocationOn, null, modifier = Modifier.padding(8.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (address != null) {
                    Text("${address.receiverName} ${address.phoneNumber}", fontWeight = FontWeight.Bold)
                    Text(address.detailAddress, fontSize = 13.sp, color = Color.Gray)
                } else {
                    Text("请选择收货地址", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color.LightGray)
        }
    }
}

@Composable
fun OrderItemsSection(items: List<com.example.myapplication.data.local.CartItem>) {
    Card(
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("商品清单", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
            items.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${item.mealName} x${item.quantity}", fontSize = 14.sp)
                    Text("¥${"%.2f".format(item.price * item.quantity)}", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun NutritionSummaryCard(calories: Int, protein: Int) {
    Card(
        modifier = Modifier.padding(16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceAround) {
            NutritionInfo("总热量", "$calories kcal")
            NutritionInfo("总蛋白", "${protein}g")
        }
    }
}

@Composable
fun NutritionInfo(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PaymentMethodSection(current: String, onSelect: (String) -> Unit) {
    Card(
        modifier = Modifier.padding(16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("支付方式", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            val methods = listOf(
                "支付宝" to Color(0xFF00A0E9),
                "微信支付" to Color(0xFF07C160),
                "会员余额" to Color(0xFFFF9800)
            )
            methods.forEach { (method, color) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(method) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = current == method, onClick = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.size(24.dp).background(color.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when(method) {
                                "支付宝" -> Icons.Default.AccountBalanceWallet
                                "微信支付" -> Icons.Default.ChatBubble
                                else -> Icons.Default.AccountBalance
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = color
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(method, modifier = Modifier.weight(1f))
                    if (method == "会员余额") {
                        Text("推荐", fontSize = 10.sp, color = Color.Red, modifier = Modifier.padding(end = 4.dp))
                    }
                }
                if (method != methods.last().first) HorizontalDivider(color = Color(0xFFF5F5F5))
            }
        }
    }
}
