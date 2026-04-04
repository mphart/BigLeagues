package com.bigleagues.chat;

public class ChatSocketKey {

    public static String forRoom(String chatType, long roomId) {
        return chatType.toUpperCase() + "_" + roomId;
    }

    public static String forDirect(String usernameA, String usernameB) {
        // only if you add DMs later
        return "DM_" + usernameA + "_" + usernameB;
    }
}