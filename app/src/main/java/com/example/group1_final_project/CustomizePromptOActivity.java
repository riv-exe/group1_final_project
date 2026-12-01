package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.group1_final_project.databinding.ActivityCustomizePromptOBinding;
import com.example.group1_final_project.viewmodels.AuthViewModel;

public class CustomizePromptOActivity extends AppCompatActivity {

    private ActivityCustomizePromptOBinding binding;
    private AuthViewModel authViewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCustomizePromptOBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        setUpClickListener();
        setUpExpandableSections();
    }

    private void setUpClickListener() {
        binding.btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void setUpExpandableSections() {
        setupExpandable(
                binding.rowCustomizePromptO,
                binding.contentCustomize,
                binding.chevronCustomize
        );

        setupExpandable(
                binding.rowMemory,
                binding.contentMemory,
                binding.chevronMemory
        );
    }

    private void setupExpandable(View header, View content, View chevron) {
        header.setOnClickListener(v -> {
            boolean expanding = content.getVisibility() != View.VISIBLE;

            content.setVisibility(expanding ? View.VISIBLE : View.GONE);

            chevron.animate()
                    .rotation(expanding ? 90f : 0f)
                    .setDuration(200)
                    .start();
        });
    }
}