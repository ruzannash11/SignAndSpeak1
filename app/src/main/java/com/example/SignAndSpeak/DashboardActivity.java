package com.example.SignAndSpeak;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.cardview.widget.CardView;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class DashboardActivity extends BaseActivity {

    private CardView btnOpenCamera, btnTextToASL, btnLearnASL;
    private ImageButton btnOpenSettings;
    private DrawerLayout drawerLayout;
    private View settingsPanel;
    private View btnLogout;
    private SwitchCompat switchDarkMode;
    private Spinner spinnerLanguage;
    private TextView tvWelcome, tvUserEmail;
    private FirebaseAuth mAuth;
    private SharedPreferences loginPrefs, settingsPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();
        loginPrefs    = getSharedPreferences("LoginPrefs", MODE_PRIVATE);
        settingsPrefs = getSharedPreferences("Settings", MODE_PRIVATE);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) { navigateToMain(); return; }

        btnOpenCamera   = findViewById(R.id.btnOpenCamera);
        btnTextToASL    = findViewById(R.id.btnTextToASL);
        btnLearnASL     = findViewById(R.id.btnLearnASL);
        btnOpenSettings = findViewById(R.id.btnOpenSettings);
        drawerLayout    = findViewById(R.id.drawerLayout);
        settingsPanel   = findViewById(R.id.settingsPanel);
        btnLogout       = findViewById(R.id.btnLogout);
        switchDarkMode  = findViewById(R.id.switchDarkMode);
        spinnerLanguage = findViewById(R.id.spinnerLanguage);
        tvWelcome       = findViewById(R.id.tvWelcome);
        tvUserEmail     = findViewById(R.id.tvUserEmail);

        tvUserEmail.setText(user.getEmail() != null ? user.getEmail() : "");
        String name = user.getDisplayName();
        tvWelcome.setText((name != null && !name.isEmpty())
                ? "Welcome, " + name + "!" : "Welcome!");

        btnOpenCamera.setOnClickListener(v ->
                startActivity(new Intent(this, ASLCameraActivity.class)));
        btnTextToASL.setOnClickListener(v ->
                startActivity(new Intent(this, TextToASLActivity.class)));
        btnLearnASL.setOnClickListener(v ->
                startActivity(new Intent(this, LearnASLActivity.class)));

        btnOpenSettings.setOnClickListener(v ->
                drawerLayout.openDrawer(settingsPanel));

        btnLogout.setOnClickListener(v -> {
            loginPrefs.edit().clear().apply();
            mAuth.signOut();
            Toast.makeText(this, "Signed out", Toast.LENGTH_SHORT).show();
            navigateToMain();
        });

        setupSettings();
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupSettings() {
        boolean isDarkMode = settingsPrefs.getBoolean("DarkMode", false);
        switchDarkMode.setChecked(isDarkMode);
        switchDarkMode.setOnCheckedChangeListener((btn, isChecked) -> {
            settingsPrefs.edit().putBoolean("DarkMode", isChecked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
            recreate();
        });

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.languages, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapter);

        String lang = settingsPrefs.getString("Language", "en");
        spinnerLanguage.setSelection(lang.equals("en") ? 0 : 1);

        spinnerLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private boolean firstCall = true;
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (firstCall) { firstCall = false; return; } // skip initial trigger
                String newLang = position == 0 ? "en" : "ru";
                settingsPrefs.edit().putString("Language", newLang).apply();
                LocaleHelper.setLocale(DashboardActivity.this, newLang);
                recreate();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }
}
