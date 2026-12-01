package com.example.group1_final_project;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.group1_final_project.databinding.ActivityMainBinding;
import com.example.group1_final_project.models.UserData;
import com.example.group1_final_project.utils.ThemeManager;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;



import android.content.ActivityNotFoundException;
import android.speech.RecognizerIntent;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ChatViewModel viewModel;
    private ChatAdapter adapter;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;
    private boolean autoScroll = true;
    private boolean hasMessages = false;
    private boolean isLoading = false;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.applyTheme(ThemeManager.getTheme(this));

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auth = FirebaseAuth.getInstance();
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

        binding.btnSend.setEnabled(false);

        binding.etMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateEmptyStateViews(true);
                updateSendButtonState();
            }
        });

        viewModel.getMessages().observe(this, messages -> {
            adapter.submitMessages(messages);

            hasMessages = messages != null && !messages.isEmpty();
            updateEmptyStateViews(true);

            if (hasMessages && autoScroll) {
                binding.rvChat.scrollToPosition(messages.size() - 1);
            }
        });

        viewModel.getLoading().observe(this, loading -> {
            isLoading = Boolean.TRUE.equals(loading);
            updateSendButtonState();
        });

        binding.btnSend.setOnClickListener(view -> {
            String message = binding.etMessage.getText().toString().trim();

            if (message.isEmpty()) {
                Toast.makeText(this, "Please enter a message",
                        Toast.LENGTH_SHORT).show();
                updateSendButtonState();
                return;
            }

            autoScroll = true;
            viewModel.sendMessage(message);
            binding.etMessage.getText().clear();
        });

        setupDrawer();
        loadUserData();
        updateProfile();


        binding.profile.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            startActivity(intent);
        });



        binding.btnMic.setOnClickListener(view -> {
            if (isLoading || !binding.etMessage.isEnabled()) {
                return;
            }
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            );
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message...");

            try {
                speechLauncher.launch(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(
                        this,
                        "Speech recognition is not supported on this device",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        binding.btnNewConversationOnHome.setOnClickListener(v -> {
            viewModel.startNewConversation();
            binding.drawerLayout.closeDrawer(GravityCompat.START);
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

        binding.btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
        });
    }

    private boolean hasDraftText() {
        CharSequence text = binding.etMessage.getText();
        return text != null && text.toString().trim().length() > 0;
    }

    private void updateSendButtonState() {
        boolean canSend = !isLoading && hasDraftText();
        binding.btnSend.setEnabled(canSend);
        binding.btnSend.setAlpha(canSend ? 1.0f : 0.70f);
    }


    private void setMessageInputEnabled(boolean enabled) {
        binding.etMessage.setEnabled(enabled);
        binding.etMessage.setFocusable(enabled);
        binding.etMessage.setFocusableInTouchMode(enabled);
        binding.btnSend.setEnabled(enabled && !isLoading && hasDraftText());

        if (!enabled) {
            binding.etMessage.clearFocus();
        }
    }

    private void updateEmptyStateViews(boolean animate) {
        boolean shouldShowEmpty = !hasMessages && !hasDraftText();
        setViewFadeVisibility(binding.tvEmptylogo, shouldShowEmpty, animate);
        setViewFadeVisibility(binding.tvEmptyPrompt, shouldShowEmpty, animate);
    }

    private void setViewFadeVisibility(View view, boolean visible, boolean animate) {
        long duration = animate ? 180L : 0L;
        view.animate().cancel();

        if (visible) {
            if (view.getVisibility() != View.VISIBLE) {
                view.setAlpha(0f);
                view.setVisibility(View.VISIBLE);
            }
            view.animate()
                    .alpha(1f)
                    .setDuration(duration)
                    .withEndAction(null)
                    .start();
        } else {
            if (view.getVisibility() != View.VISIBLE) {
                view.setAlpha(0f);
                view.setVisibility(View.GONE);
                return;
            }
            view.animate()
                    .alpha(0f)
                    .setDuration(duration)
                    .withEndAction(() -> {
                        if (!hasMessages && !hasDraftText()) {
                            view.setVisibility(View.GONE);
                        }
                    })
                    .start();
        }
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


        binding.drawerLayout.addDrawerListener(new androidx.drawerlayout.widget.DrawerLayout.DrawerListener() {
            @Override
            public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {
                if (slideOffset > 0.05f) {
                    setMessageInputEnabled(false);
                }
            }

            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                setMessageInputEnabled(false);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                setMessageInputEnabled(true);
            }

            @Override
            public void onDrawerStateChanged(int newState) {
                if (newState == androidx.drawerlayout.widget.DrawerLayout.STATE_IDLE
                        && !binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    setMessageInputEnabled(true);
                }
            }
        });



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


    private void loadUserData() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            return;
        }

        authViewModel.getUserData(currentUser.getUid(), userData -> {
            if (userData == null || isFinishing() || isDestroyed()) {
                return;
            }

            binding.nameDrawerMain.setText(userData.getName());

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

    private void getCustomInstruction() {
        authViewModel
                .getCustomInstruction(auth.getCurrentUser().getUid(), new AuthViewModel.GetCustomInstructionCallback() {
                    @Override
                    public void onSuccess(String data) {
                        authViewModel.getUserData(auth.getCurrentUser().getUid(), new AuthViewModel.UserDataCallback() {
                            @Override
                            public void onResult(@Nullable UserData userData) {
                                viewModel.setUserData(
                                        userData.getName(),
                                        userData.getUsername(),
                                        userData.getEmail(),
                                        userData.getBio(),
                                        userData.getBirthday(),
                                        userData.getGender(),
                                        userData.getLocation(),
                                        data);
                            }
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e("CUSTOM_AI", "Failed to retrieve custom instruction", e);
                    }
                });
    }


    private final ActivityResultLauncher<Intent> speechLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            ArrayList<String> matches = result.getData()
                                    .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                            if (matches != null && !matches.isEmpty()) {
                                String spoken = matches.get(0).trim();
                                if (!spoken.isEmpty()) {
                                    String current = binding.etMessage.getText() != null
                                            ? binding.etMessage.getText().toString().trim()
                                            : "";
                                    String updated = current.isEmpty()
                                            ? spoken
                                            : current + " " + spoken;
                                    binding.etMessage.setText(updated);
                                    binding.etMessage.setSelection(updated.length());
                                }
                            }
                        }
                    }
            );

    @Override
    protected void onResume() {
        super.onResume();
        Log.e("CUSTOM_AI", "Failed to retrieve custom instruction");
        loadUserData();
        getCustomInstruction();
    }


}