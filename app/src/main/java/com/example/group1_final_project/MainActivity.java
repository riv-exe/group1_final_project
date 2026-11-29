package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.group1_final_project.databinding.ActivityMainBinding;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ChatViewModel viewModel;
    private ChatAdapter adapter;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;
    private boolean autoScroll = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);
        adapter = new ChatAdapter();

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        binding.rvChat.setLayoutManager(layoutManager);
        binding.rvChat.setAdapter(adapter);
        binding.rvChat.setItemAnimator(null);

        binding.rvChat.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    autoScroll = false;
                }
            }

            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                int total = layoutManager.getItemCount();
                if (total == 0) return;
                int lastVisible = layoutManager.findLastCompletelyVisibleItemPosition();
                if (lastVisible >= total - 1) {
                    autoScroll = true;
                }
            }
        });

        viewModel.getMessages().observe(this, messages -> {
            adapter.submitMessages(messages);

            boolean hasMessages = messages != null && !messages.isEmpty();
            int emptyVisibility = hasMessages ? View.GONE : View.VISIBLE;
            binding.tvEmptylogo.setVisibility(emptyVisibility);
            binding.tvEmptyPrompt.setVisibility(emptyVisibility);

            if (hasMessages && autoScroll) {
                binding.rvChat.scrollToPosition(messages.size() - 1);
            }
        });

        viewModel.getLoading().observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            binding.btnSend.setEnabled(!busy);
        });

        binding.btnSend.setOnClickListener(view -> {
            String message = binding.etMessage.getText().toString().trim();

            if (message.isEmpty()) {
                Toast.makeText(this, "Please enter a message",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            autoScroll = true;
            viewModel.sendMessage(message);
            binding.etMessage.getText().clear();
        });

        setupDrawer();
        updateProfile();

        binding.profile.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            startActivity(intent);
        });

        binding.btnNewConversation.setOnClickListener(v -> {
            viewModel.startNewConversation();
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        });


        ConversationAdapter conversationAdapter = new ConversationAdapter(
                conversation -> {
                    autoScroll = true;
                    viewModel.loadConversation(conversation.getId());
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                },
                conversation -> {
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Delete conversation?")
                            .setMessage("\"" + conversation.getTitle() + "\" will be permanently deleted.")
                            .setPositiveButton("Delete", (dialog, which) ->
                                    viewModel.deleteConversation(conversation.getId()))
                            .setNegativeButton("Cancel", null)
                            .show();
                }
        );

        binding.rvConversations.setLayoutManager(
                new LinearLayoutManager(this)
        );

        binding.rvConversations.setAdapter(conversationAdapter);

        viewModel.getConversations().observe(this, conversationAdapter::setConversations);
        viewModel.loadConversations();
    }

    private void updateProfile() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            return;
        }

        authViewModel.getUserData(currentUser.getUid(), userData -> {
            if (userData == null || isFinishing() || isDestroyed()) {
                return;
            }

            String profileUrl = userData.getProfileUrl();

            if (profileUrl != null && !profileUrl.isEmpty()) {
                Glide.with(this)
                        .load(profileUrl)
                        .placeholder(R.drawable.default_profile)
                        .error(R.drawable.default_profile)
                        .into(binding.profile);
            }
        });
    }

    private void setupDrawer() {
        binding.btnMenu.setOnClickListener(v -> {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager)
                            getSystemService(INPUT_METHOD_SERVICE);

            imm.hideSoftInputFromWindow(binding.etMessage.getWindowToken(), 0);
            binding.etMessage.clearFocus();
            binding.drawerLayout.openDrawer(GravityCompat.START);
        });

        binding.btnSettings.setOnClickListener(v ->
                binding.drawerLayout.closeDrawer(GravityCompat.START));

//        binding.btnLogout.setOnClickListener(v -> {
//            authViewModel.signOut();
//
//            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
//            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
//                    Intent.FLAG_ACTIVITY_CLEAR_TASK);
//
//            startActivity(intent);
//            finish();
//        });
    }
}