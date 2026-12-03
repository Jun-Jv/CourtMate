package com.example.courtmate.ui.play;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.BookingItem;
import com.example.courtmate.ui.booking.BookingDetailActivity;
import com.example.courtmate.ui.pathfinding.PathfindingActivity;

import java.util.ArrayList;
import java.util.List;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.BookingViewHolder> {

    private final List<BookingItem> items = new ArrayList<>();

    public void setItems(List<BookingItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking_card, parent, false);
        return new BookingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
        BookingItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvDayNumber.setText(item.getDayNumber());
        holder.tvMonthShort.setText(item.getMonthShort());
        holder.tvBookingTitle.setText(item.getTitle());
        holder.tvBookingTime.setText(item.getTimeAndCourt());

        String status = item.getStatus();
        if (MyBookingsActivity.STATUS_COMPLETED.equalsIgnoreCase(status)) {
            holder.tvBookingStatus.setText(context.getString(R.string.my_bookings_status_completed));
            holder.tvBookingStatus.setBackgroundColor(Color.parseColor("#F1F3F4"));
            holder.tvBookingStatus.setTextColor(Color.parseColor("#5F6368"));
        } else if ("PENDING".equalsIgnoreCase(status)) {
            holder.tvBookingStatus.setText(context.getString(R.string.my_bookings_status_pending));
            holder.tvBookingStatus.setBackgroundColor(Color.parseColor("#FEF3C7"));
            holder.tvBookingStatus.setTextColor(Color.parseColor("#B45309"));
        } else if ("CANCELLED".equalsIgnoreCase(status)) {
            holder.tvBookingStatus.setText(context.getString(R.string.my_bookings_status_cancelled));
            holder.tvBookingStatus.setBackgroundColor(Color.parseColor("#FDECEA"));
            holder.tvBookingStatus.setTextColor(Color.parseColor("#D32F2F"));
        } else if ("JOINED".equalsIgnoreCase(status)) {
            holder.tvBookingStatus.setText(context.getString(R.string.my_bookings_status_joined));
            holder.tvBookingStatus.setBackgroundColor(Color.parseColor("#E6F4EA"));
            holder.tvBookingStatus.setTextColor(Color.parseColor("#1E9E4A"));
        } else if ("LEFT".equalsIgnoreCase(status)) {
            holder.tvBookingStatus.setText(context.getString(R.string.my_bookings_status_left));
            holder.tvBookingStatus.setBackgroundColor(Color.parseColor("#F1F3F4"));
            holder.tvBookingStatus.setTextColor(Color.parseColor("#5F6368"));
        } else {
            holder.tvBookingStatus.setText(context.getString(R.string.my_bookings_status_confirmed));
            holder.tvBookingStatus.setBackgroundColor(Color.parseColor("#E6F4EA"));
            holder.tvBookingStatus.setTextColor(Color.parseColor("#1E9E4A"));
        }

        holder.tvDirections.setOnClickListener(v -> {
            Intent intent = new Intent(context, PathfindingActivity.class);
            intent.putExtra(PathfindingActivity.EXTRA_DEST_LAT, item.getLatitude());
            intent.putExtra(PathfindingActivity.EXTRA_DEST_LON, item.getLongitude());
            intent.putExtra(PathfindingActivity.EXTRA_DEST_NAME, item.getTitle());
            context.startActivity(intent);
        });

        holder.itemView.setOnClickListener(v -> {
            String id = item.getId();
            Intent intent;
            if (id != null && id.startsWith("match:")) {
                intent = new Intent(context, MatchDetailActivity.class);
                intent.putExtra(MatchDetailActivity.EXTRA_MATCH_ID, id.substring("match:".length()));
                intent.putExtra(MatchDetailActivity.EXTRA_FALLBACK_TITLE, item.getTitle());
                intent.putExtra(MatchDetailActivity.EXTRA_FALLBACK_TIME, item.getTimeAndCourt());
                intent.putExtra(MatchDetailActivity.EXTRA_FALLBACK_LOCATION, item.getTimeAndCourt());
                intent.putExtra(MatchDetailActivity.EXTRA_FALLBACK_LAT, item.getLatitude());
                intent.putExtra(MatchDetailActivity.EXTRA_FALLBACK_LON, item.getLongitude());
            } else if (id != null && id.startsWith("club:")) {
                intent = new Intent(context, ClubDetailActivity.class);
                intent.putExtra(ClubDetailActivity.EXTRA_CLUB_ID, id.substring("club:".length()));
            } else {
                intent = new Intent(context, BookingDetailActivity.class);
                intent.putExtra(BookingDetailActivity.EXTRA_BOOKING_ID, id);
            }
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class BookingViewHolder extends RecyclerView.ViewHolder {
        TextView tvDayNumber, tvMonthShort, tvBookingTitle, tvBookingTime, tvBookingStatus, tvDirections;

        public BookingViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDayNumber = itemView.findViewById(R.id.tvDayNumber);
            tvMonthShort = itemView.findViewById(R.id.tvMonthShort);
            tvBookingTitle = itemView.findViewById(R.id.tvBookingTitle);
            tvBookingTime = itemView.findViewById(R.id.tvBookingTime);
            tvBookingStatus = itemView.findViewById(R.id.tvBookingStatus);
            tvDirections = itemView.findViewById(R.id.tvDirections);
        }
    }
}