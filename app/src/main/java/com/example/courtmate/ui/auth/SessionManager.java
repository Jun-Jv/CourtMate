package com.example.courtmate.ui.auth;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.exceptions.ClearCredentialException;

import com.example.courtmate.repository.UserRepository;
import com.facebook.login.LoginManager;
import com.google.firebase.auth.FirebaseAuth;

import java.util.concurrent.Executors;

public final class SessionManager {

    private SessionManager() {
    }

    public static void logout(Activity activity) {
        FirebaseAuth.getInstance().signOut();
        LoginManager.getInstance().logOut();

        UserRepository.resetGuestIdentityOnLogout(activity);

        CredentialManager credentialManager = CredentialManager.create(activity);
        credentialManager.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                null,
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void result) {
                        goToLogin(activity);
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        Log.e("Logout", "Clear Google credential state failed", e);
                        goToLogin(activity);
                    }
                });
    }

    private static void goToLogin(Activity activity) {
        activity.runOnUiThread(() -> {
            Intent intent = new Intent(activity, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finish();
        });
    }
}
