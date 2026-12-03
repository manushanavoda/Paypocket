package com.example.paypocket;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class AuthActivity extends Activity {
    private FirebaseAuth auth;
    private LinearLayout form;
    private EditText nameField, emailField, passwordField;
    private TextView title, subtitle, switchMode;
    private Button submit;
    private boolean registerMode = false;
    private boolean openingDashboard = false;
    private final int navy = Color.rgb(16,42,67), blue = Color.rgb(37,99,235), muted = Color.rgb(100,116,139);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) { openDashboard(); return; }
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(26), dp(42), dp(26), dp(28)); page.setBackgroundColor(Color.rgb(243,246,251));
        scroll.addView(page); setContentView(scroll);

        TextView brand = new TextView(this); brand.setText("PayPocket"); brand.setTextSize(30); brand.setTextColor(navy); brand.setTypeface(null, Typeface.BOLD);
        page.addView(brand);
        subtitle = new TextView(this); subtitle.setText("Your money. Your control."); subtitle.setTextSize(14); subtitle.setTextColor(muted); page.addView(subtitle);
        title = new TextView(this); title.setText("Welcome back"); title.setTextSize(23); title.setTextColor(navy); title.setTypeface(null, Typeface.BOLD); title.setPadding(0, dp(34), 0, dp(14)); page.addView(title);

        form = new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL); page.addView(form);
        nameField = field("Full name"); emailField = field("Email address");
        passwordField = field("Password"); passwordField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(nameField); form.addView(emailField); form.addView(passwordField);

        submit = new Button(this); submit.setText("Login"); submit.setAllCaps(false); submit.setTextColor(Color.WHITE);
        submit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(blue));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2); bp.topMargin = dp(16); page.addView(submit, bp);
        submit.setOnClickListener(v -> submitForm());

        TextView forgot = link("Forgot password?"); page.addView(forgot); forgot.setOnClickListener(v -> resetPassword());
        switchMode = link("New to PayPocket? Create an account"); LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2); sp.topMargin = dp(14); page.addView(switchMode, sp);
        switchMode.setOnClickListener(v -> { registerMode = !registerMode; updateMode(); });
        updateMode();
    }

    private void updateMode() {
        title.setText(registerMode ? "Create your account" : "Welcome back");
        nameField.setVisibility(registerMode ? View.VISIBLE : View.GONE);
        submit.setText(registerMode ? "Create account" : "Login");
        switchMode.setText(registerMode ? "Already have an account? Login" : "New to PayPocket? Create an account");
    }

    private void submitForm() {
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString();
        String name = nameField.getText().toString().trim();
        if (email.isEmpty() || password.isEmpty() || (registerMode && name.isEmpty())) { toast("Please complete all required fields."); return; }
        if (password.length() < 6) { toast("Password must contain at least 6 characters."); return; }
        submit.setEnabled(false);
        if (registerMode) {
            auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
                submit.setEnabled(true);
                if (task.isSuccessful()) {
                    String uid = auth.getCurrentUser().getUid();
                    Map<String, Object> profile = new HashMap<>(); profile.put("name", name); profile.put("email", email); profile.put("createdAt", System.currentTimeMillis());
                    FirebaseFirestore.getInstance().collection("users").document(uid).set(profile)
                            .addOnCompleteListener(t -> openDashboard());
                } else toast(task.getException() == null ? "Registration failed." : task.getException().getLocalizedMessage());
            });
        } else {
            auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
                submit.setEnabled(true);
                if (task.isSuccessful()) openDashboard();
                else toast(task.getException() == null ? "Login failed." : task.getException().getLocalizedMessage());
            });
        }
    }

    private void resetPassword() {
        String email = emailField.getText().toString().trim();
        if (email.isEmpty()) { toast("Enter your email address first."); return; }
        auth.sendPasswordResetEmail(email).addOnCompleteListener(task -> toast(task.isSuccessful() ? "Password reset email sent. Check your inbox." : "Could not send reset email. Check the email address."));
    }

    private void openDashboard() {
        if (openingDashboard) return; openingDashboard = true;
        new DbHelper(this).syncFromCloud(() -> {
            startActivity(new android.content.Intent(this, MainActivity.class)); finish();
        });
    }

    private EditText field(String hint) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setTextSize(16); e.setHint(hint); e.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.bottomMargin = dp(10); e.setLayoutParams(p); return e;
    }
    private TextView link(String value) { TextView t = new TextView(this); t.setText(value); t.setTextColor(blue); t.setTextSize(14); t.setGravity(Gravity.CENTER); t.setPadding(0, dp(12), 0, dp(8)); return t; }
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }
    private void toast(String value) { Toast.makeText(this, value, Toast.LENGTH_LONG).show(); }
}
