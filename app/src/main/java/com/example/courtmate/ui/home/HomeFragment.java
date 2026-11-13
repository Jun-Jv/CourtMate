package com.example.courtmate.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.courtmate.R;
import com.example.courtmate.ui.pathfinding.PathfindingActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class HomeFragment extends Fragment {

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvUserInfo = view.findViewById(R.id.tvUserInfo);
        Button btnGoPathfinding = view.findViewById(R.id.btnGoPathfinding);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String name = user.getDisplayName();
            tvUserInfo.setText(name != null && !name.isEmpty() ? name : user.getEmail());
        }

        btnGoPathfinding.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), PathfindingActivity.class)));
    }
}