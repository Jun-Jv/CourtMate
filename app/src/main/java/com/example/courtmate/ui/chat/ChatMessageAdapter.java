
package com.example.courtmate.ui.chat;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

public class ChatMessageAdapter
        extends RecyclerView.Adapter<ChatMessageAdapter.MessageViewHolder> {

    private final String currentUid;
    private final List<ChatMessage> messages = new ArrayList<>();

    public ChatMessageAdapter(String currentUid) {
        this.currentUid = currentUid;
    }

    public void submitList(List<ChatMessage> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);

        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull MessageViewHolder holder, int position) {

        holder.bind(messages.get(position), currentUid);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvSender;
        private final TextView tvMessage;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);

            tvSender = itemView.findViewById(R.id.tvSender);
            tvMessage = itemView.findViewById(R.id.tvMessage);
        }

        void bind(ChatMessage message, String currentUid) {

            boolean mine = currentUid.equals(message.senderId);

            float density = itemView.getResources()
                    .getDisplayMetrics().density;

            int gravity = mine ? Gravity.END : Gravity.START;

            tvSender.setText(
                    message.senderName != null ? message.senderName : ""
            );

            tvSender.setVisibility(
                    mine ? View.GONE : View.VISIBLE
            );

            LinearLayout.LayoutParams senderParams =
                    (LinearLayout.LayoutParams) tvSender.getLayoutParams();

            senderParams.gravity = gravity;
            tvSender.setLayoutParams(senderParams);

            tvMessage.setText(message.text);
            tvMessage.setMaxWidth((int) (260 * density));

            LinearLayout.LayoutParams msgParams =
                    (LinearLayout.LayoutParams) tvMessage.getLayoutParams();

            msgParams.gravity = gravity;
            tvMessage.setLayoutParams(msgParams);

            GradientDrawable bubble = new GradientDrawable();
            bubble.setCornerRadius(16 * density);

            bubble.setColor(ContextCompat.getColor(
                    itemView.getContext(),
                    mine ? R.color.cm_green : R.color.cm_pill_bg
            ));

            tvMessage.setBackground(bubble);

            tvMessage.setTextColor(
                    mine ? Color.WHITE : Color.parseColor("#222222")
            );
        }
    }
}
