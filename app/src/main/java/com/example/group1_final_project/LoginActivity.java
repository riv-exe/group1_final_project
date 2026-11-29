package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.group1_final_project.databinding.ActivityLoginBinding;
import com.example.group1_final_project.utils.Validation;
import com.example.group1_final_project.utils.ValidationResult;
import com.example.group1_final_project.viewmodels.AuthState;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthViewModel authViewModel;

    // Google Sign Up Launcher (for new account creation)
    private final ActivityResultLauncher<Intent> googleSignUpLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        android.util.Log.d("GOOGLE_AUTH",
                                "Result code: " + result.getResultCode());

                        Intent data = result.getData();

                        Task<GoogleSignInAccount> task =
                                GoogleSignIn.getSignedInAccountFromIntent(data);

                        try {
                            GoogleSignInAccount account =
                                    task.getResult(ApiException.class);

                            if (account.getIdToken() != null) {
                                authViewModel.signUpWithGoogle(
                                        account.getIdToken());
                            }

                        } catch (ApiException e) {
                            android.util.Log.e("GOOGLE_AUTH",
                                    "Google Sign-In error code: "
                                            + e.getStatusCode(), e);
                        }
                    });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        authViewModel.setupGoogleSignUp(this);

        setupClearErrorOnType();
        setupClickListeners();
        observeAuthState();
    }

    private void performSignIn() {
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";

        // Clear previous errors before validating again
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        boolean isValid = true;

        ValidationResult emailValidation = Validation.validateEmail(email);
        if (emailValidation instanceof ValidationResult.Error) {
            binding.tilEmail.setError(((ValidationResult.Error) emailValidation).getMessage());
            isValid = false;
        }

        ValidationResult passwordValidation = Validation.validatePassword(password);
        if (passwordValidation instanceof ValidationResult.Error) {
            binding.tilPassword.setError(((ValidationResult.Error) passwordValidation).getMessage());
            isValid = false;
        }

        if (!isValid) {
            return;
        }

        authViewModel.signIn(email, password);
    }

    private void setupClearErrorOnType() {
        clearErrorWhenTyping(binding.etEmail, binding.tilEmail);
        clearErrorWhenTyping(binding.etPassword, binding.tilPassword);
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

    private void setupClickListeners() {
        // Back button
        binding.btnBack.setOnClickListener(v -> finish());

        // Email/Password Sign In
        binding.btnSignIn.setOnClickListener(v -> performSignIn());

        // Google Sign Up Button
        binding.btnGoogleSignUp.setOnClickListener(v -> {
            authViewModel.getGoogleSignUpIntent(intent ->
                    googleSignUpLauncher.launch(intent)
            );
        });

        // Navigate to Sign Up screen (for email sign up)
        binding.tvSignUp.setOnClickListener(v ->
                startActivity(new Intent(this, SignUpActivity.class)));
    }

    private void observeAuthState() {
        authViewModel.getAuthState().observe(this, state -> {
            if (state instanceof AuthState.Loading) {
                binding.progressBar.setVisibility(View.VISIBLE);
                binding.btnSignIn.setEnabled(false);
                binding.btnGoogleSignUp.setEnabled(false);

            } else if (state instanceof AuthState.Success) {
                String name = ((AuthState.Success) state).getName();
                binding.progressBar.setVisibility(View.GONE);
                binding.btnSignIn.setEnabled(true);
                binding.btnGoogleSignUp.setEnabled(true);

                Toast.makeText(this, "Welcome, " + name + "!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra("USER_NAME", name);
                startActivity(intent);
                finish();

            } else if (state instanceof AuthState.Error) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnSignIn.setEnabled(true);
                binding.btnGoogleSignUp.setEnabled(true);
                showError(((AuthState.Error) state).getMessage());
            }
        });
    }

    private void showError(@NonNull String message) {
        String displayMessage = isInvalidCredentialsMessage(message)
                ? "Incorrect email or password"
                : message;

        binding.tilEmail.setError(" ");
        View emailErrorView = binding.tilEmail.findViewById(
                com.google.android.material.R.id.textinput_error);
        if (emailErrorView != null) {
            emailErrorView.setVisibility(View.GONE);
        }

        binding.tilPassword.setError(displayMessage);
        Toast.makeText(this, displayMessage, Toast.LENGTH_LONG).show();
    }

    private boolean isInvalidCredentialsMessage(@NonNull String message) {
        String lower = message.toLowerCase();
        return lower.contains("auth credential")
                || lower.contains("credential is incorrect")
                || lower.contains("malformed or has expired");
    }
}