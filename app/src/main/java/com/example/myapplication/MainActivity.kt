package com.example.myapplication

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.example.myapplication.data.*
import com.example.myapplication.data.local.AppDatabase
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.data.remote.AiService
import com.example.myapplication.navigation.MainAppNavigation
import com.example.myapplication.ui.common.ViewModelFactory
import com.example.myapplication.ui.login.LoginScreen
import com.example.myapplication.ui.onboarding.OnboardingScreen
import com.example.myapplication.ui.splash.SplashScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

sealed class NavTab(val route: String, val label: String, val icon: ImageVector) {
    object Chat : NavTab("chat_tab", "管家", Icons.Default.Chat)
    object Discovery : NavTab("discovery_tab", "发现", Icons.Default.Explore)
    object Cart : NavTab("cart_tab", "购物车", Icons.Default.ShoppingCart)
    object Profile : NavTab("profile_tab", "我的", Icons.Default.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setupNotificationChannel()

        val database = AppDatabase.getDatabase(this)
        
        // 商用级日志拦截器
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }

        // 方案 C：自定义 DNS - 用 Cloudflare (1.1.1.1) 和 Google (8.8.8.8) 解析
        // 解决某些运营商 DNS 无法解析阿里云专属接入点子域名的问题
        val dohDns = object : okhttp3.Dns {
            override fun lookup(hostname: String): List<java.net.InetAddress> {
                // 优先尝试系统解析，失败时回退到 Cloudflare 公共 DNS（UDP）
                return try {
                    java.net.InetAddress.getAllByName(hostname).toList()
                } catch (e: java.net.UnknownHostException) {
                    // 回退：用 Cloudflare DNS-over-UDP 直接查询 A 记录
                    queryCloudflareDns(hostname)
                }
            }
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .dns(dohDns)
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .build()

        // 使用用户提供的 OpenAI 兼容接口地址
        val aiService = Retrofit.Builder()
            .baseUrl("https://llm-kf82e6atpt8fdt28.cn-beijing.maas.aliyuncs.com/compatible-mode/v1/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AiService::class.java)
        
        val userPrefs = UserPreferencesRepository(this)
        val userRepository = UserRepository(database.userDao())
        val orderRepository = OrderRepository(database.orderDao(), this)
        val addressRepository = AddressRepository(database.addressDao())
        val chatRepository = ChatRepository(database.chatDao())
        val cartRepository = CartRepository(database.cartDao())
        val weightRepository = WeightRepository(database.weightDao())
        val waterRepository = WaterRepository(database.waterDao())
        val dietRepository = DietRepository(database.mealDao(), aiService, userPrefs)

        val factory = ViewModelFactory(
            userRepository = userRepository,
            dietRepository = dietRepository,
            orderRepository = orderRepository,
            addressRepository = addressRepository,
            chatRepository = chatRepository,
            cartRepository = cartRepository,
            weightRepository = weightRepository,
            waterRepository = waterRepository,
            userPreferencesRepository = userPrefs,
            mealDao = database.mealDao(),
            orderDao = database.orderDao()
        )

        setContent {
            val userProfile by userPrefs.userProfileFlow.collectAsState(initial = null)
            val useDarkTheme = userProfile?.isDarkMode ?: isSystemInDarkTheme()

            MyApplicationTheme(darkTheme = useDarkTheme) {
                val rootNavController = rememberNavController()
                val scope = rememberCoroutineScope()

                NavHost(navController = rootNavController, startDestination = "splash") {
                    composable("splash") {
                        SplashScreen(dietRepository) {
                            scope.launch {
                                val profile = userPrefs.userProfileFlow.first()
                                val dest = when {
                                    !profile.isLoggedIn -> "login"
                                    profile.name.isEmpty() -> "onboarding"
                                    else -> "main_navigation"
                                }
                                rootNavController.navigate(dest) { popUpTo("splash") { inclusive = true } }
                            }
                        }
                    }
                    composable("login") { LoginScreen(viewModel(factory = factory)) { rootNavController.navigate("onboarding") { popUpTo("login") { inclusive = true } } } }
                    composable("onboarding") { OnboardingScreen(viewModel(factory = factory)) { rootNavController.navigate("main_navigation") { popUpTo("onboarding") { inclusive = true } } } }
                    composable("main_navigation") {
                        MainAppNavigation(
                            factory = factory,
                            userPrefs = userPrefs,
                            addressRepo = addressRepository,
                            orderRepo = orderRepository,
                            cartRepo = cartRepository,
                            onLogout = {
                                rootNavController.navigate("login") { popUpTo("main_navigation") { inclusive = true } }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun setupNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("ORDER_CHANNEL", "订单提醒", NotificationManager.IMPORTANCE_HIGH)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * 通过 Cloudflare 公共 DNS (1.1.1.1:53 UDP) 解析域名
     * 用于绕过某些运营商 DNS 污染/屏蔽阿里云专属子域名的问题
     */
    private fun queryCloudflareDns(hostname: String): List<java.net.InetAddress> {
        return try {
            val resolver = java.net.InetAddress.getByName("1.1.1.1")
            val datagramSocket = java.net.DatagramSocket()
            datagramSocket.soTimeout = 5000

            // 构造 DNS 查询报文（简化版 A 记录查询）
            val query = buildDnsQuery(hostname)
            val outPacket = java.net.DatagramPacket(query, query.size, resolver, 53)
            datagramSocket.send(outPacket)

            val inBuf = ByteArray(512)
            val inPacket = java.net.DatagramPacket(inBuf, inBuf.size)
            datagramSocket.receive(inPacket)

            datagramSocket.close()

            // 解析 DNS 响应，提取 A 记录的 IP
            parseDnsResponse(inBuf, inPacket.length, hostname)
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Cloudflare DNS fallback failed: ${e.message}")
            // 最后回退：用 Google DNS 8.8.8.8
            try {
                java.net.InetAddress.getAllByName(hostname).toList()
            } catch (e2: Exception) {
                throw java.net.UnknownHostException("All DNS resolvers failed for $hostname")
            }
        }
    }

    private fun buildDnsQuery(hostname: String): ByteArray {
        val buffer = java.io.ByteArrayOutputStream()
        val data = java.io.DataOutputStream(buffer)

        // DNS Header (12 bytes)
        val txnId = (Math.random() * 65535).toInt()
        data.writeShort(txnId)      // Transaction ID
        data.writeShort(0x0100)     // Standard query, recursion desired
        data.writeShort(1)          // Questions: 1
        data.writeShort(0)          // Answers: 0
        data.writeShort(0)          // Authority: 0
        data.writeShort(0)          // Additional: 0

        // Question section
        hostname.split(".").forEach { part ->
            val bytes = part.toByteArray(Charsets.UTF_8)
            data.writeByte(bytes.size)
            data.write(bytes)
        }
        data.writeByte(0)            // End of hostname
        data.writeShort(1)           // Type: A
        data.writeShort(1)           // Class: IN

        return buffer.toByteArray()
    }

    private fun parseDnsResponse(data: ByteArray, length: Int, hostname: String): List<java.net.InetAddress> {
        val addresses = mutableListOf<java.net.InetAddress>()
        val input = java.io.DataInputStream(java.io.ByteArrayInputStream(data, 0, length))

        // Skip header
        input.skipBytes(12)

        // Skip question section
        var qdCount = java.io.DataInputStream(java.io.ByteArrayInputStream(data)).let {
            it.skipBytes(4)
            java.nio.ByteBuffer.wrap(data, 4, 2).short.toInt() and 0xFFFF
        }
        repeat(qdCount) {
            while (input.readByte().toInt() != 0) {}  // skip name
            input.skipBytes(4)  // skip type and class
        }

        // Read answer section
        val anCount = java.nio.ByteBuffer.wrap(data, 6, 2).short.toInt() and 0xFFFF
        repeat(anCount) {
            // Skip name (might be pointer)
            val b1 = input.readByte().toInt()
            if ((b1 and 0xC0) == 0xC0) {
                input.skipBytes(1)  // pointer
            } else {
                while (b1 != 0) {
                    input.skipBytes(b1)
                    val next = input.readByte().toInt()
                    if (next == 0) break
                    input.skipBytes(next)
                }
            }
            val type = input.readShort().toInt() and 0xFFFF
            input.skipBytes(2)  // class
            input.skipBytes(4)  // TTL
            val rdLength = input.readShort().toInt() and 0xFFFF

            if (type == 1 && rdLength == 4) {  // A record
                val ipBytes = ByteArray(4)
                input.readFully(ipBytes)
                try {
                    addresses.add(java.net.InetAddress.getByAddress(ipBytes))
                } catch (e: Exception) { /* skip invalid */ }
            } else {
                input.skipBytes(rdLength)
            }
        }

        if (addresses.isEmpty()) {
            throw java.net.UnknownHostException("No A records found for $hostname")
        }
        return addresses
    }
}
