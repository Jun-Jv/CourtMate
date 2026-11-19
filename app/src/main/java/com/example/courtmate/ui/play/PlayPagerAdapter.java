package com.example.courtmate.ui.play;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class PlayPagerAdapter extends FragmentStateAdapter {

    public PlayPagerAdapter(@NonNull Fragment fragment) {
        super(fragment);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 1) {
            return new ClubsFragment();
        }
        return new MatchFragment();
    }
    @Override
    public int getItemCount() {
        return 2; // Khai báo là mình có tổng cộng 2 tab
    }
}