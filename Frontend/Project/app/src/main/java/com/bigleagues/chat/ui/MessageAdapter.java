package com.bigleagues.chat.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.chat.model.Message;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter class for the RecyclerView in ChatActivity that displays chat messages.
 */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {

    private final List<Message> messages = new ArrayList<>();

    /**
     * Adds a single message to the list and notifies the adapter.
     * @param message The message to add.
     */
    public void addMessage(Message message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    /**
     * Replaces the current message list with a new one and notifies the adapter.
     * @param newMessages The new list of messages.
     */
    public void setMessages(List<Message> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    /**
     * Gets the current list of messages.
     * @return The list of messages.
     */
    public List<Message> getMessages() {
        return messages;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message message = messages.get(position);
        holder.usernameText.setText(message.getUsername());
        holder.contentText.setText(message.getContent());
        holder.timeText.setText(message.getSent() != null ? message.getSent() : "");
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    /**
     * ViewHolder class for chat message items.
     */
    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView usernameText;
        TextView contentText;
        TextView timeText;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            usernameText = itemView.findViewById(R.id.tvMessageUsername);
            contentText = itemView.findViewById(R.id.tvMessageContent);
            timeText = itemView.findViewById(R.id.tvMessageTime);
        }
    }
}