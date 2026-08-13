package com.example.vuzixapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.os.CountDownTimer;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.vuzix.sdk.speechrecognitionservice.VuzixSpeechClient;

import org.json.JSONObject;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SOS extends AppCompatActivity {
    private TextToSpeech tts;
    private MediaPlayer mediaPlayer;
    private String userName;
    private String phone1;
    private String phone2;
    private Button buttonOk;
    private CountDownTimer countDownTimer;
    private boolean isTimerRunning = false;
    private boolean isTimerCompleted = false;
    private boolean callsInitiated = false;
    private FusedLocationProviderClient fusedLocationClient;
    private static final int REQUEST_LOCATION_PERMISSION = 1;
    private VuzixSpeechClient vuzixSpeechClient;
    private TextView datetimeText;
    private TextView batteryStatus;
    private ImageView wifiSymbol;

    private ImageView microphoneImage;
    private ImageView bt;
    private ImageView batteryImage;
    boolean isWakeWordReceiverRegistered;
    private final Handler handler = new Handler();
    private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
    ToneGenerator toneGenerator;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sos);
        toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 100);


        buttonOk = findViewById(R.id.button_ok);
        buttonOk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (callsInitiated) {
                    tts.speak("Disconnecting calls", TextToSpeech.QUEUE_FLUSH, null, "DISCONNECT");
                    Python py = Python.getInstance();
                    PyObject pyf = py.getModule("soscall");

                    // Print active calls for debugging
                    pyf.callAttr("print_active_calls");

                    // Call emergency_stop() function
                    pyf.callAttr("emergency_stop", phone1, phone2, "I'm ok and not in an emergency. Thanks for your response.-"+userName);

                    // Print active calls again to confirm disconnection
                    pyf.callAttr("print_active_calls");

                    tts.speak("Exiting the app, as I am fine.", TextToSpeech.QUEUE_FLUSH, null, "EXIT");
                    callsInitiated = false;
                    handler.postDelayed(() -> {
                        finish();
                        // Uncomment below if you need an immediate app exit, not recommended for typical use
                        // android.os.Process.killProcess(android.os.Process.myPid());
                    }, 2000);
                    //finish();
                } else if (isTimerRunning) {
                    resetTimer();
                    tts.speak("Exiting the application as I'm ok.", TextToSpeech.QUEUE_FLUSH, null, "EXIT");
                    handler.postDelayed(() -> {
                        finish();
                        // Uncomment below if you need an immediate app exit, not recommended for typical use
                        // android.os.Process.killProcess(android.os.Process.myPid());
                    }, 2000);
                    //finish();
                }
            }
        });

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
        startCountdownTimer();
        loadDataFromSettingsFile();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = this.registerReceiver(null, ifilter);
        int status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
        //check bluetooth status
        BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter != null) {
            if (bluetoothAdapter.isEnabled()) {
                bt.setImageResource(R.drawable.icon_bt);
            } else {
                bt.setImageResource(R.drawable.icon_btoff);
            }
        }
        if (isCharging) {
            batteryImage.setImageResource(getBatteryChargeResource());
        }
        else {
            batteryImage.setImageResource(getBatteryImageResource());
        }
        try {
            vuzixSpeechClient = new VuzixSpeechClient(this);
            vuzixSpeechClient.insertWakeWordPhrase("hello seva");
            vuzixSpeechClient.insertWakeWordPhrase("Hello Seva");
            vuzixSpeechClient.deletePhrase("Okay");
            vuzixSpeechClient.deletePhrase("Hello Vuzix");
            vuzixSpeechClient.deletePhrase("Hello Blade");
            vuzixSpeechClient.deletePhrase("Close");
            vuzixSpeechClient.insertKeycodePhrase("Pause", KeyEvent.KEYCODE_UNKNOWN);
            vuzixSpeechClient.deletePhrase("Hello Blade");
            vuzixSpeechClient.insertKeycodePhrase("I am ok", KeyEvent.KEYCODE_A);
            vuzixSpeechClient.insertKeycodePhrase("I am fine", KeyEvent.KEYCODE_A);
            vuzixSpeechClient.insertKeycodePhrase("Where am I", KeyEvent.KEYCODE_W);
            vuzixSpeechClient.insertKeycodePhrase("battery status", KeyEvent.KEYCODE_P);
            vuzixSpeechClient.insertKeycodePhrase("battery", KeyEvent.KEYCODE_P);
            vuzixSpeechClient.insertKeycodePhrase("battery percentage", KeyEvent.KEYCODE_P);
            vuzixSpeechClient.insertKeycodePhrase("wifi status", KeyEvent.KEYCODE_Q);
            vuzixSpeechClient.insertKeycodePhrase("wifi", KeyEvent.KEYCODE_Q);

        }
        catch (Exception e) {
            e.printStackTrace();
        }
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status != TextToSpeech.ERROR) {
                    tts.setLanguage(Locale.US);
                }
            }
        });
        registerWakeWordReceiver();

    }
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
                    tts.speak("The device is charging", TextToSpeech.QUEUE_FLUSH, null, "CHARGING_STATUS");
                    batteryImage.setImageResource(getBatteryChargeResource());
                }
                if(action.equals(Intent.ACTION_POWER_DISCONNECTED)){
                    tts.speak("The charging has stopped", TextToSpeech.QUEUE_FLUSH, null, "CHARGING_STATUS");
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
    private final Runnable updateTimeRunnable = new Runnable() {
        @Override
        public void run() {
            datetimeText.setText(sdf.format(new Date()));
            handler.postDelayed(this, 1000); // Update every minute
        }
    };

    protected void handleBatteryStatus() {
        BatteryManager batteryManager = (BatteryManager) getSystemService(BATTERY_SERVICE);
        int batteryLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        tts.speak("Battery level is " + batteryLevel + " percent", TextToSpeech.QUEUE_FLUSH, null, "BATTERY_STATUS");
    }

    protected void handleWifiStatus() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = cm.getNetworkInfo(ConnectivityManager.TYPE_WIFI);

        if (networkInfo != null && networkInfo.isConnected()) {
            tts.speak("WiFi is connected", TextToSpeech.QUEUE_FLUSH, null, "WIFI_STATUS");
        } else {
            tts.speak("WiFi is not connected", TextToSpeech.QUEUE_FLUSH, null, "WIFI_STATUS");
        }
    }


    @SuppressLint("MissingPermission")
    private void getLastLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION_PERMISSION);
        } else {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    double latitude = location.getLatitude();
                    double longitude = location.getLongitude();
                    makeEmergencyCalls(latitude, longitude);
                } else {
                    // Unable to get location, send a message
                    Python py = Python.getInstance();
                    PyObject pyf = py.getModule("soscall");
                    String locationMessage = "Unable to fetch location from GPS, I'm in an emergency. Please help me.-"+userName;
                    pyf.callAttr("emergency_action", phone1, phone2, locationMessage);
                    Toast.makeText(this, "Unable to get location", Toast.LENGTH_SHORT).show();
                    callsInitiated=true;
                }
            });
        }
    }

    private void makeEmergencyCalls(double latitude, double longitude) {
        if (isTimerCompleted) {
            Python py = Python.getInstance();
            PyObject pyf = py.getModule("soscall");

            // Thread for making calls and sending messages
            new Thread(new Runnable() {
                @Override
                public void run() {
                    String locationMessage = "Emergency! I am at: https://maps.google.com/?q=" + latitude + "," + longitude + ". Please help me."+userName;
                    pyf.callAttr("emergency_action", phone1, phone2, locationMessage);
                }
            }).start();

            callsInitiated = true;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(SOS.this, "Emergency calls and messages initiated", Toast.LENGTH_LONG).show();
                }
            });
        }
    }
    private void resetTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            startCountdownTimer();
        }
    }

    private void completeTimer() {
        isTimerRunning = false;
        isTimerCompleted = true;
        getLastLocation();
    }
    private void loadDataFromSettingsFile() {
        try {
            String filename = "settings.json";
            FileInputStream inputStream = openFileInput(filename);
            int size = inputStream.available();
            byte[] buffer = new byte[size];
            inputStream.read(buffer);
            inputStream.close();
            String json = new String(buffer, StandardCharsets.UTF_8);

            JSONObject jsonObject = new JSONObject(json);
            userName = jsonObject.optString("name", "Vuzix User");
            phone1 = jsonObject.optString("phoneNumber1", "1234567890");
            phone2 = jsonObject.optString("phoneNumber2", "1234567890");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startCountdownTimer() {
        isTimerRunning = true;
        Context applicationContext = getApplicationContext();
        try{
            VuzixSpeechClient.TriggerVoiceAudio(applicationContext, true);
        }catch (Exception e){
            e.printStackTrace();
        }
        toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 50);


        int beepDuration = 500;
        long interval = 1000L;


        countDownTimer = new CountDownTimer(6000, interval) {
            @Override
            public void onTick(long millisUntilFinished) {
                // Timer is running
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, beepDuration);
            }

            @Override
            public void onFinish() {
                isTimerRunning = false;
                isTimerCompleted = true;
                toneGenerator.release();
                /*if (mediaPlayer != null) {
                    mediaPlayer.release();
                    mediaPlayer = null;
                }*/
                getLastLocation();
            }
        }.start();

//        mediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
//            @Override
//            public void onCompletion(MediaPlayer mp) {
//                if (mediaPlayer != null) {
//                    mediaPlayer.release();
//                    mediaPlayer = null;
//                }
//            }
//        });
    }
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_A:
                buttonOk.performClick();
                tts.speak("I'm Okay", TextToSpeech.QUEUE_FLUSH, null, "I'm Okay");
                break;

            case KeyEvent.KEYCODE_W:
                tts.speak("You are in SOS", TextToSpeech.QUEUE_FLUSH, null, "Find my Device");
                break;
            case KeyEvent.KEYCODE_P:

                handleBatteryStatus();
                return true;
            case KeyEvent.KEYCODE_Q:
                handleWifiStatus();
                return true;

            default:
                return super.onKeyDown(keyCode, event);
        }
        return true;
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
//        if (mediaPlayer != null) {
//            mediaPlayer.release();
//            mediaPlayer = null;
//        }
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        unregisterWakeWordReceiver();
        handler.removeCallbacks(updateTimeRunnable);
        unregisterReceiver(batteryReceiver);
        unregisterReceiver(connectivityReceiver);
        unregisterReceiver(bluetoothReceiver);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }

}