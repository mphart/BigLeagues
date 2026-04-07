package com.example.androidexample;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.MessageViewHolder> {

    private List<ChatMessage> messages;

    public ChatMessageAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        holder.bind(message);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        private TextView tvSender;
        private TextView tvMessage;
        private TextView tvTime;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSender = itemView.findViewById(R.id.tv_sender);
            tvMessage = itemView.findViewById(R.id.tv_message);
            tvTime = itemView.findViewById(R.id.tv_time);
        }

        public void bind(ChatMessage message) {
            tvMessage.setText(message.getMessage());
            tvTime.setText(message.getTime());

            if ("system".equals(message.getType())) {
                tvSender.setVisibility(View.GONE);
                tvMessage.setTextAppearance(android.R.style.TextAppearance_Small);
                tvMessage.setAlpha(0.7f);
            } else {
                tvSender.setVisibility(View.VISIBLE);
                tvSender.setText(message.getSender());
                tvMessage.setTextAppearance(android.R.style.TextAppearance_Medium);
                tvMessage.setAlpha(1.0f);
            }

            // In a real app, we might change gravity or background based on message.isMine()
            // For now, let's keep it simple as requested.
            if (message.isMine()) {
                tvSender.setTextColor(0xFF2196F3); // Blue-ish for me
            } else {
                tvSender.setTextColor(0xFF757575); // Grey for others
            }
        }
    }
}
