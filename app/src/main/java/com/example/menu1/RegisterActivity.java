package com.example.menu1;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

public class RegisterActivity extends BaseActivity {

    private EditText etName, etEmail, etPassword, etDOB;
    private Button btnRegister;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etDOB = findViewById(R.id.etDOB);
        btnRegister = findViewById(R.id.btnRegister);

        setupDOBFormat();

        btnRegister.setOnClickListener(v -> registerUser());
    }

    private void setupDOBFormat() {

        etDOB.addTextChangedListener(new TextWatcher() {

            boolean isFormatting;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {

                if (isFormatting) return;

                isFormatting = true;

                String input = s.toString().replace("/", "");

                if (input.length() > 8) {
                    input = input.substring(0, 8);
                }

                StringBuilder formatted = new StringBuilder();

                for (int i = 0; i < input.length(); i++) {
                    formatted.append(input.charAt(i));

                    if ((i == 1 || i == 3) && i != input.length() - 1) {
                        formatted.append("/");
                    }
                }

                etDOB.setText(formatted.toString());
                etDOB.setSelection(formatted.length());

                isFormatting = false;
            }
        });
    }

    private void registerUser() {

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String dob = etDOB.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) ||
                TextUtils.isEmpty(password) || TextUtils.isEmpty(dob)) {

            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (dob.length() != 10) {
            Toast.makeText(this, "Enter DOB in format DD/MM/YYYY", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show();

                        Intent intent = new Intent(RegisterActivity.this, DashboardActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();

                    } else {

                        String msg = task.getException() != null ?
                                task.getException().getMessage() :
                                "Registration failed";

                        Toast.makeText(this, "Error: " + msg, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}