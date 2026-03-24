package com.cs309.websocket3.chat;

import java.io.IOException;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

@Controller // this is needed for this to be an endpoint to springboot
@ServerEndpoint(value = "/chat/{id}/{username}") // this is Websocket url
public class ChatSocket {

  // cannot autowire static directly (instead we do it by the below
  // method
  private static MessageRepository msgRepo;

  /*
   * Grabs the MessageRepository singleton from the Spring Application
   * Context. This works because of the @Controller annotation on this
   * class and because the variable is declared as static.
   * There are other ways to set this. However, this approach is
   * easiest.
   */
  @Autowired
  public void setMessageRepository(MessageRepository repo) {
    msgRepo = repo; // we are setting the static variable
  }

  // Store all socket session and their corresponding username.
  private static Map<Session, Map.Entry<String, String>> sessionUsernameMap = new Hashtable<>();
  private static Map<Map.Entry<String, String>, Session> usernameSessionMap = new Hashtable<>();

  private final Logger logger = LoggerFactory.getLogger(ChatSocket.class);

  @OnOpen
  public void onOpen(Session session, @PathParam("id") String chatId, @PathParam("username") String username)
      throws IOException {

    logger.info("Entered into Open");

    sessionUsernameMap.put(session, new AbstractMap.SimpleEntry<String, String>(chatId, username));
    usernameSessionMap.put(new AbstractMap.SimpleEntry<String, String>(chatId, username), session);

    sendMessageToPArticularUser(chatId, username, getChatHistory(chatId));

    String message = "User:" + username + " has Joined the Chat";
    broadcast(chatId, message);
  }

  @OnMessage
  public void onMessage(Session session, String message) throws IOException {

    logger.info("Entered into Message: Got Message:" + message);
    Map.Entry<String, String> user = sessionUsernameMap.get(session);

    // Direct message to a user using the format "@username <message>"
    if (message.startsWith("@")) {
      String destUsername = message.split(" ")[0].substring(1);

      // send the message to the sender and receiver
      sendMessageToPArticularUser(user.getKey(), destUsername, "[DM] " + user.getValue() + ": " + message);
      sendMessageToPArticularUser(user.getKey(), user.getValue(), "[DM] " + user.getValue() + ": " + message);

    } else { // broadcast
      broadcast(user.getKey(), user.getValue() + ": " + message);
    }

    // Saving chat history to repository
    msgRepo.save(new Message(user.getKey(), user.getValue(), message));
  }

  @OnClose
  public void onClose(Session session) throws IOException {
    logger.info("Entered into Close");

    // remove the user connection information
    Map.Entry<String, String> user = sessionUsernameMap.get(session);
    sessionUsernameMap.remove(session);
    usernameSessionMap.remove(user);

    // broadcase that the user disconnected
    String message = user.getValue() + " disconnected";
    broadcast(user.getKey(), message);
  }

  @OnError
  public void onError(Session session, Throwable throwable) {
    // Do error handling here
    logger.info("Entered into Error");
    throwable.printStackTrace();
  }

  private void sendMessageToPArticularUser(String chatId, String username, String message) {
    try {
      usernameSessionMap.get(new AbstractMap.SimpleEntry<>(chatId, username)).getBasicRemote().sendText(message);
    } catch (IOException e) {
      logger.info("Exception: " + e.getMessage().toString());
      e.printStackTrace();
    }
  }

  private void broadcast(String chatId, String message) {
    for (Map.Entry<Map.Entry<String, String>, Session> s : usernameSessionMap.entrySet()) {
      try {
        if (s.getKey().getKey().equals(chatId)) {
          s.getValue().getBasicRemote().sendText(message);
        }
      } catch (IOException e) {
        logger.info("Exception: " + e.getMessage().toString());
        e.printStackTrace();
      }

    }
  }

  // Gets the Chat history from the repository
  private String getChatHistory(String chatId) {
    List<Message> messages = msgRepo.findByChatId(chatId);

    // convert the list to a string
    StringBuilder sb = new StringBuilder();
    if (messages != null && messages.size() != 0) {
      for (Message message : messages) {
        sb.append(message.getUserName() + ": " + message.getContent() + "\n");
      }
    }
    return sb.toString();
  }

} // end of Class
