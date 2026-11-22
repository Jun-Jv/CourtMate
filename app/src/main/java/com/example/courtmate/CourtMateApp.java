package com.example.courtmate;

import android.app.Application;

import com.example.courtmate.utils.ThemeHelper;

public class CourtMateApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeHelper.applySaved(this);
    }
}