
package com.example.courtmate.ui.profile;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.utils.NotificationStore;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotifViewHolder> {

    private List<AppNotification> items = new ArrayList<>();

    public void setItems(List<AppNotification> newItems) {
        this.items = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotifViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotifViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotifViewHolder holder, int position) {
        AppNotification item = items.get(position);

        float density = holder.itemView.getResources().getDisplayMetrics().density;

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(16 * density);
        cardBg.setStroke((int) (1 * density), Color.parseColor("#E5E7EB"));
        holder.itemView.setBackground(cardBg);

        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setColor(Color.parseColor("#E8F5E9"));
        iconBg.setCornerRadius(12 * density);
        holder.ivIcon.setBackground(iconBg);
        holder.ivIcon.setImageTintList(
                ColorStateList.valueOf(Color.parseColor("#1E9E4A"))
        );

        if (item.getIconType() == AppNotification.TYPE_BOOKING_CONFIRMED) {
            holder.ivIcon.setImageResource(R.drawable.ic_profile_bookings);
        } else {
            holder.ivIcon.setImageResource(R.drawable.ic_profile_notifications);
        }

        // Lấy nội dung theo ngôn ngữ hiện tại, kể cả thông báo cũ đã lưu.
        String message = NotificationStore.getLocalizedMessage(
                holder.itemView.getContext(),
                item
        );

        holder.tvMessage.setText(message);

        holder.tvTime.setText(
                NotificationStore.formatRelativeTime(
                        holder.itemView.getContext(),
                        item.getTimestamp()
                )
        );

        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Color.parseColor("#1E9E4A"));
        holder.viewUnreadDot.setBackground(dotBg);

        holder.viewUnreadDot.setVisibility(
                item.isRead() ? View.INVISIBLE : View.VISIBLE
        );

        holder.itemView.setOnClickListener(v -> {
            if (!item.isRead()) {
                item.setRead(true);
                NotificationStore.markAsRead(v.getContext(), item.getId());
                notifyItemChanged(holder.getBindingAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class NotifViewHolder extends RecyclerView.ViewHolder {

        ImageView ivIcon;
        TextView tvMessage, tvTime;
        View viewUnreadDot;

        NotifViewHolder(@NonNull View itemView) {
            super(itemView);

            ivIcon = itemView.findViewById(R.id.ivNotifIcon);
            tvMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvTime = itemView.findViewById(R.id.tvNotifTime);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
        }
    }
}
