package com.example.menu1;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class DashboardActivity extends AppCompatActivity {

    private Button btnOpenCamera;
    private Button btnTextToASL;  // ADD THIS
    private ImageButton btnOpenSettings;
    private DrawerLayout drawerLayout;
    private View settingsPanel;
    private Button btnLogout;
    private SwitchCompat switchDarkMode;
    private Spinner spinnerLanguage;
    private TextView tvWelcome, tvUserEmail;
    private FirebaseAuth mAuth;
    private SharedPreferences loginPrefs;
    private SharedPreferences settingsPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();
        loginPrefs = getSharedPreferences("LoginPrefs", MODE_PRIVATE);
        settingsPrefs = getSharedPreferences("Settings", MODE_PRIVATE);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        // Initialize views
        btnOpenCamera = findViewById(R.id.btnOpenCamera);
        btnTextToASL = findViewById(R.id.btnTextToASL);  // ADD THIS
        btnOpenSettings = findViewById(R.id.btnOpenSettings);
        drawerLayout = findViewById(R.id.drawerLayout);
        settingsPanel = findViewById(R.id.settingsPanel);
        btnLogout = findViewById(R.id.btnLogout);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        spinnerLanguage = findViewById(R.id.spinnerLanguage);
        tvWelcome = findViewById(R.id.tvWelcome);
        tvUserEmail = findViewById(R.id.tvUserEmail);

        // Set user info
        tvUserEmail.setText(user.getEmail());
        String name = user.getDisplayName();
        if (name != null && !name.isEmpty()) {
            tvWelcome.setText("Welcome, " + name + "!");
        } else {
            tvWelcome.setText("Welcome!");
        }

        // Button click listeners
        btnOpenCamera.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, ASLCameraActivity.class);
            startActivity(intent);
        });

        // ADD THIS
        btnTextToASL.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, TextToASLActivity.class);
            startActivity(intent);
        });

        btnOpenSettings.setOnClickListener(v -> {
            drawerLayout.openDrawer(settingsPanel);
        });

        btnLogout.setOnClickListener(v -> {
            loginPrefs.edit().clear().apply();
            mAuth.signOut();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(DashboardActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        setupSettings();
    }

    private void setupSettings() {
        // Dark Mode Switch
        boolean isDarkMode = settingsPrefs.getBoolean("DarkMode", false);
        switchDarkMode.setChecked(isDarkMode);
        switchDarkMode.setOnCheckedChangeListener((button, isChecked) -> {
            settingsPrefs.edit().putBoolean("DarkMode", isChecked).apply();
            Toast.makeText(this, "Dark mode " + (isChecked ? "on" : "off"), Toast.LENGTH_SHORT).show();
        });

        // Language Spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.languages, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapter);

        String savedLanguage = settingsPrefs.getString("Language", "en");
        int selection = savedLanguage.equals("en") ? 0 : 1;
        spinnerLanguage.setSelection(selection);

        spinnerLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String langCode = position == 0 ? "en" : "ru";
                settingsPrefs.edit().putString("Language", langCode).apply();
                Toast.makeText(DashboardActivity.this, "Restart app to apply language", Toast.LENGTH_SHORT).show();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }
}