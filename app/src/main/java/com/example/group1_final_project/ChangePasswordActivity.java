package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.group1_final_project.databinding.ActivityChangePasswordBinding;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangePasswordActivity extends AppCompatActivity {

    private ActivityChangePasswordBinding binding;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;


    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        setUpClickListener();
    }

    private void setUpClickListener() {
        binding.btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
        });

        binding.btnSavePassword.setOnClickListener(v -> {
            changePass(binding.etCurrentPassword.getText().toString(), binding.etNewPassword.getText().toString());
        });
    }

    private void changePass(String currentPass, String newPass) {
        AuthCredential credential = EmailAuthProvider.getCredential(
                currentUser.getEmail(), currentPass
        );

        currentUser.reauthenticate(credential)
                .addOnSuccessListener(unused -> {
                    currentUser.updatePassword(newPass)
                            .addOnSuccessListener(v -> {
                                Toast.makeText(
                                        ChangePasswordActivity.this,
                                        "Password changed!",
                                        Toast.LENGTH_SHORT
                                ).show();

                                Intent intent = new Intent(this, SecurityActivity.class);
                                startActivity(intent);
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(
                                        ChangePasswordActivity.this,
                                        e.getMessage(),
                                        Toast.LENGTH_SHORT
                                ).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(
                            ChangePasswordActivity.this,
                            "Current password is incorrect or authentication failed.",
                            Toast.LENGTH_SHORT
                    ).show();
                });

    }
}
