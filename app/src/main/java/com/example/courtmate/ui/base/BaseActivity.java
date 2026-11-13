package com.example.courtmate.ui.base;

import android.content.Context;

import androidx.appcompat.app.AppCompatActivity;

import com.example.courtmate.utils.LocaleHelper;

public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
}