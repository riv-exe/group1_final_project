package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.group1_final_project.databinding.ActivityCustomizePromptOBinding;
import com.example.group1_final_project.databinding.ActivitySettingsBinding;
import com.example.group1_final_project.viewmodels.AuthState;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.example.group1_final_project.utils.ThemeManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;


public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();

        loadUserData();
        setUpClickListener();
        setUpAppearanceRow();
        observeAuthState();
    }

    private void setUpClickListener() {
        binding.btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
        });

        binding.rowSecurity.setOnClickListener(v -> {
            Intent intent = new Intent(this, SecurityActivity.class);
            startActivity(intent);
        });

        binding.logout.setOnClickListener(v -> {
            authViewModel.signOut();
        });

        binding.rowCustomizePromptO.setOnClickListener(v -> {
            Intent intent = new Intent(this, CustomizePromptOActivity.class);
            startActivity(intent);
        });

        binding.rowAbout.setOnClickListener(v -> {
            Intent intent = new Intent(this, AboutActivity.class);
            startActivity(intent);
        });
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

            binding.name.setText(userData.getName());
            binding.tvEmail.setText(userData.getEmail());
            binding.email.setText(userData.getEmail());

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

    private static final String[] THEME_LABELS = {"System", "Light", "Dark"};
    private static final String[] THEME_VALUES = {"system", "light", "dark"};

    private int themeIndex(String theme) {
        for (int i = 0; i < THEME_VALUES.length; i++) {
            if (THEME_VALUES[i].equals(theme)) return i;
        }
        return 0;
    }

    private void setUpAppearanceRow() {
        binding.tvAppearanceValue.setText(
                THEME_LABELS[themeIndex(ThemeManager.getTheme(this))]);

        binding.rowAppearance.setOnClickListener(v -> showAppearanceDialog());
    }

    private void showAppearanceDialog() {
        int current = themeIndex(ThemeManager.getTheme(this));

        new MaterialAlertDialogBuilder(this)
                .setTitle("Appearance")
                .setSingleChoiceItems(THEME_LABELS, current, (dialog, which) -> {
                    dialog.dismiss();
                    if (which != current) {
                        ThemeManager.saveTheme(this, THEME_VALUES[which]);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
