package com.example.courtmate.ui.chat.ai;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.AiChatMessage;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AiChatMessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_USER = 1;
    private static final int VIEW_TYPE_BOT = 2;
    private static final int VIEW_TYPE_TYPING = 3;

    private final List<AiChatMessage> messages = new ArrayList<>();
    private final OnPromptClickListener promptClickListener;

    public interface OnPromptClickListener {
        void onPromptClick(String prompt);
    }

    public AiChatMessageAdapter(OnPromptClickListener promptClickListener) {
        this.promptClickListener = promptClickListener;
    }

    public void setMessages(List<AiChatMessage> newMessages) {
        this.messages.clear();
        if (newMessages != null) {
            this.messages.addAll(newMessages);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        AiChatMessage msg = messages.get(position);
        if (msg.isTyping()) {
            return VIEW_TYPE_TYPING;
        } else if (msg.isUser()) {
            return VIEW_TYPE_USER;
        } else {
            return VIEW_TYPE_BOT;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_USER) {
            View view = inflater.inflate(R.layout.item_ai_message_user, parent, false);
            return new UserMessageViewHolder(view);
        } else if (viewType == VIEW_TYPE_TYPING) {
            View view = inflater.inflate(R.layout.item_ai_typing_indicator, parent, false);
            return new TypingViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_ai_message_bot, parent, false);
            return new BotMessageViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        AiChatMessage msg = messages.get(position);
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        String timeStr = sdf.format(new Date(msg.getTimestamp()));

        if (holder instanceof UserMessageViewHolder) {
            UserMessageViewHolder vh = (UserMessageViewHolder) holder;
            vh.tvMessageText.setText(msg.getText());
            vh.tvTime.setText(timeStr);
        } else if (holder instanceof BotMessageViewHolder) {
            BotMessageViewHolder vh = (BotMessageViewHolder) holder;
            vh.tvMessageText.setText(msg.getText());
            vh.tvTime.setText(timeStr);

            List<String> prompts = msg.getQuickPrompts();
            if (prompts != null && !prompts.isEmpty()) {
                vh.rvQuickPrompts.setVisibility(View.VISIBLE);
                QuickPromptAdapter promptAdapter = new QuickPromptAdapter(prompts, promptClickListener);
                vh.rvQuickPrompts.setLayoutManager(new LinearLayoutManager(vh.itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
                vh.rvQuickPrompts.setAdapter(promptAdapter);
            } else {
                vh.rvQuickPrompts.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class UserMessageViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessageText, tvTime;

        UserMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessageText = itemView.findViewById(R.id.tvMessageText);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
    }

    static class BotMessageViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessageText, tvTime;
        RecyclerView rvQuickPrompts;

        BotMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessageText = itemView.findViewById(R.id.tvMessageText);
            tvTime = itemView.findViewById(R.id.tvTime);
            rvQuickPrompts = itemView.findViewById(R.id.rvQuickPrompts);
        }
    }

    static class TypingViewHolder extends RecyclerView.ViewHolder {
        TypingViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    private static class QuickPromptAdapter extends RecyclerView.Adapter<QuickPromptAdapter.PromptViewHolder> {
        private final List<String> prompts;
        private final OnPromptClickListener listener;

        QuickPromptAdapter(List<String> prompts, OnPromptClickListener listener) {
            this.prompts = prompts;
            this.listener = listener;
        }

        @NonNull
        @Override
        public PromptViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView tv = new TextView(parent.getContext());
            int padHoriz = (int) (12 * parent.getResources().getDisplayMetrics().density);
            int padVert = (int) (6 * parent.getResources().getDisplayMetrics().density);
            tv.setPadding(padHoriz, padVert, padHoriz, padVert);
            tv.setBackgroundResource(R.drawable.bg_circle_outline);
            tv.setTextColor(parent.getContext().getResources().getColor(android.R.color.holo_green_dark));
            tv.setTextSize(13.f);
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = (int) (8 * parent.getResources().getDisplayMetrics().density);
            tv.setLayoutParams(lp);
            return new PromptViewHolder(tv);
        }

        @Override
        public void onBindViewHolder(@NonNull PromptViewHolder holder, int position) {
            String prompt = prompts.get(position);
            holder.tv.setText(prompt);
            holder.tv.setOnClickListener(v -> {
                if (listener != null) listener.onPromptClick(prompt);
            });
        }

        @Override
        public int getItemCount() {
            return prompts.size();
        }

        static class PromptViewHolder extends RecyclerView.ViewHolder {
            TextView tv;
            PromptViewHolder(@NonNull View itemView) {
                super(itemView);
                tv = (TextView) itemView;
            }
        }
    }
}
