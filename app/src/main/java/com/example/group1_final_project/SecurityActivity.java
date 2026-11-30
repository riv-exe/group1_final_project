package com.example.group1_final_project;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.group1_final_project.databinding.ActivitySecurityBinding;
import com.example.group1_final_project.viewmodels.AuthState;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserInfo;

public class SecurityActivity extends AppCompatActivity {

    private ActivitySecurityBinding binding;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;

    // Google re-authentication
    private GoogleSignInClient googleClient;
    private ActivityResultLauncher<android.content.Intent> googleReauthLauncher;
    private AlertDialog pendingDeleteDialog;
    private Button pendingDeleteBtn;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySecurityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        setUpGoogleReauth();
        loadUserData();
        setUpPasswordRow();
        setUpClickListener();
        observeAuthState();
    }

    private void setUpClickListener() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.rowDeleteAccount.setOnClickListener(v -> showDeleteAccountDialog());
    }

    private void loadUserData() {
        if (currentUser == null) {
            return;
        }

        authViewModel.getUserData(currentUser.getUid(), userData -> {
            if (userData == null || isFinishing() || isDestroyed()) {
                return;
            }

            binding.email.setText(userData.getEmail());
        });
    }

    /** Does this account have an email/password login? */
    private boolean userHasPassword() {
        if (currentUser == null) return false;
        for (UserInfo info : currentUser.getProviderData()) {
            if ("password".equals(info.getProviderId())) return true;
        }
        return false;
    }

    private void setUpPasswordRow() {
        if (userHasPassword()) {
            binding.rowPassword.setOnClickListener(v ->
                    startActivity(new Intent(this, ChangePasswordActivity.class)));
        } else {
            binding.rowPassword.setVisibility(View.GONE);
        }
    }

    // ---------------------------------------------------------------
    // Google re-authentication
    // ---------------------------------------------------------------

    /** Must run in onCreate (launchers have to be registered before the activity starts). */
    private void setUpGoogleReauth() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleClient = GoogleSignIn.getClient(this, gso);

        googleReauthLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                        // User closed the Google picker
                        resetPendingDeleteButton();
                        return;
                    }

                    try {
                        GoogleSignInAccount account = GoogleSignIn
                                .getSignedInAccountFromIntent(result.getData())
                                .getResult(ApiException.class);

                        AuthCredential credential =
                                GoogleAuthProvider.getCredential(account.getIdToken(), null);

                        currentUser.reauthenticate(credential).addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                performDelete(pendingDeleteDialog, pendingDeleteBtn);
                            } else {
                                resetPendingDeleteButton();
                                Toast.makeText(this,
                                        "That Google account doesn't match this account.",
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    } catch (ApiException e) {
                        resetPendingDeleteButton();
                        Toast.makeText(this, "Google sign-in failed. Try again.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void startGoogleReauth(AlertDialog dialog, Button deleteBtn) {
        pendingDeleteDialog = dialog;
        pendingDeleteBtn = deleteBtn;
        deleteBtn.setEnabled(false);

        // Sign out of the cached Google session first so the account picker always shows
        googleClient.signOut().addOnCompleteListener(task ->
                googleReauthLauncher.launch(googleClient.getSignInIntent()));
    }

    private void resetPendingDeleteButton() {
        if (pendingDeleteBtn != null) {
            pendingDeleteBtn.setEnabled(true);
        }
    }

    // ---------------------------------------------------------------
    // Delete account dialog
    // ---------------------------------------------------------------

    private void showDeleteAccountDialog() {
        if (currentUser == null) return;

        final boolean needsPassword = userHasPassword();

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_delete_account, null);
        TextView tvMessage = dialogView.findViewById(R.id.tvDeleteMessage);
        TextInputLayout tilPassword = dialogView.findViewById(R.id.tilDeletePassword);
        TextInputEditText etPassword = dialogView.findViewById(R.id.etDeletePassword);

        if (!needsPassword) {
            tilPassword.setVisibility(View.GONE);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_App_RoundedDialog)
                .setTitle("Delete account?")
                .setView(dialogView)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(needsPassword ? "Delete" : "Confirm", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button deleteBtn = dialog.getButton(DialogInterface.BUTTON_POSITIVE);

            deleteBtn.setOnClickListener(v -> {
                tilPassword.setError(null);

                if (!needsPassword) {
                    startGoogleReauth(dialog, deleteBtn);
                    return;
                }

                String password = etPassword.getText() == null
                        ? "" : etPassword.getText().toString();

                if (TextUtils.isEmpty(password)) {
                    tilPassword.setError("Enter your current password");
                    return;
                }

                deleteBtn.setEnabled(false);

                AuthCredential credential =
                        EmailAuthProvider.getCredential(currentUser.getEmail(), password);

                currentUser.reauthenticate(credential).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        performDelete(dialog, deleteBtn);
                    } else {
                        deleteBtn.setEnabled(true);
                        tilPassword.setError("Incorrect password");
                    }
                });
            });
        });

        dialog.show();
    }

    private void performDelete(AlertDialog dialog, Button deleteBtn) {
        authViewModel.deleteUserAccount(new AuthViewModel.DeleteCallback() {
            @Override
            public void onSuccess() {
                dialog.dismiss();
                Toast.makeText(SecurityActivity.this,
                        "Account deleted successfully!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(SecurityActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onFailure(String error) {
                if (!isFinishing() && !isDestroyed()) {
                    deleteBtn.setEnabled(true);
                    Toast.makeText(SecurityActivity.this, error, Toast.LENGTH_SHORT).show();
                }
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
}