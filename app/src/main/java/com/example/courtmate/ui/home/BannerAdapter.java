
package com.example.courtmate.ui.home;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.google.android.material.card.MaterialCardView;

public class BannerAdapter
        extends RecyclerView.Adapter<BannerAdapter.BannerViewHolder> {

    // Sự kiện khi người dùng nhấn vào banner
    public interface OnBannerClickListener {
        void onBannerClick();
    }

    private final OnBannerClickListener listener;

    // Biểu tượng của từng banner
    private final String[] emojis = {
            "🏸", "🏟️", "🤝"
    };

    // Màu nền của từng banner
    private final int[] colors = {
            Color.rgb(8, 127, 104),
            Color.rgb(25, 105, 145),
            Color.rgb(102, 91, 160)
    };

    public BannerAdapter(OnBannerClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        Context context = parent.getContext();

        MaterialCardView card = new MaterialCardView(context);

        card.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        card.setRadius(dp(context, 23));
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setCardBackgroundColor(Color.TRANSPARENT);
        card.setClickable(true);
        card.setFocusable(true);

        FrameLayout frame = new FrameLayout(context);

        frame.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        card.addView(frame);

        return new BannerViewHolder(card, frame);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BannerViewHolder holder,
            int position) {

        Context context = holder.frame.getContext();

        holder.frame.removeAllViews();
        holder.frame.setBackgroundColor(colors[position]);

        // Lấy tiêu đề và mô tả theo ngôn ngữ hiện tại
        String[] titles = {
                context.getString(R.string.banner_title_1),
                context.getString(R.string.banner_title_2),
                context.getString(R.string.banner_title_3)
        };

        String[] descriptions = {
                context.getString(R.string.banner_description_1),
                context.getString(R.string.banner_description_2),
                context.getString(R.string.banner_description_3)
        };

        // Nội dung bên trái
        LinearLayout content = new LinearLayout(context);

        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);

        content.setPadding(
                dp(context, 22),
                0,
                dp(context, 90),
                0
        );

        TextView title = new TextView(context);

        title.setText(titles[position]);
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setTypeface(null, Typeface.BOLD);
        title.setMaxLines(2);

        TextView description = new TextView(context);

        description.setText(descriptions[position]);
        description.setTextColor(Color.rgb(241, 255, 250));
        description.setTextSize(13);
        description.setPadding(
                0,
                dp(context, 9),
                0,
                0
        );

        content.addView(title);
        content.addView(description);

        FrameLayout.LayoutParams contentParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                );

        holder.frame.addView(content, contentParams);

        // Biểu tượng bên phải
        TextView emoji = new TextView(context);

        emoji.setText(emojis[position]);
        emoji.setTextSize(48);
        emoji.setGravity(Gravity.CENTER);

        FrameLayout.LayoutParams emojiParams =
                new FrameLayout.LayoutParams(
                        dp(context, 75),
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.END | Gravity.CENTER_VERTICAL
                );

        emojiParams.rightMargin = dp(context, 8);

        holder.frame.addView(emoji, emojiParams);

        // Xử lý khi nhấn banner
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBannerClick();
            }
        });
    }

    @Override
    public int getItemCount() {
        return 3;
    }

    private int dp(Context context, int value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    static class BannerViewHolder extends RecyclerView.ViewHolder {

        FrameLayout frame;

        BannerViewHolder(
                @NonNull MaterialCardView card,
                FrameLayout frame) {

            super(card);
            this.frame = frame;
        }
    }
}
