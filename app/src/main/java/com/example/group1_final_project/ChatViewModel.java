package com.example.group1_final_project;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatViewModel extends ViewModel {
    // Local classroom demo only: never distribute a key in an APK.
    private static final String API_KEY = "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";
    private static final String MODEL = "openai/gpt-oss-20b";

    private static final long MIN_DELAY_MS = 18L;
    private static final long MAX_DELAY_MS = 90L;

    private final MutableLiveData<List<Message>> messages =
            new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> loading =
            new MutableLiveData<>(false);
    private final ExecutorService worker =
            Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean cleared;
    private Runnable typingRunnable;

    private final OkHttpClient client = new OkHttpClient.Builder()
            .callTimeout(60, TimeUnit.SECONDS).build();

    public LiveData<List<Message>> getMessages() { return messages; }
    public LiveData<Boolean> getLoading() { return loading; }

    private final JsonArray conversationHistory = new JsonArray();

    public void sendMessage(String prompt) {
        if (Boolean.TRUE.equals(loading.getValue())) return;
        if (prompt.trim().isEmpty()) return;

        if (API_KEY == null || API_KEY.trim().isEmpty()) {
            append(new Message("Set your Groq API key first.", false));
            return;
        }

        stopTyping();
        append(new Message(prompt, true));
        append(new Message("", false)); // Bot bubble that fills in as it types
        loading.setValue(true);

        worker.execute(() -> {
            String result;
            try {
                result = callGroqApi(prompt);
            } catch (Exception e) {
                result = "Request failed: " + e.getMessage();
            }
            final String reply = result;
            main.post(() -> {
                if (cleared) return;
                startTyping(reply);
            });
        });
    }

    private void startTyping(String fullText) {
        stopTyping();

        final int length = fullText.length();
        final int stepSize = length > 600 ? 4 : (length > 250 ? 3 : 2);
        final int[] index = {0};

        typingRunnable = new Runnable() {
            @Override
            public void run() {
                if (cleared) return;

                int next = Math.min(index[0] + stepSize, length);
                if (next < length) {
                    int space = fullText.indexOf(' ', next);
                    if (space != -1 && space - next <= 4) {
                        next = space + 1;
                    }
                }

                index[0] = next;
                updateLastMessage(fullText.substring(0, index[0]));

                if (index[0] < length) {
                    main.postDelayed(this, getDelayForChar(fullText.charAt(index[0] - 1)));
                } else {
                    typingRunnable = null;
                    loading.setValue(false);
                }
            }
        };

        main.post(typingRunnable);
    }

    private long getDelayForChar(char c) {
        if (c == '.' || c == '!' || c == '?' || c == '\n') {
            return MAX_DELAY_MS;
        }
        if (c == ',' || c == ';' || c == ':') {
            return 50L;
        }
        return MIN_DELAY_MS;
    }

    private void updateLastMessage(String text) {
        List<Message> current = messages.getValue();
        if (current == null || current.isEmpty()) return;

        List<Message> next = new ArrayList<>(current);
        int lastIndex = next.size() - 1;
        Message last = next.get(lastIndex);
        next.set(lastIndex, new Message(text, last.isUser()));
        messages.setValue(next);
    }

    private void stopTyping() {
        if (typingRunnable != null) {
            main.removeCallbacks(typingRunnable);
            typingRunnable = null;
        }
    }

    private String callGroqApi(String prompt) throws IOException {
        JsonObject user = new JsonObject();
        user.addProperty("role", "user");
        user.addProperty("content", prompt);
        conversationHistory.add(user);

        JsonObject json = new JsonObject();
        json.addProperty("model", MODEL);
        json.add("messages", conversationHistory);
        json.addProperty("max_completion_tokens", 2048);

        RequestBody body = RequestBody.create(json.toString(),
                MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .header("Authorization", "Bearer " + API_KEY)
                .post(body).build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                int status = response.code();
                if (status == 401) throw new IOException("Invalid API key.");
                if (status == 429) throw new IOException("Rate limit. Wait.");
                throw new IOException("HTTP " + status
                        + ": check model access and Groq service.");
            }
            if (response.body() == null)
                throw new IOException("Empty response.");
            try {
                JsonObject root = JsonParser.parseString(
                        response.body().string()).getAsJsonObject();
                JsonArray choices = root.getAsJsonArray("choices");
                if (choices.size() == 0)
                    throw new IOException("No answer returned.");
                String answer = choices.get(0).getAsJsonObject()
                        .getAsJsonObject("message")
                        .get("content").getAsString();

                if (answer.trim().isEmpty())
                    throw new IOException("Empty answer. Try again.");

                JsonObject assistant = new JsonObject();
                assistant.addProperty("role", "assistant");
                assistant.addProperty("content", answer);
                conversationHistory.add(assistant);

                while (conversationHistory.size() > 20) {
                    conversationHistory.remove(0);
                    conversationHistory.remove(0);
                }

                return answer;
            } catch (RuntimeException e) {
                throw new IOException("Unexpected response format.", e);
            }
        }
    }

    private void append(Message message) {
        List<Message> current = messages.getValue();
        List<Message> next = current == null ? new ArrayList<>() : new ArrayList<>(current);
        next.add(message);
        messages.setValue(next);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        stopTyping();
        client.dispatcher().cancelAll();
        worker.shutdownNow();
        main.removeCallbacksAndMessages(null);
        super.onCleared();
    }
}