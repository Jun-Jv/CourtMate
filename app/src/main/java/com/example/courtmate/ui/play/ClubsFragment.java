package com.example.courtmate.ui.play;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.Club;

import java.util.ArrayList;
import java.util.List;

public class ClubsFragment extends Fragment {

    private RecyclerView rvClubs;
    private View tvEmptyClubs;
    private ClubAdapter adapter;
    private List<Club> allClubs;
    private String currentQuery = "";
    private String currentSport = "All";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_clubs, container, false);

        rvClubs = view.findViewById(R.id.rvClubs);
        tvEmptyClubs = view.findViewById(R.id.tvEmptyClubs);

        rvClubs.setLayoutManager(new LinearLayoutManager(requireContext()));

        allClubs = Club.sampleClubs();
        adapter = new ClubAdapter(allClubs);
        rvClubs.setAdapter(adapter);

        getParentFragmentManager().setFragmentResultListener("filter_request", getViewLifecycleOwner(), (requestKey, bundle) -> {
            currentSport = bundle.getString("sport", "All");
            applyFilterAndSearch();
        });

        getParentFragmentManager().setFragmentResultListener("search_request", getViewLifecycleOwner(), (requestKey, bundle) -> {
            currentQuery = bundle.getString("query", "").toLowerCase();
            applyFilterAndSearch();
        });

        return view;
    }

    // CẬP NHẬT KHI QUAY LẠI TỪ MÀN CHI TIẾT
    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void applyFilterAndSearch() {
        List<Club> filteredList = new ArrayList<>();
        for (Club c : allClubs) {
            if (!currentQuery.isEmpty() && !c.getName().toLowerCase().contains(currentQuery)) continue;
            if (!currentSport.equals("All") && !c.getSport().equalsIgnoreCase(currentSport)) continue;
            filteredList.add(c);
        }

        adapter = new ClubAdapter(filteredList);
        rvClubs.setAdapter(adapter);
        tvEmptyClubs.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }
}