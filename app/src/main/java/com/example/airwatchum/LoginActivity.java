package com.example.airwatchum;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private TextInputLayout emailLayout, passwordLayout;
    private ProgressBar progress;
    private Button btnLogin, btnRegister;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login_v2);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEmail = findViewById(R.id.email_input);
        etPassword = findViewById(R.id.password_input);
        emailLayout = findViewById(R.id.email_layout);
        passwordLayout = findViewById(R.id.password_layout);
        progress = findViewById(R.id.progress);
        btnLogin = findViewById(R.id.login_button);
        btnRegister = findViewById(R.id.create_account_button);

        btnLogin.setOnClickListener(v -> login());
        btnRegister.setOnClickListener(v -> register());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Already logged in from last time? Skip the login screen.
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            routeByRole(user.getUid());
        }
    }

    private boolean inputsValid(String email, String password) {
        emailLayout.setError(null);
        passwordLayout.setError(null);
        if (email.isEmpty()) {
            emailLayout.setError("Enter your email");
            return false;
        }
        if (password.length() < 6) {
            passwordLayout.setError("At least 6 characters");
            return false;
        }
        return true;
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (!inputsValid(email, password)) return;

        setLoading(true);
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> routeByRole(result.getUser().getUid()))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Login failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void register() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (!inputsValid(email, password)) return;

        setLoading(true);
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();

                    // Everyone starts as a student. Staff role is set in the Firebase console.
                    Map<String, Object> userDoc = new HashMap<>();
                    userDoc.put("email", email);
                    userDoc.put("role", "student");

                    db.collection("users").document(uid).set(userDoc)
                            .addOnSuccessListener(unused -> routeByRole(uid))
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Toast.makeText(this, "Could not save profile: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Sign up failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void routeByRole(String uid) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String role = doc.getString("role");
                    Intent next;
                    if ("staff".equals(role)) {
                        next = new Intent(this, StaffQueueActivity.class);
                    } else {
                        next = new Intent(this, MainActivity.class); // student home
                    }
                    startActivity(next);
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Could not load your role: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        btnRegister.setEnabled(!loading);
    }
}
