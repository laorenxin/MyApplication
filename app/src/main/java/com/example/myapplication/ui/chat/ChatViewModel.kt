package com.example.myapplication.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.*
import com.example.myapplication.data.local.ChatMessageEntity
import com.example.myapplication.data.local.Meal
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.data.remote.ChatRequest
import com.example.myapplication.data.remote.ChatMessage
import com.example.myapplication.util.AnalyticsHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class ChatMessageItem {
    data class UserMessage(val text: String) : ChatMessageItem()
    data class AiMessage(
        val text: String, 
        val recommendations: List<Meal> = emptyList(),
        val isExpertAdvice: Boolean = false
    ) : ChatMessageItem()
}

data class ChatUiState(
    val messages: List<ChatMessageItem> = emptyList(),
    val isLoading: Boolean = false,
    val todayCalories: Int = 0,
    val targetCalories: Int = 2000,
    val isVip: Boolean = false,
    val showOrderSuccess: Boolean = false,
    val errorMessage: String? = null
)

class ChatViewModel(
    private val dietRepository: DietRepository,
    private val orderRepository: OrderRepository,
    private val addressRepository: AddressRepository,
    private val chatRepository: ChatRepository,
    private val userPrefs: UserPreferencesRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState

    init {
        observeUserProfileAndHistory()
        // 确保数据库有数据
        viewModelScope.launch {
            dietRepository.preseedDatabase()
        }
    }

    private fun observeUserProfileAndHistory() {
        viewModelScope.launch {
            userPrefs.userProfileFlow.collect { profile ->
                _uiState.update { it.copy(
                    targetCalories = profile.suggestedDailyCalories,
                    isVip = profile.isPremium
                ) }
                
                if (profile.userId.isNotEmpty()) {
                    loadPersistentHistory(profile.userId)
                }
            }
        }
    }

    private fun loadPersistentHistory(userId: String) {
        viewModelScope.launch {
            chatRepository.getMessagesForUser(userId).collect { entities ->
                if (entities.isEmpty()) {
                    _uiState.update { it.copy(
                        messages = listOf(ChatMessageItem.AiMessage("您好！我是您的智能营养管家。基于您的健康目标，我可以为您定制今日食谱。"))
                    ) }
                    return@collect
                }

                val items = entities.map { entity ->
                    if (entity.role == "user") {
                        ChatMessageItem.UserMessage(entity.content)
                    } else {
                        val meals = if (entity.recommendationIds.isNotEmpty()) {
                            val ids = entity.recommendationIds.split(",").mapNotNull { it.toIntOrNull() }
                            // 实时从库里捞，确保数据一致
                            val allMeals = dietRepository.getAllMeals()
                            ids.mapNotNull { id -> allMeals.find { it.id == id } }
                        } else emptyList()
                        
                        ChatMessageItem.AiMessage(
                            text = entity.content,
                            recommendations = meals,
                            isExpertAdvice = _uiState.value.isVip
                        )
                    }
                }
                _uiState.update { it.copy(messages = items) }
            }
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        
        viewModelScope.launch {
            val profile = userPrefs.userProfileFlow.first()
            
            // 1. 本地立即显示用户消息
            chatRepository.saveMessage(profile.userId, "user", text)
            _uiState.update { it.copy(isLoading = true) }

            try {
                // 2. 核心：通过 AI 提取意图并推荐
                val systemRole = if (profile.isPremium) "你是一位资深私人营养专家。" else "你是一位亲切的健康助手。"
                val prompt = "$systemRole 用户咨询：$text。请提供专业且亲切的回复（100字内）。"
                
                val response = dietRepository.getAiService().getDietIntent(
                    token = dietRepository.getApiKey(),
                    request = ChatRequest(
                        model = "qwen3.7-max",
                        messages = listOf(ChatMessage(role = "user", content = prompt))
                    )
                )
                
                val aiContent = response.choices.firstOrNull()?.message?.content ?: "管家刚才走神了，请稍后再试。"
                
                // 3. 智能推荐逻辑：根据关键词搜索餐品
                val allMeals = dietRepository.getAllMeals()
                val recommendations = when {
                    text.contains("减脂") || text.contains("瘦") -> allMeals.filter { it.category == "减脂" }
                    text.contains("增肌") || text.contains("蛋白") -> allMeals.filter { it.category == "增肌" }
                    text.contains("低碳") || text.contains("糖") -> allMeals.filter { it.category == "低碳" }
                    else -> allMeals.shuffled().take(3)
                }.take(3)

                val recIds = recommendations.joinToString(",") { it.id.toString() }

                // 4. 持久化到本地数据库，UI 会通过 Flow 自动更新
                chatRepository.saveMessage(profile.userId, "assistant", aiContent, recIds)
                
                _uiState.update { it.copy(isLoading = false) }
                
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "AI调用失败", e)
                val detail = "AI失败: ${e.javaClass.simpleName}: ${e.message}"
                _uiState.update { it.copy(isLoading = false, errorMessage = detail) }
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            val profile = userPrefs.userProfileFlow.first()
            chatRepository.clearHistory(profile.userId)
        }
    }

    fun placeOrder(meal: Meal) {
        viewModelScope.launch {
            val profile = userPrefs.userProfileFlow.first()
            val addresses = addressRepository.getAddressesForUser(profile.userId).first()
            val defaultAddr = addresses.find { it.isDefault } ?: addresses.firstOrNull()

            if (defaultAddr == null) {
                _uiState.update { it.copy(errorMessage = "请先设置收货地址") }
                return@launch
            }

            orderRepository.placeOrder(
                userId = profile.userId,
                mealName = meal.name,
                price = meal.price,
                calories = meal.calories,
                protein = meal.protein,
                address = "${defaultAddr.receiverName} ${defaultAddr.detailAddress}",
                paymentMethod = "会员支付"
            )
            _uiState.update { it.copy(showOrderSuccess = true) }
        }
    }

    fun dismissSuccessDialog() = _uiState.update { it.copy(showOrderSuccess = false) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }
}
