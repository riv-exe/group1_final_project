package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.group1_final_project.databinding.ActivityGetStartedBinding;
import com.example.group1_final_project.utils.ThemeManager;
import com.example.group1_final_project.viewmodels.AuthState;
import com.example.group1_final_project.viewmodels.AuthViewModel;

public class GetStartedActivity extends AppCompatActivity {

    private ActivityGetStartedBinding binding;
    private AuthViewModel authViewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.applyTheme(ThemeManager.getTheme(this));

        binding = ActivityGetStartedBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Glide.with(this)
                .asGif()
                .load(R.drawable.animated_logo_transparent)
                .into(binding.ivLogo);

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        binding.btnSignIn.setOnClickListener(v -> {
            Intent intent = new Intent(GetStartedActivity.this, LoginActivity.class);
            startActivity(intent);
        });

        binding.btnSignUp.setOnClickListener(v -> {
            Intent intent = new Intent(GetStartedActivity.this, SignUpActivity.class);
            startActivity(intent);
        });

        observeAuthState();
    }

    private void observeAuthState() {
        authViewModel.getAuthState().observe(this, state -> {
            if (state instanceof AuthState.Success) {
                String name = ((AuthState.Success) state).getName();

                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra("USER_NAME", name);
                startActivity(intent);
                finish();
            }
        });
    }
}