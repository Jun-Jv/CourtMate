
package com.example.courtmate.ui.courts;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.courtmate.R;

public class CourtsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_placeholder, container, false);

        TextView tvPlaceholder = view.findViewById(R.id.tvPlaceholder);
        tvPlaceholder.setText(R.string.tab_courts);

        return view;
    }
}
