package com.example.data

interface AiRepository {
    val isUsingSampleReplies: Boolean

    fun createGreeting(nickname: String, mood: AssistantMood): AiReply

    suspend fun generateReply(
        userMessage: String,
        nickname: String,
        mood: AssistantMood,
        conversationCount: Int
    ): AiReply
}
