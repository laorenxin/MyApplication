package com.example.myapplication.ui.discovery

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.data.local.Meal
import com.example.myapplication.ui.common.OrderSuccessDialog
import com.example.myapplication.ui.common.PremiumMealCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    viewModel: DiscoveryViewModel,
    onMealClick: (Int) -> Unit,
    onOrderClick: (Meal) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            Surface(shadowElevation = 8.dp) {
                Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                    CenterAlignedTopAppBar(
                        title = { Text("探索健康美食", fontWeight = FontWeight.Black) }
                    )
                    
                    // 1. 搜索框
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        placeholder = { Text("搜索菜名、分类...", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, null)
                                }
                            }
                        },
                        shape = RoundedCornerShape(30.dp),
                        singleLine = true
                    )

                    // 2. 搜索历史 (如果有)
                    if (uiState.searchQuery.isEmpty() && uiState.searchHistory.isNotEmpty()) {
                        SearchHistoryRow(uiState.searchHistory, { viewModel.updateSearchQuery(it) }, { viewModel.clearHistory() })
                    }

                    // 3. 分类与排序行
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.categories) { category ->
                                FilterChip(
                                    selected = uiState.selectedCategory == category,
                                    onClick = { 
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.selectCategory(category) 
                                    },
                                    label = { Text(category) },
                                    shape = RoundedCornerShape(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        IconButton(onClick = { showFilterSheet = true }) {
                            Icon(Icons.Default.FilterList, "筛选", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    SortingBar(uiState.sortOrder) { viewModel.updateSortOrder(it) }
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.padding(padding).fillMaxSize().background(Color(0xFFFBFBFB))
        ) {
            if (uiState.isLoading && !uiState.isRefreshing) {
                LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(5) { ShimmerItem() }
                }
            } else if (uiState.meals.isEmpty()) {
                EmptySearchState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { PromotionBanner() }

                    items(uiState.meals) { meal ->
                        PremiumMealCard(
                            meal = meal,
                            onClick = { onMealClick(meal.id) },
                            onOrder = { 
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOrderClick(meal) 
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(meal) }
                        )
                    }
                }
            }
        }
    }

    // 高级筛选底边栏
    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            FilterSheetContent { showFilterSheet = false }
        }
    }

    if (uiState.showOrderSuccess) {
        OrderSuccessDialog(onDismiss = { viewModel.dismissSuccessDialog() })
    }
}

@Composable
fun FilterSheetContent(onApply: () -> Unit) {
    Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
        Text("高级筛选", fontSize = 20.sp, fontWeight = FontWeight.Black)
        Spacer(modifier = Modifier.height(24.dp))
        
        Text("热量范围 (kcal)", fontWeight = FontWeight.Bold)
        var calorieRange by remember { mutableStateOf(0f..1000f) }
        RangeSlider(
            value = calorieRange,
            onValueChange = { calorieRange = it },
            valueRange = 0f..1000f,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Text("${calorieRange.start.toInt()} - ${calorieRange.endInclusive.toInt()} kcal", fontSize = 12.sp, color = Color.Gray)
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(
            onClick = onApply,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("应用筛选")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun SortingBar(selectedOrder: String, onOrderChange: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val options = listOf("id" to "推荐", "price_asc" to "价格", "rating" to "好评")
        options.forEach { (key, label) ->
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selectedOrder == key) FontWeight.Bold else FontWeight.Normal,
                color = if (selectedOrder == key) MaterialTheme.colorScheme.primary else Color.Gray,
                modifier = Modifier.clickable { onOrderChange(key) }
            )
        }
    }
}

@Composable
fun SearchHistoryRow(history: List<String>, onSelect: (String) -> Unit, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.History, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
        Spacer(modifier = Modifier.width(8.dp))
        LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(history) { term ->
                SuggestionChip(onClick = { onSelect(term) }, label = { Text(term, fontSize = 11.sp) })
            }
        }
        Text("清空", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.clickable { onClear() })
    }
}

@Composable
fun PromotionBanner() {
    val banners = listOf("https://images.unsplash.com/photo-1490645935967-10de6ba17061?q=80&w=800", "https://images.unsplash.com/photo-1504674900247-0877df9cc836?q=80&w=800")
    val pagerState = rememberPagerState(pageCount = { banners.size })
    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(24.dp))) { page ->
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(model = banners[page], contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))))
            Text(text = if (page == 0) "定制化营养餐单" else "首单立减15元", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart).padding(20.dp), fontSize = 16.sp)
        }
    }
}

@Composable
fun EmptySearchState() {
    Column(modifier = Modifier.fillMaxSize().padding(top = 100.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🔍", fontSize = 50.sp)
        Text("未匹配到结果", fontWeight = FontWeight.Bold, color = Color.Gray)
    }
}

@Composable
fun ShimmerItem() {
    val transition = rememberInfiniteTransition(label = "")
    val alpha by transition.animateFloat(initialValue = 0.3f, targetValue = 0.6f, animationSpec = infiniteRepeatable(animation = tween(1000), repeatMode = RepeatMode.Reverse), label = "")
    Box(modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(24.dp)).background(Color.LightGray.copy(alpha = alpha)))
}
