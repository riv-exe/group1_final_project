package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.group1_final_project.databinding.ActivityEditProfileBinding;
import com.example.group1_final_project.databinding.ActivityProfileBinding;
import com.example.group1_final_project.viewmodels.AuthState;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private ActivityEditProfileBinding edit;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;
    private final DatabaseReference usersRef =
            FirebaseDatabase.getInstance().getReference("users");

    private boolean editing = false;
    private long birthdayMillis = -1;
    private OnBackPressedCallback backCallback;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        edit = ActivityEditProfileBinding.inflate(getLayoutInflater());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();

        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showViewMode();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backCallback);

        setupViewModeListeners();
        setupEditModeListeners();
        observeAuthState();

        showViewMode();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!editing) loadUserData();
    }

    private void showViewMode() {
        editing = false;
        backCallback.setEnabled(false);
        setContentView(binding.getRoot());
        loadUserData();
    }

    private void showEditMode() {
        editing = true;
        backCallback.setEnabled(true);
        setContentView(edit.getRoot());
        loadEditFields();
    }

    private void setupViewModeListeners() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnEditProfile.setOnClickListener(v -> showEditMode());
        binding.btnLogout.setOnClickListener(v -> authViewModel.signOut());
    }

    private void loadUserData() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) return;

        authViewModel.getUserData(currentUser.getUid(), userData -> {
            if (userData == null || isFinishing() || isDestroyed()) return;

            SimpleDateFormat dateFormat =
                    new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            SimpleDateFormat loginTimeFormat =
                    new SimpleDateFormat("HH:mm", Locale.getDefault());

            Date createdDate = new Date(userData.getCreatedAt());
            Date lastLoginDate = new Date(userData.getLastLogin());

            String shownName = !isEmpty(userData.getDisplayName())
                    ? userData.getDisplayName() : userData.getName();

            binding.name.setText(shownName);
            binding.tvEmail.setText(userData.getEmail());
            binding.tvEmailDetail.setText(userData.getEmail());
            binding.tvMemberSince.setText(dateFormat.format(createdDate));
            binding.tvLastLoginDate.setText(dateFormat.format(lastLoginDate));
            binding.tvLastLoginTime.setText(loginTimeFormat.format(lastLoginDate));

            binding.tvDisplayName.setText(orNotSet(shownName));
            binding.tvUsername.setText(isEmpty(userData.getUsername())
                    ? "Not set" : "@" + userData.getUsername());
            binding.tvBio.setText(orNotSet(userData.getBio()));
            binding.tvGender.setText(orNotSet(userData.getGender()));
            binding.tvLocation.setText(orNotSet(userData.getLocation()));
            binding.tvBirthday.setText(userData.getBirthday() == -1
                    ? "Not set" : formatDate(userData.getBirthday()));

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

    private void setupEditModeListeners() {
        edit.btnBack.setOnClickListener(v -> showViewMode());

        edit.actGender.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                new String[]{"Male", "Female", "Non-binary", "Prefer not to say"}));

        edit.etBirthday.setOnClickListener(v -> {
            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Select birthday")
                    .build();
            picker.addOnPositiveButtonClickListener(selection -> {
                birthdayMillis = selection;
                edit.etBirthday.setText(formatDate(selection));
            });
            picker.show(getSupportFragmentManager(), "birthday");
        });

        edit.btnSave.setOnClickListener(v -> saveProfile());
    }

    private void loadEditFields() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        edit.etEmail.setText(user.getEmail());

        authViewModel.getUserData(user.getUid(), userData -> {
            if (userData == null || isFinishing() || isDestroyed()) return;

            edit.etDisplayName.setText(userData.getName());
            edit.etUsername.setText(userData.getUsername());
            edit.etBio.setText(userData.getBio());
            edit.etLocation.setText(userData.getLocation());
            edit.actGender.setText(userData.getGender(), false);

            if (userData.getBirthday() != -1) {
                birthdayMillis = userData.getBirthday();
                edit.etBirthday.setText(formatDate(birthdayMillis));
            } else {
                birthdayMillis = -1;
                edit.etBirthday.setText("");
            }
        });
    }

    private void saveProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        String username = edit.etUsername.getText().toString().trim();
        if (username.isEmpty()) {
            edit.tilUsername.setError("Username is required");
            return;
        }
        edit.tilUsername.setError(null);

        Map<String, Object> data = new HashMap<>();
        data.put("displayName", edit.etDisplayName.getText().toString().trim());
        data.put("username", username);
        data.put("bio", edit.etBio.getText().toString().trim());
        data.put("location", edit.etLocation.getText().toString().trim());
        data.put("gender", edit.actGender.getText().toString().trim());
        data.put("birthday", birthdayMillis);

        usersRef.child(user.getUid())
                .updateChildren(data)
                .addOnSuccessListener(a -> {
                    Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                    showViewMode();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Save failed", Toast.LENGTH_SHORT).show());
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

    private String formatDate(long millis) {
        return new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(new Date(millis));
    }

    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private String orNotSet(String s) {
        return isEmpty(s) ? "Not set" : s;
    }
}