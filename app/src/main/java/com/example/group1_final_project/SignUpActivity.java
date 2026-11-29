package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.group1_final_project.databinding.ActivitySignUpBinding;
import com.example.group1_final_project.utils.Validation;
import com.example.group1_final_project.utils.ValidationResult;
import com.example.group1_final_project.viewmodels.AuthState;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SignUpActivity extends AppCompatActivity {

    private ActivitySignUpBinding binding;
    private AuthViewModel authViewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignUpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        setupClearErrorOnType();
        setupClickListeners();
        observeAuthState();
    }

    private void setupClickListeners() {
        // Back button
        binding.btnBack.setOnClickListener(v -> finish());

        // Sign Up button
        binding.btnSignUp.setOnClickListener(v -> performSignUp());

        // Go back to Login screen
        binding.tvLogin.setOnClickListener(v -> finish());
    }

    private void performSignUp() {
        String name = binding.etName.getText() != null
                ? binding.etName.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null
                ? binding.etConfirmPassword.getText().toString() : "";

        // Clear previous errors
        binding.tilName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
        binding.tvError.setVisibility(View.GONE);

        // Validate all fields so every invalid box turns #E5484D at once
        boolean isValid = true;

        ValidationResult nameResult = Validation.validateName(name);
        if (nameResult instanceof ValidationResult.Error) {
            binding.tilName.setError(((ValidationResult.Error) nameResult).getMessage());
            isValid = false;
        }

        ValidationResult emailResult = Validation.validateEmail(email);
        if (emailResult instanceof ValidationResult.Error) {
            binding.tilEmail.setError(((ValidationResult.Error) emailResult).getMessage());
            isValid = false;
        }

        ValidationResult passwordResult = Validation.validatePassword(password);
        if (passwordResult instanceof ValidationResult.Error) {
            binding.tilPassword.setError(((ValidationResult.Error) passwordResult).getMessage());
            isValid = false;
        }

        ValidationResult confirmResult = Validation.validateConfirmPassword(password, confirmPassword);
        if (confirmResult instanceof ValidationResult.Error) {
            binding.tilConfirmPassword.setError(((ValidationResult.Error) confirmResult).getMessage());
            isValid = false;
        }

        if (!isValid) {
            return;
        }

        // Call your AuthViewModel sign-up method (adjust method name/params if needed)
        authViewModel.signUp(email, password, name);
    }

    // Automatically removes the red border when the user starts typing again
    private void setupClearErrorOnType() {
        clearErrorWhenTyping(binding.etName, binding.tilName);
        clearErrorWhenTyping(binding.etEmail, binding.tilEmail);
        clearErrorWhenTyping(binding.etPassword, binding.tilPassword);
        clearErrorWhenTyping(binding.etConfirmPassword, binding.tilConfirmPassword);
    }

    private void clearErrorWhenTyping(TextInputEditText editText, TextInputLayout textInputLayout) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (textInputLayout.getError() != null) {
                    textInputLayout.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void observeAuthState() {
        authViewModel.getAuthState().observe(this, state -> {
            if (state instanceof AuthState.Loading) {
                binding.progressBar.setVisibility(View.VISIBLE);
                binding.btnSignUp.setVisibility(View.INVISIBLE);
                binding.btnSignUp.setEnabled(false);

            } else if (state instanceof AuthState.Success) {
                String name = ((AuthState.Success) state).getName();
                binding.progressBar.setVisibility(View.INVISIBLE);
                binding.btnSignUp.setEnabled(true);

                Toast.makeText(this, "Account created! Welcome, " + name + "!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra("USER_NAME", name);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();

            } else if (state instanceof AuthState.Error) {
                binding.progressBar.setVisibility(View.INVISIBLE);
                binding.btnSignUp.setVisibility(View.VISIBLE);
                binding.btnSignUp.setEnabled(true);
                showError(((AuthState.Error) state).getMessage());
            }
        });
    }

    private void showError(@NonNull String message) {
        binding.tvError.setText(message);
        binding.tvError.setVisibility(View.VISIBLE);
    }
}