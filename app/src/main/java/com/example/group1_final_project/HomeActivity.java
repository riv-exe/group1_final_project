package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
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

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();

        loadUserData();
        setupClickListeners();
        observeAuthState();
    }

    private void loadUserData() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            return;
        }

        authViewModel.getUserData(currentUser.getUid(), userData -> {
            if (userData == null || isFinishing() || isDestroyed()) {
                return;
            }

            SimpleDateFormat createdFormat =
                    new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            SimpleDateFormat loginDateFormat =
                    new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            SimpleDateFormat loginTimeFormat =
                    new SimpleDateFormat("HH:mm", Locale.getDefault());

            Date createdDate = new Date(userData.getCreatedAt());
            Date lastLoginDate = new Date(userData.getLastLogin());

            binding.name.setText(userData.getName());
            binding.tvEmail.setText(userData.getEmail());
            binding.tvMemberSince.setText(createdFormat.format(createdDate));
            binding.tvLastLoginDate.setText(loginDateFormat.format(lastLoginDate));
            binding.tvLastLoginTime.setText(loginTimeFormat.format(lastLoginDate));

            String profileUrl = userData.getProfileUrl();
            if (profileUrl != null && !profileUrl.isEmpty()) {
                Glide.with(this)
                        .load(profileUrl)
                        .placeholder(R.drawable.default_profile)
                        .error(R.drawable.default_profile)
                        .into(binding.profile);
            } else {
                binding.profile.setImageResource(R.drawable.default_profile);
            }
        });
    }

    private void setupClickListeners() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnLogout.setOnClickListener(v -> authViewModel.signOut());

        binding.deleteAcc.setOnClickListener(v ->
                authViewModel.deleteUserAccount(new AuthViewModel.DeleteCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(
                                HomeActivity.this,
                                "Account Deleted Successfully!",
                                Toast.LENGTH_SHORT
                        ).show();
                        Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onFailure(String error) {
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(HomeActivity.this, error, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
        );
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
}