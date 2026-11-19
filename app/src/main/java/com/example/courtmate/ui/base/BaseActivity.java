package com.example.courtmate.ui.base;

import android.content.Context;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.courtmate.utils.LocaleHelper;

public abstract class BaseActivity extends AppCompatActivity {

    private String createdLanguage;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createdLanguage = LocaleHelper.getLanguage(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!createdLanguage.equals(LocaleHelper.getLanguage(this))) {
            recreate();
        }
    }
}