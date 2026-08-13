package com.example.vuzixapp

import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.hardware.*
import android.media.*
import android.os.*
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.chaquo.python.Python
import com.vuzix.sdk.speechrecognitionservice.VuzixSpeechClient
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import kotlin.math.pow
import kotlin.math.sqrt


class FallDetectionService : Service(), SensorEventListener {

    private lateinit var phone2: String
    private lateinit var phone1: String
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null
    private var magnetometer: Sensor? = null

    private val FALL_ACCELERATION_THRESHOLD_Z = 100//18.0
    private val FALL_ANGULAR_VELOCITY_THRESHOLD = 100//5.0
    private val FALL_ORIENTATION_CHANGE_THRESHOLD = 100//25.0
    private val FALL_IMMOBILITY_THRESHOLD = 1.5

    private var isFallDetectionEnabled = true
    private var accelerometerData: FloatArray = FloatArray(3)
    private var gyroscopeData: FloatArray = FloatArray(3)
    private var magnetometerData: FloatArray = FloatArray(3)

    private lateinit var handler: Handler
    private var beepCountDownTimer: CountDownTimer? = null

    private lateinit var prefs: SharedPreferences
    private var emergencyContacts: Array<String> = emptyArray()

    private val fallResolvedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == MainActivity.FALL_RESOLVED_ACTION) {
                onImFineButtonClick()
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate() {
        super.onCreate()
        loadDataFromSettingsFile()
        handler = Handler(Looper.getMainLooper())
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        registerSensorListeners()


        startForegroundService()
        registerReceiver(fallResolvedReceiver, IntentFilter(MainActivity.FALL_RESOLVED_ACTION),
            RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterSensorListeners()
        handler.removeCallbacksAndMessages(null)
        beepCountDownTimer?.cancel()
        unregisterReceiver(fallResolvedReceiver)
    }

    private fun registerSensorListeners() {
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_NORMAL)
        sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun unregisterSensorListeners() {
        sensorManager.unregisterListener(this)
    }



    private fun startForegroundService() {
        val channelId = "FallDetectionServiceChannel"
        val channelName = "Fall Detection Service"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_DEFAULT)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Fall Detection Service")
            .setContentText("Monitoring for falls...")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()

        startForeground(1, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> accelerometerData = event.values.clone()
            Sensor.TYPE_GYROSCOPE -> gyroscopeData = event.values.clone()
            Sensor.TYPE_MAGNETIC_FIELD -> magnetometerData = event.values.clone()
        }

        if (isFallDetectionEnabled && detectFall()) {
            triggerFallDetection()
        }
    }

    private fun calculateMagnitude(values: FloatArray): Double {
        return sqrt(
            values[0].toDouble().pow(2.0) + values[1].toDouble().pow(2.0) + values[2].toDouble()
                .pow(2.0)
        )
    }

    private fun detectFall(): Boolean {
        val accelerationZ = accelerometerData[2]
        val angularVelocityMagnitude = calculateMagnitude(gyroscopeData)
        val orientationChangeMagnitude = calculateMagnitude(magnetometerData)

        if (accelerationZ < FALL_ACCELERATION_THRESHOLD_Z &&
            angularVelocityMagnitude > FALL_ANGULAR_VELOCITY_THRESHOLD &&
            orientationChangeMagnitude > FALL_ORIENTATION_CHANGE_THRESHOLD
        ) {
            return true
        }
        return false
    }

    private fun triggerFallDetection() {
        isFallDetectionEnabled = false
        //sendBroadcast(Intent(MainActivity.FALL_DETECTED_ACTION))
        val fallDetectedIntent = Intent(MainActivity.FALL_DETECTED_ACTION).apply {
            setPackage(packageName)
        }
        sendBroadcast(fallDetectedIntent)
        launchMainActivity(MainActivity.FALL_DETECTED_ACTION)
        VuzixSpeechClient.TriggerVoiceAudio(applicationContext, true);
        val toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        val beepDuration = 500
        val interval = 1000L
        beepCountDownTimer = object : CountDownTimer(10000, interval) {
            override fun onTick(millisUntilFinished: Long) {
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, beepDuration)
            }

            override fun onFinish() {
                toneGenerator.release()
                makeEmergencyCall()
                handler.postDelayed({
                    if (!isFallDetectionEnabled) {
                        resetFallDetection()
                    }
                }, 5000)
            }
        }
        beepCountDownTimer?.start()
    }

    private fun launchMainActivity(action: String) {
        val mainActivityIntent = Intent(this, MainActivity::class.java).apply {
            this.action = action
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            mainActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            pendingIntent.send()
        } catch (e: PendingIntent.CanceledException) {
            Log.e("FallDetectionService", "PendingIntent was canceled: ${e.message}")
        }
    }

    private fun makeEmergencyCall() {
        if (phone1.isEmpty() || phone2.isEmpty() || phone1 == "1234567890" || phone2 == "1234567890" || phone1 == "+1-" || phone2 == "+1-") {
            Toast.makeText(this, "Please set emergency contacts in the settings", Toast.LENGTH_SHORT).show()
            //startActivity(Intent(this, SettingsActivity::class.java))
        } else {
            val py = Python.getInstance()
            val pyf = py.getModule("soscall")
            pyf.callAttr("call", phone1, phone2)
        }
    }

    private fun onImFineButtonClick() {
        cancelEmergencyCall()
        resetFallDetection()
    }

    private fun resetFallDetection() {
        Log.d("FallDetectionService", "Resetting fall detection after emergency call")
        Toast.makeText(this, "Emergency call resolved", Toast.LENGTH_SHORT).show()
        isFallDetectionEnabled = true
    }

    private fun cancelEmergencyCall() {
        beepCountDownTimer?.cancel()
    }

    private fun loadDataFromSettingsFile() {
        try {
            val filename = "settings.json"
            val inputStream = openFileInput(filename)
            val size = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            val json = String(buffer, StandardCharsets.UTF_8)
            val jsonObject = JSONObject(json)
            phone1 = jsonObject.optString("phoneNumber1", "1234567890")

            phone2 = jsonObject.optString("phoneNumber2", "1234567890")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
