package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class MiloRepository(private val miloDao: MiloDao) {
    val allChats: Flow<List<ChatEntity>> = miloDao.getAllChats()
    val userStats: Flow<UserStatsEntity?> = miloDao.getUserStatsFlow()

    fun getMessagesForChat(chatId: String): Flow<List<MessageEntity>> = miloDao.getMessagesForChat(chatId)

    suspend fun getChatById(chatId: String): ChatEntity? = miloDao.getChatById(chatId)

    suspend fun insertChat(chat: ChatEntity) {
        miloDao.insertChat(chat)
    }

    suspend fun updateChat(chat: ChatEntity) {
        miloDao.updateChat(chat)
    }

    suspend fun deleteChat(chatId: String) {
        miloDao.deleteMessagesForChat(chatId)
        miloDao.deleteChat(chatId)
    }

    suspend fun insertMessage(message: MessageEntity) {
        miloDao.insertMessage(message)
    }

    suspend fun recordMessageSent() {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val todayStr = dateFormat.format(Date())
        
        var stats = miloDao.getUserStats()
        if (stats == null) {
            stats = UserStatsEntity(
                currentStreak = 1,
                longestStreak = 1,
                lastActiveDate = todayStr,
                totalConversations = 1,
                memberSince = System.currentTimeMillis()
            )
            miloDao.insertUserStats(stats)
            return
        }

        if (stats.lastActiveDate == todayStr) {
            return
        }

        val cal = Calendar.getInstance()
        val lastDate = try { dateFormat.parse(stats.lastActiveDate) } catch (e: Exception) { null }
        
        var newStreak = stats.currentStreak
        if (lastDate != null) {
            cal.time = lastDate
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val expectedTomorrowStr = dateFormat.format(cal.time)
            
            if (expectedTomorrowStr == todayStr) {
                newStreak += 1
            } else if (todayStr > stats.lastActiveDate) {
                newStreak = 1
            }
        } else {
            newStreak = 1
        }

        val newLongest = maxOf(newStreak, stats.longestStreak)
        miloDao.insertUserStats(stats.copy(
            currentStreak = newStreak,
            longestStreak = newLongest,
            lastActiveDate = todayStr
        ))
    }

    suspend fun incrementTotalConversations() {
        val stats = miloDao.getUserStats() ?: UserStatsEntity(
            currentStreak = 0,
            longestStreak = 0,
            lastActiveDate = "",
            totalConversations = 0,
            memberSince = System.currentTimeMillis()
        )
        miloDao.insertUserStats(stats.copy(totalConversations = stats.totalConversations + 1))
    }

    fun getMessagesThisMonthCount(): Flow<Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return miloDao.getMessagesThisMonthCount(cal.timeInMillis)
    }
}
