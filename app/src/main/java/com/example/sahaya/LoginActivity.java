package com.example.sahaya;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.*;

public class LoginActivity extends AppCompatActivity {

    EditText phone, password;
    Button loginBtn;

    DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        phone = findViewById(R.id.phone);
        password = findViewById(R.id.password);
        loginBtn = findViewById(R.id.loginBtn);

        databaseReference = FirebaseDatabase.getInstance().getReference("Users");

        loginBtn.setOnClickListener(v -> {

            String ph = phone.getText().toString().trim();
            String pass = password.getText().toString().trim();

            if (ph.isEmpty()) {
                phone.setError("Enter phone");
                return;
            }

            if (pass.isEmpty()) {
                password.setError("Enter password");
                return;
            }

            databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {

                    boolean found = false;

                    for (DataSnapshot data : snapshot.getChildren()) {

                        String dbPhone = data.child("phone").getValue(String.class);
                        String dbPass = data.child("password").getValue(String.class);

                        if (ph.equals(dbPhone) && pass.equals(dbPass)) {

                            found = true;

                            Toast.makeText(LoginActivity.this,
                                    "Login Success!",
                                    Toast.LENGTH_SHORT).show();

                            startActivity(new Intent(LoginActivity.this, SOSActivity.class));
                            finish();
                            break;
                        }
                    }

                    if (!found) {
                        Toast.makeText(LoginActivity.this,
                                "Invalid details",
                                Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onCancelled(DatabaseError error) {}
            });

        });
    }
}