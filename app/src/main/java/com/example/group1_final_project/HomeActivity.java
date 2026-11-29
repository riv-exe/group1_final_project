package com.example.group1_final_project;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.group1_final_project.databinding.ActivityHomeBinding;
import com.example.group1_final_project.viewmodels.AuthState;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        getSupportActionBar().hide();


        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();

        loadUserData();
        setupClickListeners();
        observeAuthState();
        updateProfile();
    }

    private void loadUserData() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            // Assumes getUserData now takes a callback instead of being a suspend function
            authViewModel.getUserData(currentUser.getUid(), userData -> {
                if (userData != null && !isFinishing() && !isDestroyed()) {
                    SimpleDateFormat createdFormat =
                            new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
                    SimpleDateFormat loginFormat =
                            new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());

                    String info = "Email: " + userData.getEmail() + "\n"
                            + "Member since: " + createdFormat.format(new Date(userData.getCreatedAt())) + "\n"
                            + "Last login: " + loginFormat.format(new Date(userData.getLastLogin()));

                    binding.tvUserInfo.setText(info);
                    binding.tvUserInfo.setVisibility(View.VISIBLE);
                }
            });
        }
    }

    private void setupClickListeners() {
        binding.btnLogout.setOnClickListener(v -> authViewModel.signOut());
    }

    private void observeAuthState() {
        authViewModel.getAuthState().observe(this, state -> {
            if (state instanceof AuthState.SignedOut) {
                Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });
    }

    private void updateProfile() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            return;
        }

        authViewModel.getUserData(currentUser.getUid(), userData -> {

            if (userData == null || isFinishing() || isDestroyed()) {
                return;
            }

            String profileUrl = userData.getProfileUrl();

            if (profileUrl != null && !profileUrl.isEmpty()) {
                Glide.with(this)
                        .load(profileUrl)
                        .placeholder(R.drawable.default_profile)
                        .error(R.drawable.default_profile)
                        .into(binding.profile);
            }

            //
            binding.name.setText(userData.getName());
        });
    }
}