package com.hyt.techbrain;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class Authentication extends AppCompatActivity {

    private TabLayout authenticatoin_tablayout;
    private androidx.constraintlayout.widget.ConstraintLayout view_signup, view_signin;
    private EditText signup_username, signup_password, signup_email, signin_email, signin_password;
    private TextView signin_textview, signup_textview, signin_forgetpassword;
    private ProgressBar progressBar_signup, progressBar_signin;
    private FirebaseAuth mAuth;
    private FirebaseFirestore fstore;
    private static final String TAG = "GoogleActivity";
    private static final int RC_SIGN_IN = 9001;
    private GoogleSignInClient mGoogleSignInClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_auth);

        initlization();
    }

    private void initlization() {
        authenticatoin_tablayout = findViewById(R.id.authentication_tablayout);
        view_signin = findViewById(R.id.view_signin);
        view_signup = findViewById(R.id.view_signup);

        mAuth = FirebaseAuth.getInstance();
        fstore = FirebaseFirestore.getInstance();

        // If already logged in → go to MainActivity
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            startActivity(new Intent(Authentication.this, MainActivity.class));
            finish();
        }

        authenticatoin_tablayout.selectTab(authenticatoin_tablayout.getTabAt(1));
        view_signup.setVisibility(View.GONE);
        view_signin.setVisibility(View.VISIBLE);

        authenticatoin_tablayout.setOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 1) {
                    view_signup.setVisibility(View.GONE);
                    view_signin.setVisibility(View.VISIBLE);
                } else {
                    view_signin.setVisibility(View.GONE);
                    view_signup.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        emailPasswordAuthentication();
    }

    private void emailPasswordAuthentication() {
        signin_email = findViewById(R.id.signin_email);
        signin_password = findViewById(R.id.signin_password);
        signin_textview = findViewById(R.id.signin_textview);
        progressBar_signin = findViewById(R.id.progressBar_signin);
        signup_email = findViewById(R.id.signup_email);
        signup_password = findViewById(R.id.signup_password);
        signup_username = findViewById(R.id.signup_username);
        signup_textview = findViewById(R.id.signup_textview);
        progressBar_signup = findViewById(R.id.progressBar_signup);
        signin_forgetpassword = findViewById(R.id.signin_forgetpassword);

        signin_forgetpassword.setOnClickListener(v ->
                Toast.makeText(this, "feature coming soon", Toast.LENGTH_SHORT).show()
        );

        // 🔹 Sign In Button
        signin_textview.setOnClickListener(v -> {
            String email = signin_email.getText().toString().trim();
            String password = signin_password.getText().toString().trim();

            if (email.isEmpty()) { signin_email.setError("Enter Email"); return; }
            if (!email.contains("@") || !email.contains(".")) { signin_email.setError("Invalid Email"); return; }
            if (password.isEmpty()) { signin_password.setError("Enter Password"); return; }
            if (password.length() < 8) { signin_password.setError("Invalid Password"); return; }

            signinProgress(true);

            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        signinProgress(false);
                        if (task.isSuccessful()) {
                            startActivity(new Intent(Authentication.this, MainActivity.class));
                            finish();
                        } else {
                            Toast.makeText(this, "Wrong Password or Email", Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        // 🔹 Sign Up Button
        signup_textview.setOnClickListener(v -> {
            String email = signup_email.getText().toString().trim();
            String password = signup_password.getText().toString().trim();
            String username = signup_username.getText().toString().trim();

            if (username.isEmpty()) { signup_username.setError("Enter Username"); return; }
            if (username.length() < 6) { signup_username.setError("Invalid Username"); return; }
            if (email.isEmpty()) { signup_email.setError("Enter Email"); return; }
            if (!email.contains("@") || !email.contains(".")) { signup_email.setError("Invalid Email"); return; }
            if (password.isEmpty()) { signup_password.setError("Enter Password"); return; }
            if (password.length() < 8) { signup_password.setError("Invalid Password"); return; }

            signupProgress(true);

            // Check username availability
            fstore.collection("Users").whereEqualTo("username", username)
                    .get().addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            if (!task.getResult().isEmpty()) {
                                signup_username.setError("Username is unavailable");
                                signupProgress(false);
                            } else {
                                // Create user
                                mAuth.createUserWithEmailAndPassword(email, password)
                                        .addOnCompleteListener(signupTask -> {
                                            signupProgress(false);
                                            if (signupTask.isSuccessful()) {
                                                FirebaseUser firebaseUser = mAuth.getCurrentUser();
                                                if (firebaseUser != null) {
                                                    String uid = firebaseUser.getUid();
                                                    Map<String, Object> userMap = new HashMap<>();
                                                    userMap.put("username", username);
                                                    userMap.put("email", email);

                                                    fstore.collection("Users").document(uid)
                                                            .set(userMap)
                                                            .addOnSuccessListener(aVoid -> Log.d(TAG, "User info saved"))
                                                            .addOnFailureListener(e -> Log.e(TAG, "Failed to save user info", e));
                                                }

                                                startActivity(new Intent(Authentication.this, MainActivity.class));
                                                finish();
                                            } else {
                                                Toast.makeText(this, "Failed to register. Try another Email", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                            }
                        } else {
                            signupProgress(false);
                            Log.e(TAG, "Firebase failed to check username availability.");
                        }
                    });
        });
    }

    private void signupProgress(boolean isInprogress) {
        signup_textview.setEnabled(!isInprogress);
        signup_textview.setVisibility(isInprogress ? View.INVISIBLE : View.VISIBLE);
        progressBar_signup.setVisibility(isInprogress ? View.VISIBLE : View.INVISIBLE);
    }

    private void signinProgress(boolean isInprogress) {
        signin_textview.setEnabled(!isInprogress);
        signin_textview.setVisibility(isInprogress ? View.INVISIBLE : View.VISIBLE);
        progressBar_signin.setVisibility(isInprogress ? View.VISIBLE : View.INVISIBLE);
    }

    // 🔹 Google Sign-In
    public void google_OnClick(View view) {
        initlizationGoogle();
        signInGoogle();
    }

    private void initlizationGoogle() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("YOUR_WEB_CLIENT_ID_HERE") // replace with your actual web client ID
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    private void signInGoogle() {
        mGoogleSignInClient.signOut().addOnCompleteListener(task -> {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            try {
                GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data)
                        .getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken(), account.getDisplayName(), account.getEmail());
            } catch (ApiException e) {
                Log.w(TAG, "Google sign in failed", e);
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken, String displayName, String email) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        boolean isNewUser = task.getResult().getAdditionalUserInfo().isNewUser();

                        // Save to Firestore if new user
                        if (user != null && isNewUser) {
                            Map<String, Object> userMap = new HashMap<>();
                            userMap.put("username", displayName);
                            userMap.put("email", email);

                            fstore.collection("Users").document(user.getUid())
                                    .set(userMap)
                                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Google user info saved"))
                                    .addOnFailureListener(e -> Log.e(TAG, "Failed to save Google user", e));
                        }

                        startActivity(new Intent(Authentication.this, MainActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this, "Authentication Failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
