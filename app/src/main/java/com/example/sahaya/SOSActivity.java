package com.example.sahaya;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.telephony.SmsManager;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.database.*;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import java.util.ArrayList;

public class SOSActivity extends AppCompatActivity {

    Button sosBtn, profileBtn, voiceBtn;
    FusedLocationProviderClient fusedLocationClient;

    String phone1 = "", phone2 = "", phone3 = "";

    DatabaseReference databaseReference;

    // 📳 Shake variables
    SensorManager sensorManager;
    Sensor accelerometer;
    SensorEventListener sensorListener;

    float lastX, lastY, lastZ;
    long lastTime = 0;

    // 🚫 Prevent spam
    long lastSOS = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);

        // 🔗 UI
        sosBtn = findViewById(R.id.sosBtn);
        profileBtn = findViewById(R.id.profileBtn);
        voiceBtn = findViewById(R.id.voiceBtn);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // 🔐 Permissions
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.SEND_SMS,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.RECORD_AUDIO
                }, 1);

        // 🔥 Firebase
        databaseReference = FirebaseDatabase.getInstance().getReference("EmergencyContacts");

        // ✅ Get latest contact
        databaseReference.limitToLast(1)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        for (DataSnapshot data : snapshot.getChildren()) {
                            phone1 = data.child("contact1_phone").getValue(String.class);
                            phone2 = data.child("contact2_phone").getValue(String.class);
                            phone3 = data.child("contact3_phone").getValue(String.class);
                        }
                        Toast.makeText(SOSActivity.this, "Contacts Loaded!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        Toast.makeText(SOSActivity.this, "Failed to load contacts", Toast.LENGTH_SHORT).show();
                    }
                });

        // 🔘 Button SOS
        sosBtn.setOnClickListener(v -> sendSOS());

        // 👤 Profile
        profileBtn.setOnClickListener(v -> {
            startActivity(new Intent(SOSActivity.this, ProfileActivity.class));
        });

        // 🎤 Voice button
        voiceBtn.setOnClickListener(v -> startVoiceRecognition());

        // 📳 Shake setup
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        sensorListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {

                long currentTime = System.currentTimeMillis();

                if ((currentTime - lastTime) > 100) {

                    long diffTime = currentTime - lastTime;
                    lastTime = currentTime;

                    float x = event.values[0];
                    float y = event.values[1];
                    float z = event.values[2];

                    float speed = Math.abs(x + y + z - lastX - lastY - lastZ) / diffTime * 10000;

                    if (speed > 900) {

                        if (currentTime - lastSOS > 5000) {
                            lastSOS = currentTime;

                            Toast.makeText(SOSActivity.this, "🚨 SHAKE DETECTED", Toast.LENGTH_SHORT).show();
                            sendSOS();
                        }
                    }

                    lastX = x;
                    lastY = y;
                    lastZ = z;
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {}
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(sensorListener);
    }

    // 🎤 Voice recognition
    private void startVoiceRecognition() {

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");

        try {
            startActivityForResult(intent, 100);
        } catch (Exception e) {
            Toast.makeText(this, "Voice not supported", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {

            ArrayList<String> result =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);

            String spokenText = result.get(0).toLowerCase();

            Toast.makeText(this, "You said: " + spokenText, Toast.LENGTH_SHORT).show();

            if (spokenText.contains("help")) {
                Toast.makeText(this, "🚨 VOICE SOS TRIGGERED", Toast.LENGTH_SHORT).show();
                sendSOS();
            }
        }
    }

    // 🚨 SEND SOS
    private void sendSOS() {

        sendSMS("🚨 EMERGENCY! I need help.");

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Location permission needed", Toast.LENGTH_SHORT).show();
            return;
        }

        fusedLocationClient.getCurrentLocation(
                com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                null
        ).addOnSuccessListener(location -> {

            if (location != null) {
                double lat = location.getLatitude();
                double lon = location.getLongitude();

                String locationMsg = "📍 My Location:\nhttps://maps.google.com/?q="
                        + lat + "," + lon;

                sendSMS(locationMsg);
            } else {
                sendSMS("Location unavailable");
            }
        });
    }

    // 📩 SEND SMS
    private void sendSMS(String message) {

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "SMS Permission Denied!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            SmsManager sms = SmsManager.getDefault();

            if (phone1 != null && !phone1.isEmpty())
                sms.sendTextMessage(phone1, null, message, null, null);

            if (phone2 != null && !phone2.isEmpty())
                sms.sendTextMessage(phone2, null, message, null, null);

            if (phone3 != null && !phone3.isEmpty())
                sms.sendTextMessage(phone3, null, message, null, null);

            Toast.makeText(this, "SOS Sent!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "SMS Failed!", Toast.LENGTH_SHORT).show();
        }
    }
}