package com.example.myapplication.ui.onboarding

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.local.UserProfile
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel, onComplete: () -> Unit) {
    val profile by viewModel.userProfile.collectAsState()
    val error by viewModel.error.collectAsState()
    val scope = rememberCoroutineScope()
    // 增加到 4 步：基本信息、身体数据、生活习惯、设定目标
    val pagerState = rememberPagerState(pageCount = { 4 })
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(error) {
        if (error != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Scaffold(
        bottomBar = {
            Column {
                AnimatedVisibility(
                    visible = error != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(error ?: "", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(4) { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(modifier = Modifier.size(if (isSelected) 24.dp else 8.dp, 8.dp).clip(CircleShape).background(if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.5f)))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (pagerState.currentPage > 0) {
                            OutlinedButton(
                                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                                modifier = Modifier.size(56.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                            }
                        }
                        
                        Button(
                            onClick = {
                                viewModel.clearError()
                                if (pagerState.currentPage < 3) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                } else {
                                    viewModel.validateAndSave(onComplete)
                                }
                            },
                            modifier = Modifier.height(56.dp).width(if (pagerState.currentPage == 3) 140.dp else 64.dp),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            if (pagerState.currentPage == 3) {
                                Text("开启之旅", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            userScrollEnabled = false 
        ) { page ->
            when (page) {
                0 -> StepBasicInfo(profile, viewModel)
                1 -> StepBodyData(profile, viewModel)
                2 -> StepLifestyle(profile, viewModel)
                3 -> StepSetGoals(profile, viewModel)
            }
        }
    }
}

@Composable
fun StepBasicInfo(profile: UserProfile, viewModel: OnboardingViewModel) {
    Column(modifier = Modifier.padding(32.dp).fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("Personalize", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("怎么称呼您？", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
        
        OutlinedTextField(
            value = profile.name,
            onValueChange = { viewModel.updateName(it) },
            label = { Text("输入您的昵称") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        Text("性别", fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("男", "女").forEach { gender ->
                val isSelected = profile.gender == gender
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.updateGender(gender) },
                    label = { Text(gender, modifier = Modifier.padding(horizontal = 12.dp)) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}

@Composable
fun StepBodyData(profile: UserProfile, viewModel: OnboardingViewModel) {
    Column(modifier = Modifier.padding(32.dp).fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("Body Stats", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("构建健康基准", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp))
        
        Spacer(modifier = Modifier.height(32.dp))
        OutlinedTextField(
            value = profile.age,
            onValueChange = { viewModel.updateAge(it) },
            label = { Text("年龄") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = profile.height,
                onValueChange = { viewModel.updateHeight(it) },
                label = { Text("身高 (cm)") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = profile.weight,
                onValueChange = { viewModel.updateWeight(it) },
                label = { Text("体重 (kg)") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        
        if (profile.bmi > 0) {
            Text(
                text = "预估 BMI: ${"%.1f".format(profile.bmi)}",
                modifier = Modifier.padding(top = 16.dp),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StepLifestyle(profile: UserProfile, viewModel: OnboardingViewModel) {
    Column(modifier = Modifier.padding(32.dp).fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("Lifestyle", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("活动强度", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
        
        val levels = listOf("低" to "久坐办公", "中等" to "偶尔运动", "高" to "频繁健身")
        levels.forEach { (level, desc) ->
            val isSelected = profile.activityLevel == level
            Surface(
                onClick = { viewModel.updateActivityLevel(level) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF8F8F8)
            ) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(level, fontWeight = FontWeight.Bold)
                        Text(desc, fontSize = 12.sp, color = Color.Gray)
                    }
                    RadioButton(selected = isSelected, onClick = null)
                }
            }
        }
    }
}

@Composable
fun StepSetGoals(profile: UserProfile, viewModel: OnboardingViewModel) {
    Column(modifier = Modifier.padding(32.dp).fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("Objectives", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("核心目标", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
        
        val goals = listOf("减脂", "增肌", "维持健康")
        goals.forEach { goal ->
            val isSelected = profile.goal == goal
            Surface(
                onClick = { viewModel.updateGoal(goal) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFFF8F8F8)
            ) {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(goal, fontWeight = FontWeight.Bold, color = if(isSelected) Color.White else Color.Black, fontSize = 18.sp)
                }
            }
        }
    }
}
