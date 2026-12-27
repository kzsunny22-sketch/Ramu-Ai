package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val lastMessagePreview: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("conversationId")],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val conversationId: Long,
    val isUser: Boolean,
    val text: String,
    val hasImage: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessagesForConversation(conversationId: Long): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Query("UPDATE conversations SET lastMessagePreview = :preview, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateConversationPreview(id: Long, preview: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversationById(id: Long)

    @Query("DELETE FROM conversations")
    suspend fun deleteAllConversations()
}

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AloDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao

    companion object {
        @Volatile
        private var INSTANCE: AloDatabase? = null

        fun getInstance(context: Context): AloDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AloDatabase::class.java,
                    "alo_ai_database",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class ChatRepository(private val dao: ConversationDao) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()

    suspend fun getMessages(conversationId: Long): List<MessageEntity> =
        dao.getMessagesForConversation(conversationId)

    suspend fun createConversation(title: String, firstPreview: String): Long {
        val now = System.currentTimeMillis()
        val trimmedTitle = title.trim().take(52).ifEmpty { "নতুন চ্যাট" }
        return dao.insertConversation(
            ConversationEntity(
                title = trimmedTitle,
                lastMessagePreview = firstPreview.trim().take(120),
                updatedAt = now,
            ),
        )
    }

    suspend fun appendMessage(
        conversationId: Long,
        isUser: Boolean,
        text: String,
        hasImage: Boolean = false,
    ): Long {
        val now = System.currentTimeMillis()
        val msgId = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                isUser = isUser,
                text = text,
                hasImage = hasImage,
                createdAt = now,
            ),
        )
        dao.updateConversationPreview(
            id = conversationId,
            preview = text.replace("\n", " ").trim().take(120),
            updatedAt = now,
        )
        return msgId
    }

    suspend fun deleteConversation(conversationId: Long) {
        dao.deleteConversationById(conversationId)
    }

    suspend fun clearAll() {
        dao.deleteAllConversations()
    }
}
