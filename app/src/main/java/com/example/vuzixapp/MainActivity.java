//package com.example.vuzixapp;
//
//import static com.google.zxing.integration.android.IntentIntegrator.REQUEST_CODE;
//
//import android.Manifest;
//import android.content.BroadcastReceiver;
//import android.content.ComponentName;
//import android.content.Context;
//import android.content.Intent;
//import android.content.IntentFilter;
//import android.content.SharedPreferences;
//import android.content.pm.PackageManager;
//import android.graphics.drawable.Drawable;
//import android.media.AudioManager;
//import android.media.ToneGenerator;
//import android.net.ConnectivityManager;
//import android.net.NetworkInfo;
//import android.net.Uri;
//import android.os.BatteryManager;
//import android.os.Build;
//import android.os.Bundle;
//import android.provider.Settings;
//import android.speech.tts.TextToSpeech;
//import android.util.Log;
//import android.view.KeyEvent;
//import android.view.LayoutInflater;
//import android.view.Menu;
//import android.view.MenuItem;
//import android.view.View;
//import android.view.ViewGroup;
//import android.widget.AdapterView;
//import android.widget.BaseAdapter;
//import android.widget.Button;
//import android.widget.GridView;
//import android.widget.ImageView;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.annotation.NonNull;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.core.app.ActivityCompat;
//import androidx.core.content.ContextCompat;
//
//import com.chaquo.python.PyObject;
//import com.chaquo.python.Python;
//import com.chaquo.python.android.AndroidPlatform;
//import com.example.vuzixapp.databinding.ActivityMainBinding;
//import com.vuzix.sdk.speechrecognitionservice.VuzixSpeechClient;
//
//import org.json.JSONObject;
//
//
//import java.io.FileInputStream;
//import java.nio.charset.StandardCharsets;
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.List;
//import java.util.Locale;
//
//public class MainActivity extends AppCompatActivity {
//    private static final int REQUEST_CODE_PERMISSIONS = 10;
//    private static final String[] REQUIRED_PERMISSIONS = new String[]{
//            Manifest.permission.BLUETOOTH,
//            Manifest.permission.BLUETOOTH_CONNECT,
//            Manifest.permission.INTERNET
//    };
//    public static final String FALL_DETECTED_ACTION = "com.example.fall.FALL_DETECTED";
//    public static final String FALL_RESOLVED_ACTION = "com.example.fall.FALL_RESOLVED";
//    public static final String FALL_RESET_ACTION = "com.example.fall.FALL_RESET";
//
//    private VuzixSpeechClient vuzixSpeechClient;
//    private TextToSpeech sevaTTS;
//    private SharedPreferences.OnSharedPreferenceChangeListener preferenceChangeListener;
//    private BroadcastReceiver fallDetectedReceiver;
//
//    private List<AppInfo> appInfos = new ArrayList<>();
//    private float speechSpeed;
//    private String userName;
//    private String phone1;
//    private String phone2;
//    private String ttsLanguage = "en-US";
//
//    private ActivityMainBinding binding;
//    private Button imFineButton;
//    ToneGenerator toneGenerator;
//
//    private boolean isWakeWordReceiverRegistered = false; // Flag to track receiver registration status
//    private final BroadcastReceiver wakeWordReceiver = new BroadcastReceiver() {
//        @Override
//        public void onReceive(Context context, Intent intent) {
//            Bundle extras = intent.getExtras();
//            if (extras != null) {
//                boolean isRecognizerActive = extras.getBoolean(VuzixSpeechClient.RECOGNIZER_ACTIVE_BOOL_EXTRA, false);
//                if (isRecognizerActive) {
//                    // Play a beep sound when the recognizer is activated
//                    if (toneGenerator != null) {
//                        sevaTTS.speak("microphone on", TextToSpeech.QUEUE_FLUSH, null, "WAKE_WORD");
//                        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 150); // Play beep for 150 ms
//                    }
//                }
//                else{
//                    // Play a beep sound when the recognizer is deactivated
//                    if (toneGenerator != null) {
//                        sevaTTS.speak("microphone off", TextToSpeech.QUEUE_FLUSH, null, "WAKE_WORD");
//                        toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 150); // Play beep for 150 ms
//                    }
//                }
//            }
//        }
//    };
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        binding = ActivityMainBinding.inflate(getLayoutInflater());
//        setContentView(binding.getRoot());
//        try {
//            VuzixSpeechClient.EnableRecognizer(getApplicationContext(), true);
//        }
//        catch(Exception e) {
//            Log.e("VuzixSpeechClient", "VuzixSpeechClient not found");
//            Toast.makeText(this, "VuzixSpeechClient not found", Toast.LENGTH_SHORT).show();
//        }
//        if (!Python.isStarted()) {
//            Python.start(new AndroidPlatform(this));
//        }
//        toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
//
//        setupTextToSpeech();
//        initializeAppInfos();
//        loadDataFromSettingsFile();
//        setupGridView();
//        setupSpeechClient();
//        startFallDetectionService();
//        setupUI();
//        setupBroadcastReceiver();
//        handleIntent(getIntent());
//        checkOverlayPermission();
//        registerWakeWordReceiver();
//
//    }
//
//    private void registerWakeWordReceiver() {
//        if (!isWakeWordReceiverRegistered) {
//            registerReceiver(wakeWordReceiver, new IntentFilter(VuzixSpeechClient.ACTION_VOICE_COMMAND));
//            isWakeWordReceiverRegistered = true;
//        }
//    }
//
//    private void unregisterWakeWordReceiver() {
//        if (isWakeWordReceiverRegistered) {
//            unregisterReceiver(wakeWordReceiver);
//            isWakeWordReceiverRegistered = false;
//        }
//    }
//
//    private void setupUI() {
//        imFineButton = binding.imFineButton;
//        imFineButton.setVisibility(View.GONE);  // Set initial visibility to GONE
//        imFineButton.setOnClickListener(v -> {
//            imFineButton.setVisibility(View.GONE);
//            Intent intent = new Intent(FALL_RESOLVED_ACTION);
//            sendBroadcast(intent);
//        });
//    }
//
//    @Override
//    protected void onNewIntent(Intent intent) {
//        super.onNewIntent(intent);
//        setIntent(intent);
//        handleIntent(intent);
//    }
//
//    @Override
//    protected void onPause() {
//        super.onPause();
//        unregisterWakeWordReceiver();
//    }
//
//    @Override
//    protected void onResume() {
//        super.onResume();
//        loadDataFromSettingsFile();
//        registerWakeWordReceiver();
//    }
//
//    @Override
//    public void onBackPressed() {
//        // Do nothing to disable back button
//    }
//
//    @Override
//    public boolean onCreateOptionsMenu(Menu menu) {
//        getMenuInflater().inflate(R.menu.menu_main, menu);
//        return true;
//    }
//
//    @Override
//    public boolean onOptionsItemSelected(MenuItem item) {
//        int id = item.getItemId();
//        if (id == R.id.action_config) {
//            startActivity(new Intent(this, SettingsActivity.class));
//            return true;
//        }
//        if (id == R.id.action_settings) {
//            startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
//            return true;
//        }
//        if (id == R.id.action_battery) {
//            int batteryPercentage = getBatteryPercentage(this);
//            sevaTTS.speak("Battery percentage is " + batteryPercentage + " percent", TextToSpeech.QUEUE_FLUSH, null, "BATTERY_PERCENTAGE");
//            return true;
//        }
//        if(id==R.id.action_wifi){
//            if (!isInternetAvailable()) {
//                sevaTTS.speak("There is no internet connection", TextToSpeech.QUEUE_ADD, null, "NO_INTERNET");
//            }else{
//                sevaTTS.speak("Internet connection is available", TextToSpeech.QUEUE_ADD, null, "INTERNET_AVAILABLE");
//            }
//            return true;
//        }
//        return super.onOptionsItemSelected(item);
//    }
//
//    @Override
//    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
//        super.onActivityResult(requestCode, resultCode, data);
//        if (requestCode == REQUEST_CODE) {
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
//                Toast.makeText(this, "Permission not granted", Toast.LENGTH_SHORT).show();
//            }
//        }
//    }
//
//    @Override
//    public boolean onKeyDown(int keyCode, KeyEvent event) {
//        switch (keyCode) {
//            case KeyEvent.KEYCODE_B:
//                launchApp("Scene Recognition");
//                return true;
//            case KeyEvent.KEYCODE_C:
//                launchApp("Read For Me");
//                return true;
//            case KeyEvent.KEYCODE_D:
//                launchApp("Face Recognition");
//                return true;
//            case KeyEvent.KEYCODE_E:
//                launchApp("Count It");
//                return true;
//            case KeyEvent.KEYCODE_F:
//                launchApp("Object Detection");
//                return true;
//            case KeyEvent.KEYCODE_H:
//                sevaTTS.speak("The apps present on device are: " + String.join(", ", getAppNames()), TextToSpeech.QUEUE_FLUSH, null, "APPS_LIST");
//                return true;
//            case KeyEvent.KEYCODE_G:
//                launchApp("IRAA");
//                return true;
//            case KeyEvent.KEYCODE_I:
//                sevaTTS.stop();
//                return true;
//            case KeyEvent.KEYCODE_V:
//                startActivity(new Intent(this, SettingsActivity.class));
//                return true;
//            case KeyEvent.KEYCODE_X:
//                launchApp("Call My Guide");
//                return true;
//            case KeyEvent.KEYCODE_S:
//                handleSOS();
//                return true;
//            case KeyEvent.KEYCODE_T:
//                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
//                return true;
//            case KeyEvent.KEYCODE_M:
//                imFineButton.performClick();
//                return true;
//            case KeyEvent.KEYCODE_N:
//                int batteryPercentage = getBatteryPercentage(this);
//                sevaTTS.speak("Battery percentage is " + batteryPercentage + " percent", TextToSpeech.QUEUE_FLUSH, null, "BATTERY_PERCENTAGE");
//                return true;
//            case KeyEvent.KEYCODE_W:
//                sevaTTS.speak("You are in the main app", TextToSpeech.QUEUE_FLUSH, null, "APP_NAME");
//                return true;
//            case KeyEvent.KEYCODE_R:
//                if (!isInternetAvailable()) {
//                    sevaTTS.speak("There is no internet connection", TextToSpeech.QUEUE_ADD, null, "NO_INTERNET");
//                }else{
//                    sevaTTS.speak("Internet connection is available", TextToSpeech.QUEUE_ADD, null, "INTERNET_AVAILABLE");
//                }
//                return true;
//            case KeyEvent.KEYCODE_Y:
//                launchApp("Find my Device");
//                return true;
//            default:
//                return super.onKeyDown(keyCode, event);
//        }
//    }
//
//    @Override
//    protected void onDestroy() {
//        super.onDestroy();
//        sevaTTS.speak("closing seva", TextToSpeech.QUEUE_FLUSH, null, "BACK_HOME");
//        shutdownTextToSpeech();
//        unregisterReceiver(fallDetectedReceiver);
//        SharedPreferences sharedPreferences = getSharedPreferences("MySharedPref", MODE_PRIVATE);
//        sharedPreferences.unregisterOnSharedPreferenceChangeListener(preferenceChangeListener);
//        if (toneGenerator != null) {
//            toneGenerator.release();
//        }
//        unregisterWakeWordReceiver();
//
//    }
//
//    @Override
//    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
//        if (requestCode == REQUEST_CODE_PERMISSIONS && allPermissionsGranted()) {
//            setupTextToSpeech();
//        } else {
//            finish();
//        }
//    }
//
//    private void setupTextToSpeech() {
//        sevaTTS = new TextToSpeech(this, status -> {
//            if (status != TextToSpeech.ERROR) {
//                sevaTTS.setLanguage(Locale.forLanguageTag(ttsLanguage));
//                sevaTTS.setSpeechRate(speechSpeed);
//                sevaTTS.speak("Welcome to SEVA app, " + userName + ". Please select an app to start.", TextToSpeech.QUEUE_FLUSH, null, "WELCOME_MSG");
//                sevaTTS.speak("The apps present on device are: " + String.join(", ", getAppNames()), TextToSpeech.QUEUE_ADD, null, "APPS_LIST");
//            } else {
//                Log.d("Vuzix App", "Text to speech initialization failed");
//            }
//        });
//    }
//
//    private void shutdownTextToSpeech() {
//        if (sevaTTS != null) {
//            try {
//                Thread.sleep(2000);
//            } catch (InterruptedException e) {
//                throw new RuntimeException(e);
//            }
//            sevaTTS.shutdown();
//        }
//    }
//
//    private void initializeAppInfos() {
//        for (String appName : getAppNames()) {
//            int iconResId = getIconResource(appName);
//            Drawable icon = ContextCompat.getDrawable(this, iconResId);
//            appInfos.add(new AppInfo(appName, icon));
//        }
//    }
//
//    private void setupGridView() {
//        GridView gridView = binding.gridView;
//        AppAdapter appAdapter = new AppAdapter(this, appInfos);
//        gridView.setAdapter(appAdapter);
//        gridView.setOnItemClickListener(this::onGridViewClicked);
//    }
//
//    private void setupSpeechClient() {
//        try {
//            vuzixSpeechClient = new VuzixSpeechClient(this);
//            vuzixSpeechClient.insertKeycodePhrase("describe scene", KeyEvent.KEYCODE_B);
//            vuzixSpeechClient.insertKeycodePhrase("Scene Recognition", KeyEvent.KEYCODE_B);
//            vuzixSpeechClient.insertKeycodePhrase("read text", KeyEvent.KEYCODE_C);
//            vuzixSpeechClient.insertKeycodePhrase("Read For Me", KeyEvent.KEYCODE_C);
//            vuzixSpeechClient.insertKeycodePhrase("recognize faces", KeyEvent.KEYCODE_D);
//            vuzixSpeechClient.insertKeycodePhrase("Face Recognition", KeyEvent.KEYCODE_D);
//            vuzixSpeechClient.insertKeycodePhrase("detect currency", KeyEvent.KEYCODE_E);
//            vuzixSpeechClient.insertKeycodePhrase("Count It", KeyEvent.KEYCODE_E);
//            vuzixSpeechClient.insertKeycodePhrase("detect objects", KeyEvent.KEYCODE_F);
//            vuzixSpeechClient.insertKeycodePhrase("Object Detection", KeyEvent.KEYCODE_F);
//            vuzixSpeechClient.insertKeycodePhrase("find distance", KeyEvent.KEYCODE_F);
//            vuzixSpeechClient.insertKeycodePhrase("Talk To Me", KeyEvent.KEYCODE_G);
//            vuzixSpeechClient.insertKeycodePhrase("Talk to me", KeyEvent.KEYCODE_G);
//            vuzixSpeechClient.insertWakeWordPhrase("hello iraa");
//            vuzixSpeechClient.insertKeycodePhrase("repeat", KeyEvent.KEYCODE_H);
//            vuzixSpeechClient.insertKeycodePhrase("say again", KeyEvent.KEYCODE_H);
//            vuzixSpeechClient.deletePhrase("Okay");
//            vuzixSpeechClient.deletePhrase("Open");
//            vuzixSpeechClient.deletePhrase("Hello Vuzix");
//            vuzixSpeechClient.deletePhrase("Hello Blade");
//            vuzixSpeechClient.insertKeycodePhrase("stop", KeyEvent.KEYCODE_I);
//            vuzixSpeechClient.insertWakeWordPhrase("hello ira");
//            vuzixSpeechClient.insertWakeWordPhrase("hello airaa");
//            vuzixSpeechClient.insertWakeWordPhrase("hello aira");
//            vuzixSpeechClient.insertKeycodePhrase("Configuration", KeyEvent.KEYCODE_V);
//            vuzixSpeechClient.insertKeycodePhrase("Open Configuration", KeyEvent.KEYCODE_V);
//            vuzixSpeechClient.insertKeycodePhrase("Call My Guide", KeyEvent.KEYCODE_X);
//            vuzixSpeechClient.insertKeycodePhrase("Guide me", KeyEvent.KEYCODE_X);
//            vuzixSpeechClient.insertKeycodePhrase("SOS", KeyEvent.KEYCODE_S);
//            vuzixSpeechClient.insertKeycodePhrase("Help", KeyEvent.KEYCODE_S);
//            vuzixSpeechClient.insertKeycodePhrase("Emergency", KeyEvent.KEYCODE_S);
//            vuzixSpeechClient.insertKeycodePhrase("System Settings", KeyEvent.KEYCODE_T);
//            vuzixSpeechClient.insertKeycodePhrase("Settings", KeyEvent.KEYCODE_T);
//            vuzixSpeechClient.insertKeycodePhrase("Open Settings", KeyEvent.KEYCODE_T);
//            vuzixSpeechClient.insertKeycodePhrase("I am fine", KeyEvent.KEYCODE_M);
//            vuzixSpeechClient.insertKeycodePhrase("I am okay", KeyEvent.KEYCODE_M);
//            vuzixSpeechClient.insertKeycodePhrase("I am good", KeyEvent.KEYCODE_M);
//            vuzixSpeechClient.insertKeycodePhrase("Battery", KeyEvent.KEYCODE_N);
//            vuzixSpeechClient.insertKeycodePhrase("Battery Status", KeyEvent.KEYCODE_N);
//            vuzixSpeechClient.insertKeycodePhrase("Where am I", KeyEvent.KEYCODE_W);
//            vuzixSpeechClient.insertKeycodePhrase("Wifi", KeyEvent.KEYCODE_R);
//            vuzixSpeechClient.insertKeycodePhrase("Wifi Status", KeyEvent.KEYCODE_R);
//            vuzixSpeechClient.insertKeycodePhrase("Internet", KeyEvent.KEYCODE_R);
//            vuzixSpeechClient.insertKeycodePhrase("Internet Status", KeyEvent.KEYCODE_R);
//            vuzixSpeechClient.insertKeycodePhrase("Find my Device", KeyEvent.KEYCODE_Y);
//            vuzixSpeechClient.insertKeycodePhrase("Where is my Device", KeyEvent.KEYCODE_Y);
//
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//    }
//
//    private void setupBroadcastReceiver() {
//        fallDetectedReceiver = new BroadcastReceiver() {
//            @Override
//            public void onReceive(Context context, Intent intent) {
//                if (intent != null) {
//                    String action = intent.getAction();
//                    if (FALL_DETECTED_ACTION.equals(action)) {
//                        handleFallDetected();
//                    } else if (FALL_RESET_ACTION.equals(action)) {
//                        handleFallReset();
//                    } else if ("com.example.fall.IM_FINE".equals(action)) {
//                        imFineButton.performClick();
//                    }
//                }
//            }
//        };
//
//        IntentFilter filter = new IntentFilter();
//        filter.addAction(FALL_DETECTED_ACTION);
//        filter.addAction(FALL_RESET_ACTION);
//        filter.addAction("com.example.fall.IM_FINE");
//        registerReceiver(fallDetectedReceiver, filter);
//    }
//
//    private void checkOverlayPermission() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
//            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
//            startActivityForResult(intent, REQUEST_CODE);
//        }
//    }
//
//    private void handleFallDetected() {
//        Log.d("MainActivity", "FALL_DETECTED_ACTION received");
//        imFineButton.setVisibility(View.VISIBLE);
//    }
//
//    private void handleFallReset() {
//        Log.d("MainActivity", "FALL_RESET_ACTION received");
//        imFineButton.setVisibility(View.GONE);
//    }
//
//    private void handleIntent(Intent intent) {
//        if (intent != null) {
//            String action = intent.getAction();
//            if (FALL_DETECTED_ACTION.equals(action)) {
//                handleFallDetected();
//            } else if (FALL_RESET_ACTION.equals(action)) {
//                handleFallReset();
//            }
//        }
//    }
//
//    private void loadDataFromSettingsFile() {
//        try {
//            String filename = "settings.json";
//            FileInputStream inputStream = openFileInput(filename);
//            int size = inputStream.available();
//            byte[] buffer = new byte[size];
//            inputStream.read(buffer);
//            inputStream.close();
//            String json = new String(buffer, StandardCharsets.UTF_8);
//
//            JSONObject jsonObject = new JSONObject(json);
//            userName = jsonObject.optString("name", "Vuzix User");
//            speechSpeed = Float.parseFloat(jsonObject.optString("speedOfTTS", "1.0"));
//            phone1 = jsonObject.optString("phoneNumber1", "1234567890");
//            phone2 = jsonObject.optString("phoneNumber2", "1234567890");
//            ttsLanguage = getLanguageCode(jsonObject.optString("languageOfTTS", "English"));
//
//            Log.d("Vuzix App", "User Name: " + userName);
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//    }
//
//    private void handleSOS() {
//        if (phone1 == null || phone1.isEmpty() || phone2 == null || phone2.isEmpty() || phone1.equals("1234567890") || phone2.equals("1234567890") || phone1.equals("+1-")|| phone2.equals("+1-") ){
//            sevaTTS.speak("Phone numbers are not set in the configurations. Please set the phone numbers.", TextToSpeech.QUEUE_FLUSH, null, "NO_PHONE_NUMBERS");
//            startActivity(new Intent(this, SettingsActivity.class));
//        } else {
//            sevaTTS.speak("ok " + userName + " Initiating SOS", TextToSpeech.QUEUE_FLUSH, null, "STARTING_APP");
//            Python py = Python.getInstance();
//            PyObject pyf = py.getModule("soscall");
//            pyf.callAttr("call", phone1, phone2);
//        }
//    }
//
//    private boolean allPermissionsGranted() {
//        for (String permission : REQUIRED_PERMISSIONS) {
//            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
//                return false;
//            }
//        }
//        return true;
//    }
//
//    private boolean isInternetAvailable() {
//        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
//        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
//        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
//    }
//
//    private void startFallDetectionService() {
//        Intent intent = new Intent(this, FallDetectionService.class);
//        ContextCompat.startForegroundService(this, intent);
//    }
//
//    private int getBatteryPercentage(Context context) {
//        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
//        Intent batteryStatus = context.registerReceiver(null, ifilter);
//
//        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
//        int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
//
//        float batteryPct = level / (float) scale;
//        return (int) (batteryPct * 100);
//    }
//
//    private void launchApp(String appName) {
//        sevaTTS.speak("ok " + userName + " Opening " + appName, TextToSpeech.QUEUE_FLUSH, null, "STARTING_APP");
//        Intent launchIntent = new Intent();
//
//        switch (appName) {
//            case "Scene Recognition":
//                launchIntent.setComponent(new ComponentName("com.example.scenerecognition", "com.example.scenerecognition.MainActivity"));
//                break;
//            case "Read For Me":
//                launchIntent.setComponent(new ComponentName("com.example.textreader", "com.example.textreader.MainActivity"));
//                break;
//            case "Face Recognition":
//                launchIntent.setComponent(new ComponentName("org.tensorflow.lite.examples.facerecognition", "org.tensorflow.lite.examples.facerecognition.SplashActivity"));
//                break;
//            case "Count It":
//                launchIntent.setComponent(new ComponentName("com.example.currency", "com.example.currency.MainActivity"));
//                break;
//            case "Object Detection":
//                launchIntent.setComponent(new ComponentName("com.purview.objectdetection", "com.purview.objectdetection.MainActivity"));
//                break;
//            case "IRAA":
//                launchIntent.setComponent(new ComponentName("com.example.chatgpt", "com.example.chatgpt.MainActivity"));
//                break;
//            case "Call My Guide":
//                launchIntent.setComponent(new ComponentName("com.example.veye", "com.example.veye.SplashActivity"));
//                break;
//            case "SOS":
//                handleSOS();
//                return;
//            case "Fall Detection":
//                Toast.makeText(MainActivity.this, "Fall Detection is already running", Toast.LENGTH_SHORT).show();
//                break;
//            case "Find my Device":
//                try {
//                    launchIntent.setComponent(new ComponentName("com.example.glasses_findmyglasses_v2", "com.example.glasses_findmyglasses_v2.MainActivity"));
//                } catch (Exception e) {
//                    Log.e("MainActivity", "Failed to start " + appName, e);
//                    Toast.makeText(MainActivity.this, "Failed to start " + appName, Toast.LENGTH_SHORT).show();
//                    break;
//                }
//                launchIntent.setComponent(new ComponentName("com.example.glasses_findmyglasses_v2", "com.example.glasses_findmyglasses_v2.EmailInputActivity"));
//                break;
//            default:
//                Toast.makeText(MainActivity.this, "Failed to start " + appName, Toast.LENGTH_SHORT).show();
//                return;
//        }
//
//        try {
//            startActivity(launchIntent);
//        } catch (Exception e) {
//            Log.e("MainActivity", "Failed to start " + appName, e);
//            Toast.makeText(MainActivity.this, "Failed to start " + appName, Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    private void onGridViewClicked(AdapterView<?> parent, View view, int position, long id) {
//        AppInfo appInfo = (AppInfo) parent.getItemAtPosition(position);
//        launchApp(appInfo.getName());
//    }
//
//    private int getIconResource(String appName) {
//        switch (appName) {
//            case "Scene Recognition":
//                return R.drawable.ic_scene_recognition;
//            case "Read For Me":
//                return R.drawable.ic_text_reader;
//            case "Face Recognition":
//                return R.drawable.ic_face_recognition;
//            case "Count It":
//                return R.drawable.ic_currency_detector;
//            case "Object Detection":
//                return R.drawable.ic_object_detection;
//            case "IRAA":
//                return R.drawable.iraa;
//            case "Call My Guide":
//                return R.drawable.ic_vela;
//            case "SOS":
//                return R.drawable.sos;
//            case "Fall Detection":
//                return R.drawable.ic_fall_detection;
//            case "Find my Device":
//                return R.drawable.ic_findmydevice;
//            default:
//                return R.drawable.ic_default_icon;
//        }
//    }
//
//    private String getLanguageCode(String language) {
//        switch (language) {
//            case "English":
//                return "en-US";
//            case "French":
//                return "fr-FR";
//            case "Spanish":
//                return "ES";
//            case "German":
//                return "DE";
//            case "Italian":
//                return "IT";
//            case "Japanese":
//                return "JP";
//            case "Korean":
//                return "KO";
//            case "Chinese":
//                return "ZH";
//            default:
//                return "en-US";
//        }
//    }
//
//    private List<String> getAppNames() {
//        return Arrays.asList("Scene Recognition", "Read For Me", "Face Recognition", "Count It", "Object Detection", "IRAA", "Call My Guide", "SOS", "Fall Detection","Find my Device");
//    }
//
//    private static class AppInfo {
//        private final String name;
//        private final Drawable icon;
//
//        AppInfo(String name, Drawable icon) {
//            this.name = name;
//            this.icon = icon;
//        }
//
//        String getName() {
//            return name;
//        }
//
//        Drawable getIcon() {
//            return icon;
//        }
//    }
//
//    private static class AppAdapter extends BaseAdapter {
//        private final Context context;
//        private final List<AppInfo> appInfos;
//
//        AppAdapter(Context context, List<AppInfo> appInfos) {
//            this.context = context;
//            this.appInfos = appInfos;
//        }
//
//        @Override
//        public int getCount() {
//            return appInfos.size();
//        }
//
//        @Override
//        public Object getItem(int position) {
//            return appInfos.get(position);
//        }
//
//        @Override
//        public long getItemId(int position) {
//            return position;
//        }
//
//        @Override
//        public View getView(int position, View convertView, ViewGroup parent) {
//            if (convertView == null) {
//                convertView = LayoutInflater.from(context).inflate(R.layout.grid_item, parent, false);
//            }
//            ImageView icon = convertView.findViewById(R.id.app_icon);
//            TextView name = convertView.findViewById(R.id.app_name);
//
//            AppInfo appInfo = appInfos.get(position);
//            icon.setImageDrawable(appInfo.getIcon());
//            name.setText(appInfo.getName());
//
//            return convertView;
//        }
//    }
//}
package com.example.vuzixapp;

import static android.view.KeyEvent.*;
import static com.google.zxing.integration.android.IntentIntegrator.REQUEST_CODE;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.example.vuzixapp.databinding.ActivityMainBinding;
import com.vuzix.sdk.speechrecognitionservice.VuzixSpeechClient;

import org.json.JSONObject;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final String CHANNEL_ID = "custom_notification_channel";
    private static final int REQUEST_CODE_PERMISSIONS = 10;
    private static final String[] REQUIRED_PERMISSIONS = new String[]{
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.INTERNET,
    };
    public static final String FALL_DETECTED_ACTION = "com.example.fall.FALL_DETECTED";
    public static final String FALL_RESOLVED_ACTION = "com.example.fall.FALL_RESOLVED";
    public static final String FALL_RESET_ACTION = "com.example.fall.FALL_RESET";

    private VuzixSpeechClient vuzixSpeechClient;
    private TextToSpeech sevaTTS;
    private SharedPreferences.OnSharedPreferenceChangeListener preferenceChangeListener;
    private BroadcastReceiver fallDetectedReceiver;

    private List<AppInfo> appInfos = new ArrayList<>();
    private float speechSpeed;
    private String userName;
    private String phone1;
    private String phone2;
    private String ttsLanguage = "en-US";
    DevicePolicyManager devicePolicyManager;
    private boolean isDPADKeyEnabled = false;
    ComponentName adminComponent;
    private ActivityMainBinding binding;
    private Button imFineButton;
    ToneGenerator toneGenerator;
    private TextView datetimeText;
    private TextView batteryStatus;
    private ImageView wifiSymbol;

    private ImageView batteryImage;
    private ImageView microphoneImage;
//    public MediaPlayer mediaPlayer;

    private ImageView bt;
    private final Handler handler = new Handler();
    private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private boolean isWakeWordReceiverRegistered = false; // Flag to track receiver registration status
    private final BroadcastReceiver wakeWordReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Bundle extras = intent.getExtras();
            if (extras != null) {
                boolean isRecognizerActive = extras.getBoolean(VuzixSpeechClient.RECOGNIZER_ACTIVE_BOOL_EXTRA, false);
                if (isRecognizerActive) {
                    // Play a beep sound when the recognizer is activated
                    if (toneGenerator != null) {
                        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 200); // Play beep for 150 ms
//                        mediaPlayer = MediaPlayer.create(MainActivity.this, R.raw.microphone_on);
//                        mediaPlayer.start();
                        //set microphone image as mic on
                        microphoneImage.setImageResource(R.drawable.icon_mic_on);
//                        new Handler().postDelayed(new Runnable() {
//                            @Override
//                            public void run() {
//                                mediaPlayer.stop();
//                            }
//                        }, 1000);
                    }
                } else {
                    // Play a beep sound when the recognizer is deactivated
                    if (toneGenerator != null) {
                        toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 200); // Play beep for 150 ms
//                        mediaPlayer = MediaPlayer.create(MainActivity.this, R.raw.microphone_off);
//                        mediaPlayer.start();

                        //set microphone image as mic off
                        microphoneImage.setImageResource(R.drawable.icon_mic);
                        //stop mediaplayer after 1 second
//                        new Handler().postDelayed(new Runnable() {
//                            @Override
//                            public void run() {
//                                mediaPlayer.stop();
//                            }
//                        }, 1000);
                    }
                }
            }
        }
    };

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // Hide the status bar.
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);// Set up the custom toolbar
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
        try {
            VuzixSpeechClient.EnableRecognizer(getApplicationContext(), true);
        } catch (Exception e) {
            Log.e("VuzixSpeechClient", "VuzixSpeechClient not found");
            Toast.makeText(this, "VuzixSpeechClient not found", Toast.LENGTH_SHORT).show();
        }
        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }
        toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
         devicePolicyManager = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
         adminComponent = new ComponentName(this, MyAdmin.class);

        if (!devicePolicyManager.isAdminActive(adminComponent)) {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Your explanation here");
            startActivityForResult(intent, REQUEST_CODE);
        }
        // Check if the device is charging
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
        setupTextToSpeech();
        initializeAppInfos();
        loadDataFromSettingsFile();
        setupGridView();
        setupSpeechClient();
        startFallDetectionService();
        setupUI();
        setupBroadcastReceiver();
        handleIntent(getIntent());
        checkOverlayPermission();
        registerWakeWordReceiver();
    }

    private final Runnable updateTimeRunnable = new Runnable() {
        @Override
        public void run() {
            datetimeText.setText(sdf.format(new Date()));
            handler.postDelayed(this, 1000);
        }
    };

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
    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            batteryStatus.setText(level + "%");
            String action = intent.getAction();
            if (action != null) {
                if(action.equals(Intent.ACTION_POWER_CONNECTED)){
                    sevaTTS.speak("The device is charging", TextToSpeech.QUEUE_FLUSH, null, "CHARGING_STATUS");
                    batteryImage.setImageResource(getBatteryChargeResource());
                }
                if(action.equals(Intent.ACTION_POWER_DISCONNECTED)){
                    sevaTTS.speak("The charging has stopped", TextToSpeech.QUEUE_FLUSH, null, "CHARGING_STATUS");
                    batteryImage.setImageResource(getBatteryImageResource());
                }
            }
        }
    };
    private int getBatteryChargeResource() {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = this.registerReceiver(null, ifilter);
        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);

        if (level >=100) {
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
//    private final BroadcastReceiver connectivityReceiver = new BroadcastReceiver() {
//        @Override
//        public void onReceive(Context context, Intent intent) {
//            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
//            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
//            boolean isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();
//
//            if (isConnected) {
//                WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
//                int numberOfLevels = 4; // Define the number of levels you want to divide the signal strength into
//                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
//                int level = WifiManager.calculateSignalLevel(wifiInfo.getRssi(), numberOfLevels);
//
//                switch (level) {
//                    case 0:
//                        wifiSymbol.setImageResource(R.drawable.wifi_error_blue);
//                        break;
//                    case 1:
//                        wifiSymbol.setImageResource(R.drawable.icon_wifi30_blue);
//                        break;
//                    case 2:
//                        wifiSymbol.setImageResource(R.drawable.icon_wifi60_blue);
//                        break;
//                    case 3:
//                        wifiSymbol.setImageResource(R.drawable.icon_wifi100);
//                        break;
//                }
//            }
//        }
//    };

    private final BroadcastReceiver connectivityReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            boolean isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();

            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);

            if (wifiManager.isWifiEnabled()) {
                if (isConnected && activeNetwork.getType() == ConnectivityManager.TYPE_WIFI) {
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
                        default:
                            wifiSymbol.setImageResource(R.drawable.wifi_error_blue);
                            break;
                    }
                } else {
                    // No Wi-Fi connection, but Wi-Fi is enabled
                    wifiSymbol.setImageResource(R.drawable.wifi_error_blue);
                }
            } else {
                // Wi-Fi is disabled
                wifiSymbol.setImageResource(R.drawable.wifi_error_blue);
            }
        }
    };


    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerWakeWordReceiver() {
        if (!isWakeWordReceiverRegistered) {
            registerReceiver(wakeWordReceiver, new IntentFilter(VuzixSpeechClient.ACTION_VOICE_COMMAND), Context.RECEIVER_NOT_EXPORTED);
            isWakeWordReceiverRegistered = true;
        }
    }

    private void unregisterWakeWordReceiver() {
        if (isWakeWordReceiverRegistered) {
            unregisterReceiver(wakeWordReceiver);
            isWakeWordReceiverRegistered = false;
        }
    }
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (isDPADKeyEnabled) {
            int action = event.getAction();
            int keyCode = event.getKeyCode();

            switch (keyCode) {
                case KEYCODE_ENTER:
                case KEYCODE_MENU:
                case KEYCODE_BACK:
                case KEYCODE_FORWARD_DEL:
                case KEYCODE_DEL:
                case KEYCODE_SLEEP:
                    return true;
                default:
                    return super.dispatchKeyEvent(event);
            }
        }
        return super.dispatchKeyEvent(event);
    }

    public void setDPADKeyEnabled(boolean enabled) {
        this.isDPADKeyEnabled = enabled;
    }
    private void setupUI() {
        imFineButton = binding.imFineButton;
        imFineButton.setVisibility(View.GONE);  // Set initial visibility to GONE
        imFineButton.setOnClickListener(v -> {
            imFineButton.setVisibility(View.GONE);
            Intent intent = new Intent(FALL_RESOLVED_ACTION);
            intent.setPackage(getPackageName());
            sendBroadcast(intent);
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (isWakeWordReceiverRegistered) {
            unregisterWakeWordReceiver();
        }
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }
        try {
            unregisterReceiver(connectivityReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }try {
            unregisterReceiver(bluetoothReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }
        handler.removeCallbacks(updateTimeRunnable);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDataFromSettingsFile();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(batteryReceiver, filter);
        registerReceiver(connectivityReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
        registerReceiver(bluetoothReceiver, new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED));
        handler.post(updateTimeRunnable);


    }

    @Override
    public void onBackPressed() {
        // Do nothing to disable back button
        super.onBackPressed();
    }

//    @Override
//    public boolean onCreateOptionsMenu(Menu menu) {
//        getMenuInflater().inflate(R.menu.menu_main, menu);
//        return true;
//    }
//
//    @Override
//    public boolean onOptionsItemSelected(MenuItem item) {
//        int id = item.getItemId();
//        if (id == R.id.action_config) {
//            startActivity(new Intent(this, SettingsActivity.class));
//            return true;
//        }
//        if (id == R.id.action_settings) {
//            startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
//            return true;
//        }
//        if (id == R.id.action_battery) {
//            int batteryPercentage = getBatteryPercentage(this);
//            sevaTTS.speak("Battery percentage is " + batteryPercentage + " percent", TextToSpeech.QUEUE_FLUSH, null, "BATTERY_PERCENTAGE");
//            return true;
//        }
//        if (id == R.id.action_wifi) {
//            if (!isInternetAvailable()) {
//                sevaTTS.speak("There is no internet connection", TextToSpeech.QUEUE_ADD, null, "NO_INTERNET");
//            } else {
//                sevaTTS.speak("Internet connection is available", TextToSpeech.QUEUE_ADD, null, "INTERNET_AVAILABLE");
//            }
//            return true;
//        }
//        return super.onOptionsItemSelected(item);
//    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Permission not granted", Toast.LENGTH_SHORT).show();
            }
        }
        if (requestCode == REQUEST_CODE) {
            if (resultCode == Activity.RESULT_OK) {

            } else {
                // User has denied the admin privileges
            }
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KEYCODE_B:
                launchApp("Describe Scene");
                return true;
            case KEYCODE_C:
                launchApp("Read For Me");
                return true;
            case KEYCODE_D:
                launchApp("Recognize Face");
                return true;
            case KEYCODE_E:
                launchApp("Count For Me");
                return true;
            case KEYCODE_F:
                launchApp("Identify Object");
                return true;
            case KEYCODE_H:
                sevaTTS.speak("The apps present on device are: " + String.join(", ", getAppNames()), TextToSpeech.QUEUE_FLUSH, null, "APPS_LIST");
                return true;
            case KEYCODE_G:
                launchApp("Talk To Me");
                return true;
            case KEYCODE_I:
                sevaTTS.stop();
                return true;
            case KEYCODE_J:
                launchApp("Translate For Me");
                return true;
            case KEYCODE_V:
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            case KEYCODE_X:
                launchApp("Call My Guide");
                return true;
            case KEYCODE_Z:
                launchApp("Music Player");
                return true;
            case KEYCODE_P:
                launchApp("Magnifier");
                return true;
            case KEYCODE_S:
                handleSOS();
                return true;
            case KEYCODE_T:
                showSettingsDialog();
                return true;
            case KEYCODE_K:
                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
            case KEYCODE_M:
                imFineButton.performClick();
                return true;
            case KEYCODE_N:
                int batteryPercentage = getBatteryPercentage(this);
                sevaTTS.speak("Battery percentage is " + batteryPercentage + " percent", TextToSpeech.QUEUE_FLUSH, null, "BATTERY_PERCENTAGE");
                return true;
            case KEYCODE_W:
                sevaTTS.speak("You are in the main app", TextToSpeech.QUEUE_FLUSH, null, "APP_NAME");
                return true;
            case KEYCODE_R:
                if (!isInternetAvailable()) {
                    sevaTTS.speak("There is no internet connection", TextToSpeech.QUEUE_ADD, null, "NO_INTERNET");
                } else {
                    sevaTTS.speak("Internet connection is available", TextToSpeech.QUEUE_ADD, null, "INTERNET_AVAILABLE");
                }
                return true;
            case KEYCODE_Y:
                launchApp("Find my Device");
                return true;
            case KEYCODE_L:
                    sevaTTS.speak("Locking the device", TextToSpeech.QUEUE_FLUSH, null, "LOCK_DEVICE");
                    if (devicePolicyManager.isAdminActive(adminComponent)) {
                        devicePolicyManager.lockNow();
                    }
                    return true;
            case KEYCODE_A:
                sevaTTS.speak("Disabling Touchpad", TextToSpeech.QUEUE_FLUSH, null, "DISABLE_TOUCHPAD");
                setDPADKeyEnabled(true);
                return true;
            case KEYCODE_Q:
                sevaTTS.speak("Enabling Touchpad", TextToSpeech.QUEUE_FLUSH, null, "DISABLE_TOUCHPAD");
                setDPADKeyEnabled(false);
                return true;
            case KEYCODE_O:
                launchApp("Navigate");
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sevaTTS.speak("closing seva", TextToSpeech.QUEUE_FLUSH, null, "BACK_HOME");
        shutdownTextToSpeech();
        unregisterReceiver(fallDetectedReceiver);
        SharedPreferences sharedPreferences = getSharedPreferences("MySharedPref", MODE_PRIVATE);
        sharedPreferences.unregisterOnSharedPreferenceChangeListener(preferenceChangeListener);
        if (toneGenerator != null) {
            toneGenerator.release();
        }if (isWakeWordReceiverRegistered) {
            unregisterWakeWordReceiver();
        }
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }
        try {
            unregisterReceiver(connectivityReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }
        try {
            unregisterReceiver(bluetoothReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }
        handler.removeCallbacks(updateTimeRunnable);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS && allPermissionsGranted()) {
            setupTextToSpeech();
        } else {
            finish();
        }
    }

    private void setupTextToSpeech() {
        sevaTTS = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.ERROR) {
                sevaTTS.setLanguage(Locale.forLanguageTag(ttsLanguage));
                sevaTTS.setSpeechRate(speechSpeed);
                sevaTTS.speak("Welcome to SEVA app, " + userName, TextToSpeech.QUEUE_FLUSH, null, "WELCOME_MSG");
            } else {
                Log.d("Vuzix App", "Text to speech initialization failed");
            }
        });
    }

    private void shutdownTextToSpeech() {
        if (sevaTTS != null) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            sevaTTS.shutdown();
        }
    }

    private void initializeAppInfos() {
        for (String appName : getAppNames()) {
            int iconResId = getIconResource(appName);
            Drawable icon = ContextCompat.getDrawable(this, iconResId);
            appInfos.add(new AppInfo(appName, icon));
        }
    }

//    private void setupGridView() {
//        GridView gridView = binding.gridView;
//        AppAdapter appAdapter = new AppAdapter(this, appInfos);
//        gridView.setAdapter(appAdapter);
//        gridView.setOnItemClickListener(this::onGridViewClicked);
//    }

    private void setupGridView() {
        GridView gridView = binding.gridView;
        AppAdapter appAdapter = new AppAdapter(this, appInfos);
        gridView.setAdapter(appAdapter);

        gridView.setOnItemClickListener(this::onGridViewClicked);

        gridView.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                AppInfo appInfo = appInfos.get(position);
                if (appInfo != null) {
                    Log.d("ItemSelection", "Selected app: " + appInfo.getName());
                    // Cancel any previous speaking
                    if (sevaTTS.isSpeaking()) {
                        sevaTTS.stop();
                    }
                    // Speak the new app name
                    sevaTTS.speak(appInfo.getName(), TextToSpeech.QUEUE_FLUSH, null, "APP_SELECTION");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });

        // Ensure the first item is selected initially
        gridView.setSelection(0);
    }

    private void setupSpeechClient() {
        try {
            vuzixSpeechClient = new VuzixSpeechClient(this);
            vuzixSpeechClient.insertKeycodePhrase("describe scene", KEYCODE_B);
            //vuzixSpeechClient.insertKeycodePhrase("open scene", KEYCODE_B);
            //vuzixSpeechClient.insertKeycodePhrase("Scene Recognition", KEYCODE_B);
            vuzixSpeechClient.insertKeycodePhrase("read text", KEYCODE_C);
            vuzixSpeechClient.insertKeycodePhrase("Read For Me", KEYCODE_C);
            vuzixSpeechClient.insertKeycodePhrase("recognize face", KEYCODE_D);
            //vuzixSpeechClient.insertKeycodePhrase("Face Recognition", KEYCODE_D);
            //vuzixSpeechClient.insertKeycodePhrase("Identify Face", KEYCODE_D);
            //vuzixSpeechClient.insertKeycodePhrase("Detect Face", KEYCODE_D);
            vuzixSpeechClient.insertKeycodePhrase("detect currency", KEYCODE_E);
            vuzixSpeechClient.insertKeycodePhrase("Count It", KEYCODE_E);
            vuzixSpeechClient.insertKeycodePhrase("Count For Me", KEYCODE_E);
            vuzixSpeechClient.insertKeycodePhrase("Identify objects", KEYCODE_F);
            vuzixSpeechClient.insertKeycodePhrase("Identify object", KEYCODE_F);
            //vuzixSpeechClient.insertKeycodePhrase("detect objects", KEYCODE_F);
            //vuzixSpeechClient.insertKeycodePhrase("Object Detection", KEYCODE_F);
            //vuzixSpeechClient.insertKeycodePhrase("describe Object", KEYCODE_F);
            vuzixSpeechClient.insertKeycodePhrase("find distance", KEYCODE_F);
            vuzixSpeechClient.insertKeycodePhrase("Talk To Me", KEYCODE_G);
            vuzixSpeechClient.insertKeycodePhrase("Talk to me", KEYCODE_G);
            vuzixSpeechClient.insertKeycodePhrase("Translate For Me", KEYCODE_J);
            vuzixSpeechClient.insertKeycodePhrase("Translate", KEYCODE_J);
            vuzixSpeechClient.insertKeycodePhrase("Pause", KeyEvent.KEYCODE_UNKNOWN);
            vuzixSpeechClient.insertKeycodePhrase("Express", KeyEvent.KEYCODE_UNKNOWN);
            vuzixSpeechClient.insertKeycodePhrase("repeat", KEYCODE_H);
            vuzixSpeechClient.insertKeycodePhrase("say again", KEYCODE_H);
            vuzixSpeechClient.deletePhrase("Okay");
            vuzixSpeechClient.deletePhrase("Open");
            vuzixSpeechClient.deletePhrase("Close");
            vuzixSpeechClient.deletePhrase("Hello Vuzix");
            vuzixSpeechClient.deletePhrase("Hello Blade");
            vuzixSpeechClient.insertKeycodePhrase("stop", KEYCODE_I);
            vuzixSpeechClient.insertWakeWordPhrase("hello seva");
            vuzixSpeechClient.insertWakeWordPhrase("Hello Seva");
            vuzixSpeechClient.insertKeycodePhrase("Configuration", KEYCODE_V);
            vuzixSpeechClient.insertKeycodePhrase("Open Configuration", KEYCODE_V);
            vuzixSpeechClient.insertKeycodePhrase("Call My Guide", KEYCODE_X);
            vuzixSpeechClient.insertKeycodePhrase("Guide me", KEYCODE_X);
            vuzixSpeechClient.insertKeycodePhrase("SOS", KEYCODE_S);
            vuzixSpeechClient.insertKeycodePhrase("Help", KEYCODE_S);
            vuzixSpeechClient.insertKeycodePhrase("Emergency", KEYCODE_S);
            vuzixSpeechClient.insertKeycodePhrase("System Settings", KEYCODE_K);
            vuzixSpeechClient.insertKeycodePhrase("Settings", KEYCODE_T);
            vuzixSpeechClient.insertKeycodePhrase("Open Settings", KEYCODE_T);
            vuzixSpeechClient.insertKeycodePhrase("I am fine", KEYCODE_M);
            vuzixSpeechClient.insertKeycodePhrase("I am okay", KEYCODE_M);
            vuzixSpeechClient.insertKeycodePhrase("I am good", KEYCODE_M);
            vuzixSpeechClient.insertKeycodePhrase("Battery", KEYCODE_N);
            vuzixSpeechClient.insertKeycodePhrase("Battery Status", KEYCODE_N);
            vuzixSpeechClient.insertKeycodePhrase("Where am I", KEYCODE_W);
            vuzixSpeechClient.insertKeycodePhrase("Wifi", KEYCODE_R);
            vuzixSpeechClient.insertKeycodePhrase("Wifi Status", KEYCODE_R);
            vuzixSpeechClient.insertKeycodePhrase("Internet", KEYCODE_R);
            vuzixSpeechClient.insertKeycodePhrase("Internet Status", KEYCODE_R);
            vuzixSpeechClient.insertKeycodePhrase("Find my Device", KEYCODE_Y);
            vuzixSpeechClient.insertKeycodePhrase("Where is my Device", KEYCODE_Y);
            vuzixSpeechClient.insertKeycodePhrase("Sleep", KEYCODE_L);
            vuzixSpeechClient.insertKeycodePhrase("Disable Touchpad", KEYCODE_A);
            vuzixSpeechClient.insertKeycodePhrase("Enable Touchpad", KEYCODE_Q);
            vuzixSpeechClient.insertKeycodePhrase("Navigate", KEYCODE_O);
            vuzixSpeechClient.insertKeycodePhrase("Magnifier", KEYCODE_P);
            vuzixSpeechClient.insertKeycodePhrase("Music Player", KEYCODE_Z);
            vuzixSpeechClient.insertKeycodePhrase("Play My Music", KEYCODE_Z);
            //vuzixSpeechClient.insertKeycodePhrase("Open Navigate", KEYCODE_O);
            //vuzixSpeechClient.insertKeycodePhrase("Open Navigation", KEYCODE_O);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupBroadcastReceiver() {
        fallDetectedReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent != null) {
                    String action = intent.getAction();
                    if (FALL_DETECTED_ACTION.equals(action)) {
                        handleFallDetected();
                    } else if (FALL_RESET_ACTION.equals(action)) {
                        handleFallReset();
                    } else if ("com.example.fall.IM_FINE".equals(action)) {
                        imFineButton.performClick();
                    }
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(FALL_DETECTED_ACTION);
        filter.addAction(FALL_RESET_ACTION);
        filter.addAction("com.example.fall.IM_FINE");
        registerReceiver(fallDetectedReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    }

    private void checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, REQUEST_CODE);
        }
    }

    private void handleFallDetected() {
        Log.d("MainActivity", "FALL_DETECTED_ACTION received");
        imFineButton.setVisibility(View.VISIBLE);
    }

    private void handleFallReset() {
        Log.d("MainActivity", "FALL_RESET_ACTION received");
        imFineButton.setVisibility(View.GONE);
    }

    private void handleIntent(Intent intent) {
        if (intent != null) {
            String action = intent.getAction();
            if (FALL_DETECTED_ACTION.equals(action)) {
                handleFallDetected();
            } else if (FALL_RESET_ACTION.equals(action)) {
                handleFallReset();
            }
        }
    }

    private void loadDataFromSettingsFile() {
        try {
            File file = new File(getFilesDir(), "settings.json");
            InputStream inputStream = Files.newInputStream(file.toPath());
            if (inputStream != null) {
                int size = inputStream.available();
                byte[] buffer = new byte[size];
                inputStream.read(buffer);
                inputStream.close();
                String json = new String(buffer, StandardCharsets.UTF_8);
                JSONObject jsonObject = new JSONObject(json);
                userName = jsonObject.optString("name", "Vuzix User");
                speechSpeed = Float.parseFloat(jsonObject.optString("speedOfTTS", "1.0"));
                phone1 = jsonObject.optString("phoneNumber1", "12345678900");
                phone2 = jsonObject.optString("phoneNumber2", "12345678900");
                ttsLanguage = getLanguageCode(jsonObject.optString("languageOfTTS", "English"));
                Log.d("Vuzix App", "User Name: " + userName);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    private void handleSOS() {
        if (phone1 == null || phone1.isEmpty() || phone2 == null || phone2.isEmpty() || phone1.equals("1234567890") || phone2.equals("1234567890") || phone1.equals("+1-") || phone2.equals("+1-")) {
            sevaTTS.speak("Phone numbers are not set in the configurations. Please set the phone numbers.", TextToSpeech.QUEUE_FLUSH, null, "NO_PHONE_NUMBERS");
            startActivity(new Intent(this, SettingsActivity.class));
        } else {
            sevaTTS.speak("ok " + userName + " Initiating SOS", TextToSpeech.QUEUE_FLUSH, null, "STARTING_APP");
           startActivity(new Intent(this, SOS.class));
        }
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private boolean isInternetAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }

    private void startFallDetectionService() {
        Intent intent = new Intent(this, FallDetectionService.class);
        ContextCompat.startForegroundService(this, intent);
    }

    private int getBatteryPercentage(Context context) {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, ifilter);

        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);

        float batteryPct = level / (float) scale;
        return (int) (batteryPct * 100);
    }

    private void launchApp(String appName) {
        sevaTTS.speak("ok " + userName + " Opening " + appName, TextToSpeech.QUEUE_FLUSH, null, "STARTING_APP");
        Intent launchIntent = new Intent();

        switch (appName) {
            case "Describe Scene":
                launchIntent.setComponent(new ComponentName("com.example.scenerecognition", "com.example.scenerecognition.MainActivity"));
                break;
            case "Read For Me":
                launchIntent.setComponent(new ComponentName("com.example.textreader", "com.example.textreader.MainActivity"));
                break;
            case "Recognize Face":
                launchIntent.setComponent(new ComponentName("org.tensorflow.lite.examples.facerecognition", "org.tensorflow.lite.examples.facerecognition.tracking.LoginActivity"));
                break;
            case "Count For Me":
                launchIntent.setComponent(new ComponentName("com.example.currency", "com.example.currency.MainActivity"));
                break;
            case "Identify Object":
                launchIntent.setComponent(new ComponentName("com.purview.objectdetection", "com.purview.objectdetection.MainActivity"));
                break;
            case "Talk To Me":
                launchIntent.setComponent(new ComponentName("com.example.chatgpt", "com.example.chatgpt.MainActivity"));
                break;
            case "Translate For Me":
                launchIntent.setComponent(new ComponentName("com.example.translator","com.example.translator.MainActivity"));
                break;
            case "Call My Guide":
                launchIntent.setComponent(new ComponentName("com.example.veye", "com.example.veye.SplashActivity"));
                break;
            case "SOS":
                sevaTTS.speak("Initiating SOS", TextToSpeech.QUEUE_FLUSH, null, "STARTING_APP");
                handleSOS();
                return;
            case "Fall Detection":
                if (phone1 == null || phone1.isEmpty() || phone2 == null || phone2.isEmpty() || phone1.equals("1234567890") || phone2.equals("1234567890") || phone1.equals("+1-") || phone2.equals("+1-")) {
                    sevaTTS.speak("Phone numbers are not set in the configurations. Please set the phone numbers.", TextToSpeech.QUEUE_FLUSH, null, "NO_PHONE_NUMBERS");
                    startActivity(new Intent(this, SettingsActivity.class));
                } else {
                    Toast.makeText(MainActivity.this, "Fall Detection is already running", Toast.LENGTH_SHORT).show();
                }
                break;
            case "Find my Device":
                try {
                    launchIntent.setComponent(new ComponentName("com.example.glasses_findmyglasses_v2", "com.example.glasses_findmyglasses_v2.MainActivity"));
                } catch (Exception e) {
                    Log.e("MainActivity", "Failed to start " + appName, e);
                    Toast.makeText(MainActivity.this, "Failed to start " + appName, Toast.LENGTH_SHORT).show();
                    break;
                }
                launchIntent.setComponent(new ComponentName("com.example.glasses_findmyglasses_v2", "com.example.glasses_findmyglasses_v2.EmailInputActivity"));
                break;
            case "Music Player":
                launchIntent.setComponent(new ComponentName("com.example.musicplayer","com.example.musicplayer.MainActivity"));
                break;
            case "Magnifier":
                launchIntent.setComponent(new ComponentName("com.example.magnifying","com.example.magnifying.MainActivity"));
                break;
            case "Settings":
//                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
                showSettingsDialog();
                return;
//            case "Configuration":
//                startActivity(new Intent(this, SettingsActivity.class));
//                return;
            case "Navigate":
                launchIntent.setComponent(new ComponentName("com.example.navigate", "com.example.navigate.MainActivity"));
                break;
            default:
                Toast.makeText(MainActivity.this, "Failed to start " + appName, Toast.LENGTH_SHORT).show();
                return;
        }

        try {
            startActivity(launchIntent);
        } catch (Exception e) {
            Log.e("MainActivity", "Failed to start " + appName, e);
            Toast.makeText(MainActivity.this, "Failed to start " + appName, Toast.LENGTH_SHORT).show();
        }
    }

    private void showSettingsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select an option");

        String[] options = {"System Settings", "Configuration"};
        int[] icons = {R.drawable.icon_settings, R.drawable.icon_settings}; // Replace with your actual icons

        DialogListAdapter adapter = new DialogListAdapter(this, options, icons);
        builder.setAdapter(adapter, (dialog, which) -> {
            switch (which) {
                case 0:
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                    break;
                case 1:
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                    break;
            }
        });

        AlertDialog dialog = builder.create();
        dialog.show();
    }
    private void onGridViewClicked(AdapterView<?> parent, View view, int position, long id) {
        AppInfo appInfo = (AppInfo) parent.getItemAtPosition(position);
        launchApp(appInfo.getName());
    }

    private int getIconResource(String appName) {
        switch (appName) {
            case "Describe Scene":
                return R.drawable.icon_scene;
            case "Read For Me":
                return R.drawable.icon_text;
            case "Recognize Face":
                return R.drawable.icon_frecog;
            case "Magnifier":
                return R.drawable.icon_magnifier;
            case "Identify Object":
                return R.drawable.icon_object;
            case "Talk To Me":
                return R.drawable.icon_assist;
            case "Music Player":
                return R.drawable.icon_music;
            case "Call My Guide":
                return R.drawable.icon_callguide;
            case "SOS":
                return R.drawable.icon_sos;
            case "Fall Detection":
                return R.drawable.icon_face;
            case "Find my Device":
                return R.drawable.icon_findmydevice_nobg;
            case "Count For Me":
                return R.drawable.icon_currency;
            case "Translate For Me":
                return R.drawable.icon_translate;
            case "Settings":
                return R.drawable.icon_settings;
            case "Navigate":
                return R.drawable.icon_find;
            default:
                return R.drawable.seva_logo;
        }
    }

    private String getLanguageCode(String language) {
        switch (language) {
            case "English":
                return "en-US";
            case "French":
                return "fr-FR";
            case "Spanish":
                return "ES";
            case "German":
                return "DE";
            case "Italian":
                return "IT";
            case "Japanese":
                return "JP";
            case "Korean":
                return "KO";
            case "Chinese":
                return "ZH";
            default:
                return "en-US";
        }
    }

    private List<String> getAppNames() {
        return Arrays.asList("Describe Scene", "Identify Object","Recognize Face","Navigate","Magnifier","Read For Me","Talk To Me","Music Player", "Call My Guide", "SOS", "Fall Detection", "Find my Device", "Count For Me", "Translate For Me", "Settings");
    }

    private static class AppInfo {
        private final String name;
        private final Drawable icon;

        AppInfo(String name, Drawable icon) {
            this.name = name;
            this.icon = icon;
        }

        String getName() {
            return name;
        }

        Drawable getIcon() {
            return icon;
        }
    }

    private static class AppAdapter extends BaseAdapter {
        private final Context context;
        private final List<AppInfo> appInfos;

        AppAdapter(Context context, List<AppInfo> appInfos) {
            this.context = context;
            this.appInfos = appInfos;
        }

        @Override
        public int getCount() {
            return appInfos.size();
        }

        @Override
        public Object getItem(int position) {
            return appInfos.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(R.layout.grid_item, parent, false);
            }
            ImageView icon = convertView.findViewById(R.id.app_icon);
            TextView name = convertView.findViewById(R.id.app_name);

            AppInfo appInfo = appInfos.get(position);
            icon.setImageDrawable(appInfo.getIcon());
            name.setText(appInfo.getName());

            return convertView;
        }
    }
}

class DialogListAdapter extends ArrayAdapter<String> {
    private int[] icons;

    public DialogListAdapter(Context context, String[] options, int[] icons) {
        super(context, R.layout.dialog_item, options);
        this.icons = icons;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_item, parent, false);
        }

        ImageView icon = convertView.findViewById(R.id.icon);
        TextView text = convertView.findViewById(R.id.text);

        icon.setImageResource(icons[position]);
        text.setText(getItem(position));

        return convertView;
    }
}
