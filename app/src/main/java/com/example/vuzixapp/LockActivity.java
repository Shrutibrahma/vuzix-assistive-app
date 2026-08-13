package com.example.vuzixapp;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class LockActivity extends AppCompatActivity {

    private Button scanButton;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);

        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        boolean isQRCodeScanned = sharedPreferences.getBoolean("isQRCodeScanned", false);
        if (isQRCodeScanned) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }

        scanButton = findViewById(R.id.scan_button);

        scanButton.setOnClickListener(v -> {

            IntentIntegrator integrator = new IntentIntegrator(LockActivity.this);
            integrator.setOrientationLocked(false);
            integrator.setBeepEnabled(false);
            integrator.initiateScan();
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // Retrieve scan result when it finishes
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() != null) {
                // Handle scan result
                String scannedData = result.getContents();
                // Display the scanned data in a TextView
                Log.d("scanning", "onActivityResult: " + scannedData);
                if (scannedData.equals("OPENAI_API_KEY_PLACEHOLDER")) {

                    sharedPreferences.edit().putBoolean("isQRCodeScanned", true).apply();
                    // Redirect to SplashActivity
                    startActivity(new Intent(this, MainActivity.class));
                    finish(); // Finish LockActivity to prevent going back to it when pressing back
                }
            }
        }
    }
}

