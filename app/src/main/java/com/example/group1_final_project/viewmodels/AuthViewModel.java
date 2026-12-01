package com.example.group1_final_project.viewmodels;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.group1_final_project.GetStartedActivity;
import com.example.group1_final_project.LoginActivity;
import com.example.group1_final_project.MainActivity;
import com.example.group1_final_project.models.UserData;
import com.google.android.gms.auth.api.Auth;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class AuthViewModel extends ViewModel {

    // Replaces the suspend function getUserData(): results arrive through this callback
    public interface UserDataCallback {
        void onResult(@Nullable UserData userData);
    }

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final DatabaseReference database = FirebaseDatabase.getInstance().getReference();

    private final MutableLiveData<AuthState> authState = new MutableLiveData<>();

    private GoogleSignInClient googleSignInClient;

    public AuthViewModel() {
        // Check if user is already logged in
        FirebaseUser current = auth.getCurrentUser();
        if (current != null) {
            String displayName = current.getDisplayName();
            authState.setValue(new AuthState.Success(displayName != null ? displayName : "User"));
        }
    }

    public LiveData<AuthState> getAuthState() {
        return authState;
    }

    // ============ GOOGLE SIGN UP METHODS ============

    public void setupGoogleSignUp(@NonNull Context context) {
        String webClientId = getWebClientId(context);
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .requestProfile()
                .build();
        // Application context so the ViewModel doesn't hold on to the Activity
        googleSignInClient = GoogleSignIn.getClient(context.getApplicationContext(), gso);
    }

    private String getWebClientId(Context context) {
        try {
            int resId = context.getResources().getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.getPackageName());
            if (resId != 0) {
                return context.getString(resId);
            } else {
                // If not found, you need to manually add your Web Client ID
                // Get this from google-services.json (client_type: 3)
                return "PUT_YOUR_";
            }
        } catch (Exception e) {
            return "";
        }
    }

    public void getGoogleSignUpIntent(
            @NonNull java.util.function.Consumer<Intent> callback) {

        if (googleSignInClient == null) {
            return;
        }

        googleSignInClient.signOut()
                .addOnCompleteListener(task -> {
                    callback.accept(googleSignInClient.getSignInIntent());
                });
    }

    public void signUpWithGoogle(@NonNull String idToken) {
        android.util.Log.d("GOOGLE_AUTH", "Firebase authentication started");

        if (idToken.isEmpty()) {
            android.util.Log.e("GOOGLE_AUTH", "ID Token is empty");
            return;
        }

        authState.setValue(AuthState.Loading.INSTANCE);

        AuthCredential credential =
                GoogleAuthProvider.getCredential(idToken, null);

        auth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();

                    if (user == null) {
                        authState.setValue(new AuthState.Error("Sign in failed"));
                        return;
                    }

                    DatabaseReference userRef =
                            database.child("users").child(user.getUid());

                    userRef.get()
                            .addOnSuccessListener(snapshot -> {
                                if (snapshot.exists()) {
                                    String name = resolveGoogleName(user);

                                    userRef.child("lastLogin")
                                            .setValue(System.currentTimeMillis())
                                            .addOnSuccessListener(unused ->
                                                    authState.setValue(
                                                            new AuthState.Success(name)
                                                    )
                                            )
                                            .addOnFailureListener(e ->
                                                    authState.setValue(
                                                            new AuthState.Error(
                                                                    errorMessage(e, "Google sign in failed")
                                                            )
                                                    )
                                            );
                                }  else {
                                    String name = resolveGoogleName(user);

                                    saveUserToDatabase(user, name, () ->
                                            authState.setValue(new AuthState.Success(name)));
                                }
                            })
                            .addOnFailureListener(this::failGoogleSignUp);
                });
    }

    private void failGoogleSignUp(@Nullable Exception e) {
        auth.signOut();
        authState.setValue(new AuthState.Error(errorMessage(e, "Google sign up failed")));
    }

    private String resolveGoogleName(FirebaseUser user) {
        String name = user.getDisplayName();
        if (name != null) return name;
        String email = user.getEmail();
        if (email != null) return email.split("@")[0];
        return "User";
    }

    // ============ EMAIL SIGN UP METHODS ============

    public void signUp(@NonNull String email, @NonNull String password, @NonNull String name) {
        authState.setValue(AuthState.Loading.INSTANCE);

        auth.createUserWithEmailAndPassword(email, password)
                .onSuccessTask(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        return Tasks.forResult((Void) null);
                    }
                    UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build();
                    return user.updateProfile(profileUpdates)
                            .onSuccessTask(unused -> user.reload());
                })
                .addOnSuccessListener(unused -> {
                    FirebaseUser updatedUser = auth.getCurrentUser();
                    if (updatedUser != null) {
                        saveUserToDatabase(updatedUser, name, () ->
                                authState.setValue(new AuthState.Success(name)));
                    } else {
                        authState.setValue(new AuthState.Success(name));
                    }
                })
                .addOnFailureListener(e ->
                        authState.setValue(new AuthState.Error(errorMessage(e, "Sign up failed"))));
    }

    // ============ EMAIL SIGN IN METHODS ============

    public void signIn(@NonNull String email, @NonNull String password) {
        authState.setValue(AuthState.Loading.INSTANCE);

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        authState.setValue(new AuthState.Error("Sign in failed"));
                        return;
                    }

                    // Update last login only
                    database.child("users").child(user.getUid()).child("lastLogin")
                            .setValue(System.currentTimeMillis())
                            .addOnSuccessListener(unused -> {
                                String displayName = user.getDisplayName();
                                authState.setValue(new AuthState.Success(
                                        displayName != null ? displayName : "User"));
                            })
                            .addOnFailureListener(e ->
                                    authState.setValue(new AuthState.Error(
                                            errorMessage(e, "Sign in failed"))));
                })
                .addOnFailureListener(e ->
                        authState.setValue(new AuthState.Error(errorMessage(e, "Sign in failed"))));
    }

    // ============ DATABASE METHODS ============

    // Like the original, a failed save is only logged; onDone runs either way
    private void saveUserToDatabase(@NonNull FirebaseUser user,
                                    @NonNull String name,
                                    @NonNull Runnable onDone) {
        try {
            long now = System.currentTimeMillis();

            String username = generateUsername(name, user.getUid());

            String email = user.getEmail() != null
                    ? user.getEmail() : "";

            String profileUrl = user.getPhotoUrl() != null
                    ? user.getPhotoUrl().toString().replace("=s96-c", "=s800-c") : "";

            UserData userData = new UserData(
                    user.getUid(),
                    name,
                    email,
                    profileUrl,
                    username,
                    now,
                    now
            );

            database.child("users").child(user.getUid()).setValue(userData)
                    .addOnCompleteListener(task -> {
                        if (!task.isSuccessful() && task.getException() != null) {
                            task.getException().printStackTrace();
                        }
                        onDone.run();
                    });
        } catch (Exception e) {
            e.printStackTrace();
            onDone.run();
        }
    }

    // Callback runs on the main thread. userData is null if the read fails or no data exists.
    public void getUserData(@NonNull String userId, @NonNull UserDataCallback callback) {
        database.child("users").child(userId).get()
                .addOnSuccessListener(snapshot -> {
                    UserData data = null;
                    try {
                        data = snapshot.getValue(UserData.class);
                    } catch (Exception ignored) {
                    }
                    callback.onResult(data);
                })
                .addOnFailureListener(e -> callback.onResult(null));
    }

    private String generateUsername(String name, String uid) {
        String base = name == null ? "" : name;

        base = java.text.Normalizer.normalize(base, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        base = base.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");

        if (base.isEmpty()) base = "user";

        if (base.length() > 14) base = base.substring(0, 14);

        String suffix = uid.length() >= 4
                ? uid.substring(0, 4).toLowerCase(java.util.Locale.ROOT)
                : uid.toLowerCase(java.util.Locale.ROOT);

        return base + suffix;
    }

    public interface GetCustomInstructionCallback {
        void onSuccess(String data);
        void onFailure(Exception e);
    }

    public void getCustomInstruction(@NonNull String userId, GetCustomInstructionCallback callback) {

        DatabaseReference instructionRef = database
                .child("users")
                .child(userId)
                .child("customInstruction");

        instructionRef.get()
                .addOnSuccessListener(snapshot -> {
                    String customInstruction = snapshot.getValue(String.class);

                    if (customInstruction == null) {
                        customInstruction = "";
                        instructionRef.setValue(customInstruction);
                    }

                    callback.onSuccess(customInstruction);
                })
                .addOnFailureListener(e -> {
                    callback.onFailure(e);
                });
    }

    public interface SaveInstructionCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public void setCustomInstruction(
            @NonNull String userId,
            @NonNull String instruction,
            SaveInstructionCallback callback
    ) {
        DatabaseReference instructionRef = database
                .child("users")
                .child(userId)
                .child("customInstruction");

        instructionRef.setValue(instruction)
                .addOnSuccessListener(unused -> {
                    callback.onSuccess();
                })
                .addOnFailureListener(callback::onFailure);
    }

    // ============ SIGN OUT METHOD ============

    public void signOut() {
        auth.signOut();
        if (googleSignInClient != null) {
            googleSignInClient.signOut();
        }
        authState.setValue(AuthState.SignedOut.INSTANCE);
    }

    public interface DeleteCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public void deleteUserAccount(DeleteCallback callback) {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            callback.onFailure("No user logged in");
            return;
        }

        database.child("users").child(user.getUid()).removeValue()
                .addOnSuccessListener(unused -> {
                    user.delete()
                            .addOnSuccessListener(unused2 -> {
                                callback.onSuccess();
                            })
                            .addOnFailureListener(e -> {
                                callback.onFailure(e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    callback.onFailure(e.getMessage());
                });
    }

    private String errorMessage(@Nullable Exception e, @NonNull String fallback) {
        return (e != null && e.getMessage() != null) ? e.getMessage() : fallback;
    }
}