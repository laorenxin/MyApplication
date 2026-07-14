package com.example.myapplication.data

import com.example.myapplication.data.local.User
import com.example.myapplication.data.local.UserDao
import java.security.MessageDigest

class UserRepository(private val userDao: UserDao) {
    
    private fun hashPassword(password: String): String {
        val bytes = password.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.fold("") { str, it -> str + "%02x".format(it) }
    }

    suspend fun login(username: String, password: String): User? {
        val user = userDao.getUserByUsername(username)
        val hashedPassword = hashPassword(password)
        return if (user?.password == hashedPassword) user else null
    }

    suspend fun register(username: String, password: String): Boolean {
        return try {
            val hashedPassword = hashPassword(password)
            val user = User(username = username, password = hashedPassword)
            userDao.registerUser(user)
            true
        } catch (e: Exception) {
            false
        }
    }
}
