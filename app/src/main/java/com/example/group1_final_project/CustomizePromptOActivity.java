
package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.group1_final_project.databinding.ActivityCustomizePromptOBinding;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.firebase.auth.FirebaseAuth;

public class CustomizePromptOActivity extends AppCompatActivity {

    private ActivityCustomizePromptOBinding binding;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCustomizePromptOBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();

        setUpClickListener();
        setUpExpandableSections();
        loadUserData();
    }

    private void setUpClickListener() {
        binding.btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
            finish();
        });

        binding.btnSavePersonality.setOnClickListener(v -> {
            String instruction = binding.etPersonality.getText().toString().trim();

            authViewModel.setCustomInstruction(auth.getCurrentUser().getUid(), instruction,
                    new AuthViewModel.SaveInstructionCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(CustomizePromptOActivity.this,
                                    "Personality saved successfully!", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Toast.makeText(CustomizePromptOActivity.this,
                                    "Failed to save personality.", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    private void loadUserData() {
        authViewModel.getCustomInstruction(auth.getCurrentUser().getUid(),
                new AuthViewModel.GetCustomInstructionCallback() {
                    @Override
                    public void onSuccess(String data) {
                        binding.etPersonality.setText(data);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(CustomizePromptOActivity.this,
                                "Failed to load personality.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setUpExpandableSections() {
        setupExpandable(
                binding.rowCustomizePromptO,
                binding.contentCustomize,
                binding.chevronCustomize
        );

//        setupExpandable(
//                binding.rowMemory,
//                binding.contentMemory,
//                binding.chevronMemory
//        );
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
