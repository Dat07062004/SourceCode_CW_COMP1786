package com.example.eventmanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private EditText emailInput;
    private EditText passwordInput;
    private Button signInButton;
    private ProgressBar loadingIndicator;
    private TextView errorMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        firebaseAuth = FirebaseAuth.getInstance();
        emailInput = findViewById(R.id.editLoginEmail);
        passwordInput = findViewById(R.id.editLoginPassword);
        signInButton = findViewById(R.id.buttonSignIn);
        loadingIndicator = findViewById(R.id.progressLogin);
        errorMessage = findViewById(R.id.textLoginError);

        CheckBox showPassword = findViewById(R.id.checkboxShowPassword);
        showPassword.setOnCheckedChangeListener((button, checked) -> {
            int cursorPosition = passwordInput.getSelectionStart();
            if (checked) {
                passwordInput.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance());
            } else {
                passwordInput.setTransformationMethod(
                        PasswordTransformationMethod.getInstance());
            }
            passwordInput.setSelection(Math.max(0, cursorPosition));
        });

        signInButton.setOnClickListener(view -> signIn());

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser != null) {
            if (isAuthorizedAdministrator(currentUser)) {
                openMainActivity();
                return;
            }
            firebaseAuth.signOut();
            showError(R.string.login_access_denied);
        }
    }

    private void signIn() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        emailInput.setError(null);
        passwordInput.setError(null);
        hideError();

        if (email.isEmpty()) {
            emailInput.setError(getString(R.string.login_email_required));
            emailInput.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError(getString(R.string.login_email_invalid));
            emailInput.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            passwordInput.setError(getString(R.string.login_password_required));
            passwordInput.requestFocus();
            return;
        }

        setLoading(true);
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        FirebaseUser user = firebaseAuth.getCurrentUser();
                        if (isAuthorizedAdministrator(user)) {
                            openMainActivity();
                        } else {
                            firebaseAuth.signOut();
                            showError(R.string.login_access_denied);
                        }
                    } else {
                        showError(getAuthenticationError(task.getException()));
                    }
                });
    }

    private boolean isAuthorizedAdministrator(FirebaseUser user) {
        return user != null && getString(R.string.authorized_admin_uid).equals(user.getUid());
    }

    private int getAuthenticationError(Exception exception) {
        if (exception instanceof FirebaseNetworkException) {
            return R.string.login_network_error;
        }
        if (exception instanceof FirebaseTooManyRequestsException) {
            return R.string.login_too_many_attempts;
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException
                || exception instanceof FirebaseAuthInvalidUserException) {
            return R.string.login_invalid_credentials;
        }
        return R.string.login_failed;
    }

    private void setLoading(boolean loading) {
        loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
        signInButton.setEnabled(!loading);
        signInButton.setText(loading ? R.string.login_signing_in : R.string.login_sign_in);
        emailInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
    }

    private void showError(int messageResource) {
        errorMessage.setText(messageResource);
        errorMessage.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        errorMessage.setText("");
        errorMessage.setVisibility(View.GONE);
    }

    private void openMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
