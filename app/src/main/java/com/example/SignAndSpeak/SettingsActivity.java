package com.example.SignAndSpeak;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import com.google.firebase.auth.FirebaseAuth;

public class SettingsActivity extends BaseActivity {

    private SwitchCompat switchDarkMode;
    private Spinner spinnerLanguage;
    private Button btnLogout, btnBack;
    private SharedPreferences prefs;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = getSharedPreferences("Settings", MODE_PRIVATE);
        mAuth = FirebaseAuth.getInstance();

        switchDarkMode = findViewById(R.id.switchDarkMode);
        spinnerLanguage = findViewById(R.id.spinnerLanguage);
        btnLogout = findViewById(R.id.btnLogout);
        btnBack = findViewById(R.id.btnBack);

        setupLanguage();
        setupDarkMode();
        btnLogout.setOnClickListener(v -> logout());
        btnBack.setOnClickListener(v -> finish());
    }

    private void setupLanguage() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.languages, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapter);
        spinnerLanguage.setSelection(prefs.getString("Language", "en").equals("en") ? 0 : 1);

        spinnerLanguage.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            private boolean firstCall = true;
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int pos, long id) {
                if (firstCall) { firstCall = false; return; }
                String lang = pos == 0 ? "en" : "ru";
                prefs.edit().putString("Language", lang).apply();
                LocaleHelper.setLocale(SettingsActivity.this, lang);
                recreate();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void setupDarkMode() {
        switchDarkMode.setChecked(prefs.getBoolean("DarkMode", false));
        switchDarkMode.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("DarkMode", checked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
            recreate();
        });
    }

    private void logout() {
        getSharedPreferences("LoginPrefs", MODE_PRIVATE).edit().clear().apply();
        mAuth.signOut();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}