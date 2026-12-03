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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.MessageViewHolder> {

    private final String currentUid;
    private final List<ChatMessage> messages = new ArrayList<>();
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
    private final int[] avatarColors = {
            R.color.chat_avatar_peach,
            R.color.chat_avatar_blue,
            R.color.chat_avatar_yellow,
            R.color.chat_avatar_lavender
    };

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
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage previous = position > 0 ? messages.get(position - 1) : null;
        ChatMessage message = messages.get(position);
        ChatMessage next = position + 1 < messages.size() ? messages.get(position + 1) : null;
        holder.bind(message, previous, next, currentUid, timeFormat, dateFormat, avatarColors);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvDate;
        private final TextView tvAvatar;
        private final TextView tvSender;
        private final TextView tvMessage;
        private final TextView tvTimestamp;
        private final LinearLayout messageRow;
        private final LinearLayout messageContent;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvAvatar = itemView.findViewById(R.id.tvAvatar);
            tvSender = itemView.findViewById(R.id.tvSender);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            messageRow = itemView.findViewById(R.id.messageRow);
            messageContent = itemView.findViewById(R.id.messageContent);
        }

        void bind(ChatMessage message, ChatMessage previous, ChatMessage next, String currentUid,
                  SimpleDateFormat timeFormat, SimpleDateFormat dateFormat, int[] avatarColors) {
            boolean mine = currentUid.equals(message.senderId);
            boolean newDate = previous != null
                    && message.createdAt > 0
                    && previous.createdAt > 0
                    && !isSameCalendarDay(message.createdAt, previous.createdAt);
            boolean newSender = previous == null
                    || newDate
                    || !safeString(previous.senderId).equals(safeString(message.senderId));
            int gravity = mine ? Gravity.END : Gravity.START;
            float density = itemView.getResources().getDisplayMetrics().density;

            bindDate(message, previous, dateFormat);
            tvSender.setText(safeString(message.senderName));
            tvSender.setVisibility(!mine && newSender ? View.VISIBLE : View.GONE);

            if (mine) {
                tvAvatar.setVisibility(View.GONE);
                messageRow.setGravity(Gravity.END | Gravity.BOTTOM);
            } else {
                tvAvatar.setVisibility(newSender ? View.VISIBLE : View.INVISIBLE);
                tvAvatar.setText(getInitial(message.senderName));
                tvAvatar.setBackground(createAvatarBackground(message.senderName, avatarColors));
                messageRow.setGravity(Gravity.START | Gravity.BOTTOM);
            }

            messageContent.setGravity(gravity);
            tvMessage.setText(safeString(message.text));
            tvMessage.setMaxWidth(getMaxBubbleWidth(mine, density));

            GradientDrawable bubble = new GradientDrawable();
            float radius = 20 * density;
            float tailRadius = 6 * density;
            if (mine) {
                bubble.setCornerRadii(new float[]{radius, radius, radius, radius,
                        tailRadius, tailRadius, radius, radius});
            } else {
                bubble.setCornerRadii(new float[]{radius, radius, radius, radius,
                        radius, radius, tailRadius, tailRadius});
            }
            bubble.setColor(ContextCompat.getColor(itemView.getContext(),
                    mine ? R.color.cm_green : R.color.white));
            tvMessage.setBackground(bubble);
            tvMessage.setTextColor(mine
                    ? Color.WHITE
                    : ContextCompat.getColor(itemView.getContext(), R.color.cm_text_main));

            LinearLayout.LayoutParams timestampParams =
                    (LinearLayout.LayoutParams) tvTimestamp.getLayoutParams();
            timestampParams.gravity = gravity;
            timestampParams.setMarginStart(mine ? 0 : (int) (10 * density));
            timestampParams.setMarginEnd(mine ? (int) (10 * density) : 0);
            tvTimestamp.setLayoutParams(timestampParams);
            if (message.createdAt > 0 && !sharesTimestampWithNext(message, next, timeFormat)) {
                String timestamp = timeFormat.format(new Date(message.createdAt));
                if (mine) {
                    timestamp += " · " + itemView.getContext().getString(R.string.chat_sent);
                }
                tvTimestamp.setText(timestamp);
                tvTimestamp.setVisibility(View.VISIBLE);
            } else {
                tvTimestamp.setVisibility(View.GONE);
            }
        }

        private boolean sharesTimestampWithNext(ChatMessage message, ChatMessage next,
                                                SimpleDateFormat timeFormat) {
            return next != null
                    && message.createdAt > 0
                    && next.createdAt > 0
                    && safeString(message.senderId).equals(safeString(next.senderId))
                    && isSameCalendarDay(message.createdAt, next.createdAt)
                    && timeFormat.format(new Date(message.createdAt))
                    .equals(timeFormat.format(new Date(next.createdAt)));
        }

        private int getMaxBubbleWidth(boolean mine, float density) {
            int rowWidth = itemView.getParent() instanceof ViewGroup
                    ? ((ViewGroup) itemView.getParent()).getWidth()
                    : 0;
            if (rowWidth <= 0) {
                rowWidth = itemView.getResources().getDisplayMetrics().widthPixels
                        - (int) (32 * density);
            }

            int avatarSpace = mine ? 0 : (int) (44 * density);
            int availableWidth = Math.max(1, rowWidth - avatarSpace);
            int widthBasedOnContent = (int) (availableWidth * 0.92f);
            return Math.max(1, Math.min((int) (280 * density), widthBasedOnContent));
        }

        private void bindDate(ChatMessage message, ChatMessage previous,
                              SimpleDateFormat dateFormat) {
            if (message.createdAt <= 0) {
                tvDate.setVisibility(View.GONE);
                return;
            }

            Calendar currentDate = Calendar.getInstance();
            currentDate.setTimeInMillis(message.createdAt);
            if (previous != null && previous.createdAt > 0
                    && isSameDay(currentDate, previous.createdAt)) {
                tvDate.setVisibility(View.GONE);
                return;
            }

            Calendar today = Calendar.getInstance();
            if (isSameDay(currentDate, today.getTimeInMillis())) {
                tvDate.setText(R.string.chat_today);
            } else {
                Calendar yesterday = (Calendar) today.clone();
                yesterday.add(Calendar.DAY_OF_YEAR, -1);
                if (isSameDay(currentDate, yesterday.getTimeInMillis())) {
                    tvDate.setText(R.string.chat_yesterday);
                } else {
                    tvDate.setText(dateFormat.format(new Date(message.createdAt)));
                }
            }
            tvDate.setVisibility(View.VISIBLE);
        }

        private boolean isSameDay(Calendar first, long timestamp) {
            Calendar second = Calendar.getInstance();
            second.setTimeInMillis(timestamp);
            return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                    && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
        }

        private boolean isSameCalendarDay(long firstTimestamp, long secondTimestamp) {
            Calendar first = Calendar.getInstance();
            first.setTimeInMillis(firstTimestamp);
            return isSameDay(first, secondTimestamp);
        }

        private GradientDrawable createAvatarBackground(String senderName, int[] avatarColors) {
            int hash = safeString(senderName).hashCode();
            int index = (hash & Integer.MAX_VALUE) % avatarColors.length;
            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.OVAL);
            background.setColor(ContextCompat.getColor(itemView.getContext(), avatarColors[index]));
            return background;
        }

        private String getInitial(String senderName) {
            String name = safeString(senderName).trim();
            if (name.isEmpty()) {
                return "?";
            }
            return name.substring(0, 1).toUpperCase(Locale.getDefault());
        }

        private static String safeString(String value) {
            return value == null ? "" : value;
        }
    }
}
