package com.example.group1_final_project;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.group1_final_project.databinding.ActivityAboutBinding;

public class AboutActivity extends AppCompatActivity {

    private ActivityAboutBinding binding;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAboutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        binding.btnBack.setOnClickListener(v -> finish());

        showVersion();

        setUpCollapsible(binding.headerTerms, binding.contentTerms, binding.chevronTerms);
        setUpCollapsible(binding.headerPrivacy, binding.contentPrivacy, binding.chevronPrivacy);
        setUpCollapsible(binding.headerContributors, binding.contentContributors, binding.chevronContributors);
    }

    private void setUpCollapsible(View header, View content, ImageView chevron) {
        header.setOnClickListener(v -> {
            boolean expand = content.getVisibility() != View.VISIBLE;
            content.setVisibility(expand ? View.VISIBLE : View.GONE);
            chevron.animate()
                    .rotation(expand ? 90f : 0f)
                    .setDuration(200)
                    .start();
        });
    }

    private void showVersion() {
        try {
            String version = getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
            binding.tvVersion.setText("Version " + version);
        } catch (PackageManager.NameNotFoundException e) {
            binding.tvVersion.setText("");
        }
    }
}