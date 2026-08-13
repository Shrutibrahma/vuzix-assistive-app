//package com.example.vuzixapp;
//
//import android.content.BroadcastReceiver;
//import android.content.ContentValues;
//import android.content.Context;
//import android.content.Intent;
//import android.content.IntentFilter;
//import android.content.SharedPreferences;
//import android.database.Cursor;
//import android.media.ToneGenerator;
//import android.net.ConnectivityManager;
//import android.net.NetworkInfo;
//import android.os.BatteryManager;
//import android.os.Bundle;
//import android.os.Handler;
//import android.preference.PreferenceManager;
//import android.speech.tts.TextToSpeech;
//import android.text.Editable;
//import android.text.InputFilter;
//import android.text.TextWatcher;
//import android.util.Log;
//import android.view.View;
//import android.widget.AdapterView;
//import android.widget.ArrayAdapter;
//import android.widget.Button;
//import android.widget.EditText;
//import android.widget.ImageView;
//import android.widget.Spinner;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.appcompat.widget.Toolbar;
//
//import com.google.zxing.integration.android.IntentIntegrator;
//import com.google.zxing.integration.android.IntentResult;
//import com.vuzix.sdk.speechrecognitionservice.VuzixSpeechClient;
//
//import org.json.JSONObject;
//
//import java.io.FileInputStream;
//import java.io.FileOutputStream;
//import java.text.SimpleDateFormat;
//import java.util.Arrays;
//import java.util.Date;
//import java.util.Locale;
//
//public class SettingsActivity extends AppCompatActivity {
//    private static final String TAG = "SettingsActivity";
//    private static final String SETTINGS_FILE = "settings.json";
//
//    private String apiKeyString;
//    private Button apiKey;
//    private Spinner countryCodeDropdown1, countryCodeDropdown2;
//    private EditText name, phoneNumber1, phoneNumber2;
//    private TextView speedOfTTS;
//    private Spinner languageOfTTSDropdown;
//    private Button saveButton, increaseSpeedButton, decreaseSpeedButton;
//    private TextToSpeech textToSpeech;
//    private TextView datetimeText;
//    private TextView batteryStatus;
//    private ImageView wifiSymbol;
//
//    private ImageView microphoneImage;
//
//    private ImageView batteryImage;
//    private final Handler handler = new Handler();
//
//    private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_settings);
//        // Hide the status bar.
//        View decorView = getWindow().getDecorView();
//        decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
//                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
//                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
//                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
//        Toolbar toolbar = findViewById(R.id.toolbar);
//        setSupportActionBar(toolbar);
//        // Disable the default title
//        if (getSupportActionBar() != null) {
//            getSupportActionBar().setDisplayShowTitleEnabled(false);
//        }
//        datetimeText = toolbar.findViewById(R.id.datetime_text);
//        batteryStatus = toolbar.findViewById(R.id.battery_status);
//        wifiSymbol = toolbar.findViewById(R.id.wifi_symbol);
//        microphoneImage = toolbar.findViewById(R.id.mic_icon);
//        batteryImage = toolbar.findViewById(R.id.battery_icon);
//        IntentFilter filter = new IntentFilter();
//        filter.addAction(Intent.ACTION_POWER_CONNECTED);
//        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
//        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
//        registerReceiver(batteryReceiver, filter);
//        registerReceiver(connectivityReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
//        handler.post(updateTimeRunnable);
//        initializeViews();
//        setupTextToSpeech();
//        setupButtons();
//        setupDropdowns();
//        setupTextWatchers();
//        loadDataFromProvider();
//        registerReceiver(wakeWordReceiver, new IntentFilter(VuzixSpeechClient.ACTION_VOICE_COMMAND));
//    }
//    private final BroadcastReceiver wakeWordReceiver = new BroadcastReceiver() {
//        @Override
//        public void onReceive(Context context, Intent intent) {
//            Bundle extras = intent.getExtras();
//            if (extras != null) {
//                boolean isRecognizerActive = extras.getBoolean(VuzixSpeechClient.RECOGNIZER_ACTIVE_BOOL_EXTRA, false);
//                if (isRecognizerActive) {
//                        microphoneImage.setImageResource(R.drawable.mic_on);
//
//                } else {
//                        microphoneImage.setImageResource(R.drawable.mic_off);
//
//                }
//            }
//        }
//    };
//    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
//        @Override
//        public void onReceive(Context context, Intent intent) {
//            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
//            batteryStatus.setText(level + "%");
//            String action = intent.getAction();
//            if (action != null) {
//                switch (action) {
//                    case Intent.ACTION_POWER_CONNECTED:
//                        batteryImage.setImageResource(R.drawable.on_charge_logo);
//                        break;
//                    case Intent.ACTION_POWER_DISCONNECTED:
//                        batteryImage.setImageResource(R.drawable.ic_battery);
//                        break;
//                }
//            }
//        }
//    };
//
//    private final Runnable updateTimeRunnable = new Runnable() {
//        @Override
//        public void run() {
//            datetimeText.setText(sdf.format(new Date()));
//            handler.postDelayed(this, 1000); // Update every minute
//        }
//    };
//
//
//    private final BroadcastReceiver connectivityReceiver = new BroadcastReceiver() {
//        @Override
//        public void onReceive(Context context, Intent intent) {
//            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
//            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
//            boolean isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();
//            wifiSymbol.setVisibility(isConnected ? View.VISIBLE : View.GONE);
//        }
//    };
//
//    private void initializeViews() {
//        name = findViewById(R.id.name);
//        speedOfTTS = findViewById(R.id.speedOfTTS);
//        apiKey = findViewById(R.id.api_key);
//        countryCodeDropdown1 = findViewById(R.id.countryCodeDropdown1);
//        countryCodeDropdown2 = findViewById(R.id.countryCodeDropdown2);
//        languageOfTTSDropdown = findViewById(R.id.languageOfTTSDropdown);
//        phoneNumber1 = findViewById(R.id.phoneNumber1);
//        phoneNumber2 = findViewById(R.id.phoneNumber2);
//        saveButton = findViewById(R.id.saveButton);
//        increaseSpeedButton = findViewById(R.id.increaseSpeedButton);
//        decreaseSpeedButton = findViewById(R.id.decreaseSpeedButton);
//
//        if (apiKeyString == null) {
//            apiKey.setText(R.string.api_key_hint);
//        } else {
//            apiKey.setText(apiKeyString);
//        }
//    }
//
//    private void setupTextToSpeech() {
//        textToSpeech = new TextToSpeech(this, status -> {
//            if (status == TextToSpeech.SUCCESS) {
//                textToSpeech.setLanguage(Locale.US);
//                float speechRate = speedOfTTS.getText().toString().isEmpty() ? 1.0f : Float.parseFloat(speedOfTTS.getText().toString());
//                textToSpeech.setSpeechRate(speechRate);
//                textToSpeech.speak("Configuration opened", TextToSpeech.QUEUE_FLUSH, null);
//            } else {
//                Log.e(TAG, "Text to speech initialization failed");
//            }
//        });
//    }
//
//    private void setupButtons() {
//        increaseSpeedButton.setOnClickListener(v -> adjustSpeechRate(0.5f));
//        decreaseSpeedButton.setOnClickListener(v -> adjustSpeechRate(-0.5f));
//
//        saveButton.setOnClickListener(v -> {
//            disableSaveButton();
//            saveDataToProvider();
//            navigateToMainActivity();
//            enableSaveButton();
//        });
//
//        apiKey.setOnClickListener(v -> initiateQRCodeScan());
//    }
//
//    private void adjustSpeechRate(float adjustment) {
//        float currentSpeed = Float.parseFloat(speedOfTTS.getText().toString());
//        float newSpeed = currentSpeed + adjustment;
//        if (newSpeed >= 0.5f && newSpeed <= 5.0f) {
//            speedOfTTS.setText(String.valueOf(newSpeed));
//        } else {
//            Toast.makeText(this, adjustment > 0 ? "Maximum speed is 5" : "Minimum speed is 0.5", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    private void disableSaveButton() {
//        saveButton.setEnabled(false);
//        saveButton.setBackgroundColor(getResources().getColor(R.color.grey));
//    }
//
//    private void enableSaveButton() {
//        saveButton.setEnabled(true);
//        saveButton.setBackgroundColor(getResources().getColor(R.color.purview));
//    }
//
//    private void navigateToMainActivity() {
//        Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
//        textToSpeech.speak("Configuration is being changed", TextToSpeech.QUEUE_FLUSH, null);
//        startActivity(intent);
//        finish();
//    }
//
//    private void initiateQRCodeScan() {
//        IntentIntegrator integrator = new IntentIntegrator(SettingsActivity.this);
//        integrator.setOrientationLocked(false);
//        integrator.setBeepEnabled(false);
//        integrator.initiateScan();
//    }
//
//    private void setupDropdowns() {
//        ArrayAdapter<CharSequence> languageAdapter = ArrayAdapter.createFromResource(this, R.array.language_array, android.R.layout.simple_spinner_item);
//        languageAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
//        languageOfTTSDropdown.setAdapter(languageAdapter);
//        languageOfTTSDropdown.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
//            @Override
//            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
//                String selectedLanguage = languageOfTTSDropdown.getSelectedItem().toString();
//                textToSpeech.setLanguage(new Locale(selectedLanguage));
//            }
//
//            @Override
//            public void onNothingSelected(AdapterView<?> parent) {}
//        });
//
//        ArrayAdapter<CharSequence> countryCodeAdapter = ArrayAdapter.createFromResource(this, R.array.country_codes, android.R.layout.simple_spinner_item);
//        countryCodeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
//        countryCodeDropdown1.setAdapter(countryCodeAdapter);
//        countryCodeDropdown2.setAdapter(countryCodeAdapter);
//    }
//
//    private void setupTextWatchers() {
//        TextWatcher textWatcher = new TextWatcher() {
//            @Override
//            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
//
//            @Override
//            public void onTextChanged(CharSequence s, int start, int before, int count) {}
//
//            @Override
//            public void afterTextChanged(Editable s) {
//                checkFieldsForEmptyValues();
//                validatePhoneNumbers();
//            }
//        };
//
//        phoneNumber1.addTextChangedListener(textWatcher);
//        phoneNumber2.addTextChangedListener(textWatcher);
//        name.addTextChangedListener(textWatcher);
//
//        setupInputFilters();
//    }
//
//    private void validatePhoneNumbers() {
//        if (phoneNumber1.getText().length() < 10 || phoneNumber2.getText().length() < 10) {
//            Toast.makeText(this, "Phone number should be at least 10 digits", Toast.LENGTH_SHORT).show();
//            disableSaveButton();
//
//        }
//    }
//
//    private void setupInputFilters() {
//        InputFilter letterFilter = (source, start, end, dest, dstart, dend) -> {
//            for (int i = start; i < end; i++) {
//                if (!Character.isLetter(source.charAt(i))) {
//                    return "";
//                }
//            }
//            return null;
//        };
//
//        InputFilter nameLengthFilter = new InputFilter.LengthFilter(20);
//        name.setFilters(new InputFilter[]{letterFilter, nameLengthFilter});
//
//        InputFilter digitFilter = (source, start, end, dest, dstart, dend) -> {
//            for (int i = start; i < end; i++) {
//                if (!Character.isDigit(source.charAt(i))) {
//                    return "";
//                }
//            }
//            return null;
//        };
//
//        InputFilter lengthFilter = new InputFilter.LengthFilter(10);
//        InputFilter[] phoneFilters = new InputFilter[]{digitFilter, lengthFilter};
//
//        phoneNumber1.setFilters(phoneFilters);
//        phoneNumber2.setFilters(phoneFilters);
//    }
//
//    private void checkFieldsForEmptyValues() {
//        boolean isEnabled = !name.getText().toString().isEmpty() &&
//                !phoneNumber1.getText().toString().isEmpty() &&
//                !phoneNumber2.getText().toString().isEmpty() &&
//                countryCodeDropdown1.getSelectedItem() != null &&
//                countryCodeDropdown2.getSelectedItem() != null &&
//                languageOfTTSDropdown.getSelectedItem() != null;
//
//        saveButton.setEnabled(isEnabled);
//        saveButton.setBackgroundColor(getResources().getColor(isEnabled ? R.color.purview : R.color.grey));
//    }
//
//    @Override
//    protected void onStart() {
//        super.onStart();
//        textToSpeech.speak("Configuration opened", TextToSpeech.QUEUE_FLUSH, null);
//    }
//
//    @Override
//    protected void onStop() {
//        super.onStop();
//        textToSpeech.speak("You are now in SEVA", TextToSpeech.QUEUE_FLUSH, null);
//    }
//
//    @Override
//    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
//        super.onActivityResult(requestCode, resultCode, data);
//
//        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
//        if (result != null && result.getContents() != null) {
//            handleQRCodeResult(result.getContents());
//        }
//    }
//
//    private void handleQRCodeResult(String scannedData) {
//        Log.d(TAG, "Scanned Data: " + scannedData);
//        apiKeyString = scannedData;
//        if (scannedData.length() > 15) {
//            apiKey.setText(scannedData.substring(0, 15) + "***");
//        } else {
//            apiKey.setText(scannedData);
//        }
//    }
//    private void saveDataToProvider() {
//        ContentValues values = new ContentValues();
//        values.put("name", name.getText().toString());
//        values.put("speedOfTTS", speedOfTTS.getText().toString());
//        values.put("apiKey", apiKeyString);
//        values.put("phoneNumber1", getFormattedPhoneNumber(countryCodeDropdown1, phoneNumber1));
//        values.put("phoneNumber2", getFormattedPhoneNumber(countryCodeDropdown2, phoneNumber2));
//        values.put("languageOfTTS", languageOfTTSDropdown.getSelectedItem().toString());
//
//        getContentResolver().insert(SettingsContentProvider.CONTENT_URI, values);
//    }
//
//    private void loadDataFromProvider() {
//        Cursor cursor = getContentResolver().query(SettingsContentProvider.CONTENT_URI, null, null, null, null);
//        if (cursor != null) {
//            if (cursor.moveToFirst()) {
//                name.setText(cursor.getString(cursor.getColumnIndexOrThrow("name")));
//                speedOfTTS.setText(cursor.getString(cursor.getColumnIndexOrThrow("speedOfTTS")));
//                apiKey.setText(cursor.getString(cursor.getColumnIndexOrThrow("apiKey")));
//
//                setPhoneNumberData(cursor.getString(cursor.getColumnIndexOrThrow("phoneNumber1")), countryCodeDropdown1, phoneNumber1);
//                setPhoneNumberData(cursor.getString(cursor.getColumnIndexOrThrow("phoneNumber2")), countryCodeDropdown2, phoneNumber2);
//                setDropdownSelection(languageOfTTSDropdown, R.array.language_array, cursor.getString(cursor.getColumnIndexOrThrow("languageOfTTS")));
//            }
//            cursor.close();
//        }
//    }
//
//    private void saveData() {
//        try {
//            JSONObject jsonObject = new JSONObject();
//            jsonObject.put("name", name.getText().toString());
//            jsonObject.put("speedOfTTS", speedOfTTS.getText().toString());
//            jsonObject.put("apiKey", apiKeyString);
//            jsonObject.put("phoneNumber1", getFormattedPhoneNumber(countryCodeDropdown1, phoneNumber1));
//            jsonObject.put("phoneNumber2", getFormattedPhoneNumber(countryCodeDropdown2, phoneNumber2));
//            jsonObject.put("languageOfTTS", languageOfTTSDropdown.getSelectedItem().toString());
//
//            try (FileOutputStream outputStream = openFileOutput(SETTINGS_FILE, Context.MODE_PRIVATE)) {
//                outputStream.write(jsonObject.toString().getBytes());
//                Log.d(TAG, "Data saved: " + jsonObject.toString());
//            }
//        } catch (Exception e) {
//            Log.e(TAG, "Error saving data", e);
//        }
//    }
//
//    private String getFormattedPhoneNumber(Spinner countryCodeDropdown, EditText phoneNumber) {
//        return countryCodeDropdown.getSelectedItem().toString() + "-" + phoneNumber.getText().toString();
//    }
//
//    private void loadData() {
//        try {
//            try (FileInputStream inputStream = openFileInput(SETTINGS_FILE)) {
//                byte[] buffer = new byte[inputStream.available()];
//                inputStream.read(buffer);
//                String json = new String(buffer, "UTF-8");
//                JSONObject jsonObject = new JSONObject(json);
//
//                name.setText(jsonObject.optString("name"));
//                speedOfTTS.setText(jsonObject.optString("speedOfTTS"));
//                apiKey.setText(jsonObject.optString("apiKey"));
//
//                setPhoneNumberData(jsonObject.optString("phoneNumber1"), countryCodeDropdown1, phoneNumber1);
//                setPhoneNumberData(jsonObject.optString("phoneNumber2"), countryCodeDropdown2, phoneNumber2);
//                setDropdownSelection(languageOfTTSDropdown, R.array.language_array, jsonObject.optString("languageOfTTS"));
//
//                Log.d(TAG, "Data loaded: " + jsonObject.toString());
//            }
//        } catch (Exception e) {
//            Log.e(TAG, "Error loading data", e);
//        }
//    }
//
//    private void setPhoneNumberData(String phoneNumber, Spinner countryCodeDropdown, EditText phoneNumberEditText) {
//        if (!phoneNumber.isEmpty()) {
//            String[] parts = phoneNumber.split("-");
//            if (parts.length > 1) {
//                phoneNumberEditText.setText(parts[1]);
//                setDropdownSelection(countryCodeDropdown, R.array.country_codes, parts[0]);
//            }
//        }
//    }
//
//    private void setDropdownSelection(Spinner spinner, int arrayResId, String value) {
//        String[] array = getResources().getStringArray(arrayResId);
//        int index = Arrays.asList(array).indexOf(value);
//        if (index >= 0) {
//            spinner.setSelection(index);
//        }
//    }
//}
package com.example.vuzixapp;

import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.vuzix.sdk.speechrecognitionservice.VuzixSpeechClient;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {
    private static final String TAG = "SettingsActivity";
    private static final String SETTINGS_FILE = "settings.json";

    private String apiKeyString;
    private Button apiKey;
    private Spinner countryCodeDropdown1, countryCodeDropdown2;
    private EditText name, email, phoneNumber1, phoneNumber2;
    private TextView speedOfTTS;
    private Spinner languageOfTTSDropdown;
    private Button saveButton, increaseSpeedButton, decreaseSpeedButton;
    private TextToSpeech textToSpeech;
    private TextView datetimeText;
    private TextView batteryStatus;
    private ImageView wifiSymbol;

    private ImageView microphoneImage;

    private ImageView batteryImage;
    private final Handler handler = new Handler();
    VuzixSpeechClient vuzixSpeechClient;

    private ImageView bt;

    private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Hide the status bar.
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // Disable the default title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        datetimeText = toolbar.findViewById(R.id.datetime_text);
        batteryStatus = toolbar.findViewById(R.id.battery_status);
        wifiSymbol = toolbar.findViewById(R.id.wifi_symbol);
        microphoneImage = toolbar.findViewById(R.id.mic_icon);
        batteryImage = toolbar.findViewById(R.id.battery_icon);
        bt = toolbar.findViewById(R.id.bluetooth);
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(batteryReceiver, filter);
        registerReceiver(connectivityReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
        registerReceiver(bluetoothReceiver, new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED));
        handler.post(updateTimeRunnable);
        initializeViews();
        setupTextToSpeech();
        setupButtons();
        setupDropdowns();
        setupTextWatchers();
        loadData();

        try {
            VuzixSpeechClient.EnableRecognizer(getApplicationContext(), true);
        } catch (Exception e) {
            Log.e("VuzixSpeechClient", "VuzixSpeechClient not found");
            Toast.makeText(this, "VuzixSpeechClient not found", Toast.LENGTH_SHORT).show();
        }
        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = this.registerReceiver(null, ifilter);
        int status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;

        if (isCharging) {
            batteryImage.setImageResource(getBatteryChargeResource());
        }
        else {
            batteryImage.setImageResource(getBatteryImageResource());
        }
        //check bluetooth status
        BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter != null) {
            if (bluetoothAdapter.isEnabled()) {
                bt.setImageResource(R.drawable.icon_bt);
            } else {
                bt.setImageResource(R.drawable.icon_btoff);
            }
        }
        try{
            vuzixSpeechClient = new VuzixSpeechClient(this);
            vuzixSpeechClient.insertWakeWordPhrase("hello seva");
            vuzixSpeechClient.insertWakeWordPhrase("Hello Seva");
            vuzixSpeechClient.deletePhrase("Okay");
            vuzixSpeechClient.deletePhrase("Hello Vuzix");
            vuzixSpeechClient.deletePhrase("Hello Blade");
            vuzixSpeechClient.insertKeycodePhrase("Pause", KeyEvent.KEYCODE_UNKNOWN);
            vuzixSpeechClient.deletePhrase("Close");
            vuzixSpeechClient.insertKeycodePhrase("where am i", KeyEvent.KEYCODE_A);
        } catch (Exception e) {
            Log.e(TAG, "Error initializing VuzixSpeechClient", e);
        }
        registerReceiver(wakeWordReceiver, new IntentFilter(VuzixSpeechClient.ACTION_VOICE_COMMAND), Context.RECEIVER_NOT_EXPORTED);
    }


    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_A:
                textToSpeech.speak("You are in SEVA Configuration", TextToSpeech.QUEUE_FLUSH, null);
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(batteryReceiver);
        unregisterReceiver(connectivityReceiver);
        unregisterReceiver(wakeWordReceiver);
        unregisterReceiver(bluetoothReceiver);
        handler.removeCallbacks(updateTimeRunnable);
        textToSpeech.shutdown();
    }
    private final BroadcastReceiver wakeWordReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Bundle extras = intent.getExtras();
            if (extras != null) {
                boolean isRecognizerActive = extras.getBoolean(VuzixSpeechClient.RECOGNIZER_ACTIVE_BOOL_EXTRA, false);
                if (isRecognizerActive) {
                    microphoneImage.setImageResource(R.drawable.icon_mic_on);

                } else {
                    microphoneImage.setImageResource(R.drawable.icon_mic);

                }
            }
        }
    };
    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            batteryStatus.setText(level + "%");
            String action = intent.getAction();
            if (action != null) {
                if(action.equals(Intent.ACTION_POWER_CONNECTED)){
                    textToSpeech.speak("The device is charging", TextToSpeech.QUEUE_FLUSH, null, "CHARGING_STATUS");
                    batteryImage.setImageResource(getBatteryChargeResource());
                }
                if(action.equals(Intent.ACTION_POWER_DISCONNECTED)){
                    textToSpeech.speak("The charging has stopped", TextToSpeech.QUEUE_FLUSH, null, "CHARGING_STATUS");
                    batteryImage.setImageResource(getBatteryImageResource());
                }
            }
        }
    };
    private int getBatteryChargeResource() {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = this.registerReceiver(null, ifilter);
        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);

        if (level ==100) {
            return R.drawable.icon_battery100charging;
        } else if (level >= 80) {
            return R.drawable.icon_battery80charging;
        } else if (level >= 60) {
            return R.drawable.icon_battery60_charging;
        }else if (level >= 40) {
            return R.drawable.icon_battery40_charging;
        }else {
            return R.drawable.icon_battery20_charging;
        }
    }
    private int getBatteryImageResource() {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = this.registerReceiver(null, ifilter);
        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);

        if (level ==100) {
            return R.drawable.icon_battery100;
        } else if (level >= 80) {
            return R.drawable.icon_battery80;
        } else if (level >= 60) {
            return R.drawable.icon_battery60;
        }else if (level >= 40) {
            return R.drawable.icon_battery40;
        }else {
            return R.drawable.icon_battery20;
        }
    }
    private final BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
            if (state == BluetoothAdapter.STATE_ON) {
                bt.setImageResource(R.drawable.icon_bt);
            } else if (state == BluetoothAdapter.STATE_OFF) {
                bt.setImageResource(R.drawable.icon_btoff);
            }
        }
    };
    private final BroadcastReceiver connectivityReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            boolean isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();

            if (isConnected) {
                WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                int numberOfLevels = 4; // Define the number of levels you want to divide the signal strength into
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                int level = WifiManager.calculateSignalLevel(wifiInfo.getRssi(), numberOfLevels);

                switch (level) {
                    case 0:
                        wifiSymbol.setImageResource(R.drawable.wifi_error_blue);
                        break;
                    case 1:
                        wifiSymbol.setImageResource(R.drawable.icon_wifi30_blue);
                        break;
                    case 2:
                        wifiSymbol.setImageResource(R.drawable.icon_wifi60_blue);
                        break;
                    case 3:
                        wifiSymbol.setImageResource(R.drawable.icon_wifi100);
                        break;
                }
            }
        }
    };

    private final Runnable updateTimeRunnable = new Runnable() {
        @Override
        public void run() {
            datetimeText.setText(sdf.format(new Date()));
            handler.postDelayed(this, 1000); // Update every minute
        }
    };


    private void initializeViews() {
        name = findViewById(R.id.name);
        email = findViewById(R.id.email);
        speedOfTTS = findViewById(R.id.speedOfTTS);
        apiKey = findViewById(R.id.api_key);
        countryCodeDropdown1 = findViewById(R.id.countryCodeDropdown1);
        countryCodeDropdown2 = findViewById(R.id.countryCodeDropdown2);
        languageOfTTSDropdown = findViewById(R.id.languageOfTTSDropdown);
        phoneNumber1 = findViewById(R.id.phoneNumber1);
        phoneNumber2 = findViewById(R.id.phoneNumber2);
        saveButton = findViewById(R.id.saveButton);
        increaseSpeedButton = findViewById(R.id.increaseSpeedButton);
        decreaseSpeedButton = findViewById(R.id.decreaseSpeedButton);

        if (apiKeyString == null) {
            apiKey.setText(R.string.api_key_hint);
        } else {
            apiKey.setText(apiKeyString);
        }
    }

    private void setupTextToSpeech() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech.setLanguage(Locale.US);
                float speechRate = speedOfTTS.getText().toString().isEmpty() ? 1.0f : Float.parseFloat(speedOfTTS.getText().toString());
                textToSpeech.setSpeechRate(speechRate);
                textToSpeech.speak("Configuration opened", TextToSpeech.QUEUE_FLUSH, null);
            } else {
                Log.e(TAG, "Text to speech initialization failed");
            }
        });
    }

    private void setupButtons() {
        increaseSpeedButton.setOnClickListener(v -> adjustSpeechRate(0.5f));
        decreaseSpeedButton.setOnClickListener(v -> adjustSpeechRate(-0.5f));

        saveButton.setOnClickListener(v -> {
            disableSaveButton();
            saveData();
            navigateToMainActivity();
            enableSaveButton();
        });

        apiKey.setOnClickListener(v -> initiateQRCodeScan());
    }

    private void adjustSpeechRate(float adjustment) {
        float currentSpeed = Float.parseFloat(speedOfTTS.getText().toString());
        float newSpeed = currentSpeed + adjustment;
        if (newSpeed >= 0.5f && newSpeed <= 5.0f) {
            speedOfTTS.setText(String.valueOf(newSpeed));
        } else {
            Toast.makeText(this, adjustment > 0 ? "Maximum speed is 5" : "Minimum speed is 0.5", Toast.LENGTH_SHORT).show();
        }
    }

    private void disableSaveButton() {
        saveButton.setEnabled(false);
        saveButton.setBackgroundColor(getResources().getColor(R.color.grey));
    }

    private void enableSaveButton() {
        saveButton.setEnabled(true);
        saveButton.setBackgroundColor(getResources().getColor(R.color.purview));
    }

    private void navigateToMainActivity() {
        Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
        textToSpeech.speak("Configuration is being changed", TextToSpeech.QUEUE_FLUSH, null);
        startActivity(intent);
        finish();
    }

    private void initiateQRCodeScan() {
        IntentIntegrator integrator = new IntentIntegrator(SettingsActivity.this);
        integrator.setOrientationLocked(false);
        integrator.setBeepEnabled(false);
        integrator.initiateScan();
    }

    private void setupDropdowns() {
        ArrayAdapter<CharSequence> languageAdapter = ArrayAdapter.createFromResource(this, R.array.language_array, android.R.layout.simple_spinner_item);
        languageAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        languageOfTTSDropdown.setAdapter(languageAdapter);
        languageOfTTSDropdown.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedLanguage = languageOfTTSDropdown.getSelectedItem().toString();
                textToSpeech.setLanguage(new Locale(selectedLanguage));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        ArrayAdapter<CharSequence> countryCodeAdapter = ArrayAdapter.createFromResource(this, R.array.country_codes, android.R.layout.simple_spinner_item);
        countryCodeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        countryCodeDropdown1.setAdapter(countryCodeAdapter);
        countryCodeDropdown2.setAdapter(countryCodeAdapter);
    }

    private void setupTextWatchers() {
        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                checkFieldsForEmptyValues();
                validatePhoneNumbers();
            }
        };

        phoneNumber1.addTextChangedListener(textWatcher);
        phoneNumber2.addTextChangedListener(textWatcher);
        name.addTextChangedListener(textWatcher);
        email.addTextChangedListener(textWatcher);

        setupInputFilters();
    }

    private void validatePhoneNumbers() {
        if (phoneNumber1.getText().length() < 10 || phoneNumber2.getText().length() < 10) {
            Toast.makeText(this, "Phone number should be at least 10 digits", Toast.LENGTH_SHORT).show();
            disableSaveButton();
        }
    }

//    private boolean validatePhoneNumbers() {
//        boolean isValid = true;
//        if (phoneNumber1.getText().length() < 10 || phoneNumber2.getText().length() < 10) {
//            Toast.makeText(this, "Phone number should be at least 10 digits", Toast.LENGTH_SHORT).show();
//            isValid = false;
//        }
//        return isValid;
//    }


    private void setupInputFilters() {
        InputFilter letterFilter = (source, start, end, dest, dstart, dend) -> {
            for (int i = start; i < end; i++) {
                if (!Character.isLetter(source.charAt(i))) {
                    return "";
                }
            }
            return null;
        };

        InputFilter nameLengthFilter = new InputFilter.LengthFilter(20);
        name.setFilters(new InputFilter[]{letterFilter, nameLengthFilter});

        InputFilter digitFilter = (source, start, end, dest, dstart, dend) -> {
            for (int i = start; i < end; i++) {
                if (!Character.isDigit(source.charAt(i))) {
                    return "";
                }
            }
            return null;
        };

        InputFilter lengthFilter = new InputFilter.LengthFilter(11);
        InputFilter[] phoneFilters = new InputFilter[]{digitFilter, lengthFilter};

        phoneNumber1.setFilters(phoneFilters);
        phoneNumber2.setFilters(phoneFilters);
    }

    private void checkFieldsForEmptyValues() {
        boolean isEnabled = !name.getText().toString().isEmpty() &&
                !email.getText().toString().isEmpty() &&
                !phoneNumber1.getText().toString().isEmpty() &&
                !phoneNumber2.getText().toString().isEmpty() &&
                countryCodeDropdown1.getSelectedItem() != null &&
                countryCodeDropdown2.getSelectedItem() != null &&
                languageOfTTSDropdown.getSelectedItem() != null;


        //boolean isValid = !isEnabled && validatePhoneNumbers();

        saveButton.setEnabled(isEnabled);
        //saveButton.setEnabled(isValid);
        saveButton.setBackgroundColor(getResources().getColor(isEnabled ? R.color.purview : R.color.grey));
        //saveButton.setBackgroundColor(getResources().getColor(isValid ? R.color.purview : R.color.grey));
    }

    @Override
    protected void onStart() {
        super.onStart();
        textToSpeech.speak("Configuration opened", TextToSpeech.QUEUE_FLUSH, null);
    }

    @Override
    protected void onStop() {
        super.onStop();
        textToSpeech.speak("You are now in SEVA", TextToSpeech.QUEUE_FLUSH, null);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            handleQRCodeResult(result.getContents());
        }
    }

    private void handleQRCodeResult(String scannedData) {
        Log.d(TAG, "Scanned Data: " + scannedData);
        apiKeyString = scannedData;
        if (scannedData.length() > 15) {
            apiKey.setText(scannedData.substring(0, 15) + "***");
        } else {
            apiKey.setText(scannedData);
        }
    }

    private void saveData() {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("name", name.getText().toString());
            jsonObject.put("email", email.getText().toString());
            jsonObject.put("speedOfTTS", speedOfTTS.getText().toString());
            jsonObject.put("apiKey", apiKeyString);
            jsonObject.put("phoneNumber1", getFormattedPhoneNumber(countryCodeDropdown1, phoneNumber1));
            jsonObject.put("phoneNumber2", getFormattedPhoneNumber(countryCodeDropdown2, phoneNumber2));
            jsonObject.put("languageOfTTS", languageOfTTSDropdown.getSelectedItem().toString());

            try (FileOutputStream outputStream = openFileOutput(SETTINGS_FILE, Context.MODE_PRIVATE)) {
                outputStream.write(jsonObject.toString().getBytes());
                Log.d(TAG, "Data saved: " + jsonObject.toString());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error saving data", e);
        }
    }

    private String getFormattedPhoneNumber(Spinner countryCodeDropdown, EditText phoneNumber) {
        return countryCodeDropdown.getSelectedItem().toString() + "-" + phoneNumber.getText().toString();
    }

    private void loadData() {
        try {
            try (FileInputStream inputStream = openFileInput(SETTINGS_FILE)) {
                byte[] buffer = new byte[inputStream.available()];
                inputStream.read(buffer);
                String json = new String(buffer, "UTF-8");
                JSONObject jsonObject = new JSONObject(json);

                name.setText(jsonObject.optString("name"));
                email.setText(jsonObject.optString("email"));
                speedOfTTS.setText(jsonObject.optString("speedOfTTS"));
                apiKey.setText(jsonObject.optString("apiKey"));

                setPhoneNumberData(jsonObject.optString("phoneNumber1"), countryCodeDropdown1, phoneNumber1);
                setPhoneNumberData(jsonObject.optString("phoneNumber2"), countryCodeDropdown2, phoneNumber2);
                setDropdownSelection(languageOfTTSDropdown, R.array.language_array, jsonObject.optString("languageOfTTS"));

                Log.d(TAG, "Data loaded: " + jsonObject.toString());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading data", e);
        }
    }

    private void setPhoneNumberData(String phoneNumber, Spinner countryCodeDropdown, EditText phoneNumberEditText) {
        if (!phoneNumber.isEmpty()) {
            String[] parts = phoneNumber.split("-");
            phoneNumberEditText.setText(parts[1]);
            setDropdownSelection(countryCodeDropdown, R.array.country_codes, parts[0]);
        }
    }

    private void setDropdownSelection(Spinner spinner, int arrayResId, String value) {
        String[] array = getResources().getStringArray(arrayResId);
        int index = Arrays.asList(array).indexOf(value);
        if (index >= 0) {
            spinner.setSelection(index);
        }
    }
}