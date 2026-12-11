package com.example.group1_final_project;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.drawable.AnimationDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.group1_final_project.databinding.ActivityMainBinding;
import com.example.group1_final_project.models.UserData;
import com.example.group1_final_project.utils.ThemeManager;
import com.example.group1_final_project.viewmodels.AuthViewModel;
import com.example.group1_final_project.viewmodels.ChatViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final long FADE_DURATION_MS = 180L;
    private static final float SEND_ENABLED_ALPHA = 1.0f;
    private static final float SEND_DISABLED_ALPHA = 0.70f;

    private ActivityMainBinding binding;
    private ChatViewModel viewModel;
    private AuthViewModel authViewModel;
    private FirebaseAuth auth;
    private ChatAdapter adapter;

    private boolean autoScroll = true;
    private boolean hasMessages = false;
    private boolean isLoading = false;

    private final ActivityResultLauncher<Intent> speechLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                            return;
                        }
                        ArrayList<String> matches = result.getData()
                                .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                        if (matches != null && !matches.isEmpty()) {
                            appendToDraft(matches.get(0).trim());
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.applyTheme(ThemeManager.getTheme(this));

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        initDependencies();

        setupChatList();
        setupMessageInput();
        setupEmptyState();
        setupMic();
        setupDrawer();
        setupConversationList();
        setupNavigation();

        observeViewModel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUser();
    }

    private void initDependencies() {
        auth = FirebaseAuth.getInstance();
        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);
        adapter = new ChatAdapter();
    }


    private void setupChatList() {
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
    }



    private void setupMessageInput() {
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

        binding.btnSend.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {
        String message = getDraftText();
        if (message.isEmpty()) return;

        autoScroll = true;
        viewModel.sendMessage(message);
        binding.etMessage.getText().clear();
    }

    private String getDraftText() {
        CharSequence text = binding.etMessage.getText();
        return text == null ? "" : text.toString().trim();
    }

    private boolean hasDraftText() {
        return !getDraftText().isEmpty();
    }

    private void appendToDraft(String spoken) {
        if (spoken.isEmpty()) return;

        String current = getDraftText();
        String updated = current.isEmpty() ? spoken : current + " " + spoken;
        binding.etMessage.setText(updated);
        binding.etMessage.setSelection(updated.length());
    }

    private void updateSendButtonState() {
        boolean canSend = !isLoading && hasDraftText();
        binding.btnSend.setEnabled(canSend);
        binding.btnSend.setAlpha(canSend ? SEND_ENABLED_ALPHA : SEND_DISABLED_ALPHA);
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


    private void setupMic() {
        binding.btnMic.setOnClickListener(v -> {
            if (isLoading || !binding.etMessage.isEnabled()) return;

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message...");

            try {
                speechLauncher.launch(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this,
                        "Speech recognition is not supported on this device",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }


    private void setupEmptyState() {
        binding.tvEmptylogo.setImageResource(R.drawable.frame_loop);
        AnimationDrawable anim = (AnimationDrawable) binding.tvEmptylogo.getDrawable();
        anim.start();
    }

    private void updateEmptyStateViews(boolean animate) {
        boolean shouldShowEmpty = !hasMessages && !hasDraftText();
        setViewFadeVisibility(binding.tvEmptylogo, shouldShowEmpty, animate);
        setViewFadeVisibility(binding.tvEmptyPrompt, shouldShowEmpty, animate);
    }

    private void setViewFadeVisibility(View view, boolean visible, boolean animate) {
        long duration = animate ? FADE_DURATION_MS : 0L;
        view.animate().cancel();

        if (visible) {
            if (view.getVisibility() != View.VISIBLE) {
                view.setAlpha(0f);
                view.setVisibility(View.VISIBLE);
            }
            view.animate().alpha(1f).setDuration(duration).start();
            return;
        }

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


    private void setupDrawer() {
        binding.btnMenu.setOnClickListener(v -> {
            hideKeyboard();
            binding.drawerLayout.openDrawer(GravityCompat.START);
        });

        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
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
                if (newState == DrawerLayout.STATE_IDLE
                        && !binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    setMessageInputEnabled(true);
                }
            }
        });
    }

    private void closeDrawer() {
        binding.drawerLayout.closeDrawer(GravityCompat.START);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(binding.etMessage.getWindowToken(), 0);
        }
        binding.etMessage.clearFocus();
    }



    private void setupConversationList() {
        View.OnClickListener startNewConversation = v -> {
            viewModel.startNewConversation();
            closeDrawer();
        };
        binding.btnNewConversation.setOnClickListener(startNewConversation);
        binding.btnNewConversationOnHome.setOnClickListener(startNewConversation);

        ConversationAdapter conversationAdapter = new ConversationAdapter(
                conversation -> {
                    autoScroll = true;
                    viewModel.loadConversation(conversation.getId());
                    closeDrawer();
                },
                this::confirmDeleteConversation
        );

        binding.rvConversations.setLayoutManager(new LinearLayoutManager(this));
        binding.rvConversations.setAdapter(conversationAdapter);

        viewModel.getConversations().observe(this, conversationAdapter::setConversations);
        viewModel.loadConversations();
    }

    private void confirmDeleteConversation(Conversation conversation) {
        new AlertDialog.Builder(this)
                .setTitle("Delete conversation?")
                .setMessage("\"" + conversation.getTitle() + "\" will be permanently deleted.")
                .setPositiveButton("Delete", (dialog, which) ->
                        viewModel.deleteConversation(conversation.getId()))
                .setNegativeButton("Cancel", null)
                .show();
    }


    private void setupNavigation() {
        binding.profile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        binding.btnSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
    }


    private void observeViewModel() {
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
    }


    private void refreshUser() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) return;

        String uid = currentUser.getUid();

        authViewModel.getUserData(uid, userData -> {
            if (userData == null || isFinishing() || isDestroyed()) return;

            bindUserToDrawer(userData);
            loadCustomInstruction(uid, userData);
        });
    }

    private void bindUserToDrawer(UserData userData) {
        Log.d("DEBUGS", userData.getName());
        Log.d("DEBUGS", userData.getDisplayName());
        Log.d("DEBUGS", userData.getUsername());

        binding.nameDrawerMain.setText(userData.getDisplayName());

        Log.d("DEBUGS", binding.nameDrawerMain.getText().toString());
        Log.d("DEBUGS", userData.toString());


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
    }

    private void loadCustomInstruction(String uid, UserData userData) {
        authViewModel.getCustomInstruction(uid, new AuthViewModel.GetCustomInstructionCallback() {
            @Override
            public void onSuccess(String instruction) {
                if (isFinishing() || isDestroyed()) return;

                viewModel.setUserData(
                        userData.getName(),
                        userData.getUsername(),
                        userData.getEmail(),
                        userData.getBio(),
                        userData.getBirthday(),
                        userData.getGender(),
                        userData.getLocation(),
                        instruction);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Failed to retrieve custom instruction", e);
            }
        });
    }
}