package com.bigleagues.chat;

/**
 * Utility class for generating consistent keys for chat rooms and direct messages.
 * These keys are used to identify and manage different chat sessions.
 */
public class ChatSocketKey {

    /**
     * Generates a key for a specific chat room.
     * @param chatType The type of the chat (e.g., "LEAGUE", "GAME").
     * @param roomId The unique identifier for the room.
     * @return A formatted string key for the room.
     */
    public static String forRoom(String chatType, long roomId) {
        return chatType.toUpperCase() + "_" + roomId;
    }

    /**
     * Generates a key for a direct message session between two users.
     * @param usernameA The username of the first user.
     * @param usernameB The username of the second user.
     * @return A formatted string key for the direct message session.
     */
    public static String forDirect(String usernameA, String usernameB) {
        // only if you add DMs later
        return "DM_" + usernameA + "_" + usernameB;
    }
}