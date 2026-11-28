package com.example.automotiveapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.hivemq.client.mqtt.MqttClient;
import com.hivemq.client.mqtt.mqtt5.Mqtt5BlockingClient;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FanControl extends AppCompatActivity {

    private static final String TAG = "FanControlMQTT";
    private static final String BROKER_HOST = "broker.hivemq.com";
    private static final int BROKER_PORT = 1883;
    private static final String FAN_TOPIC = "car/fan/speed";

    private ImageView backArrow;
    private SeekBar seekBar;
    private TextView textView2;

    private boolean isMqttConnected = false;
    private Mqtt5BlockingClient mqttClient;
    private final ExecutorService mqttExecutor = Executors.newSingleThreadExecutor();

    private int lastSentSpeed = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_fan_control);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        backArrow = findViewById(R.id.backarrow1);
        seekBar = findViewById(R.id.seekBar);
        textView2 = findViewById(R.id.textView2);

        seekBar.setMax(100);
        seekBar.setProgress(0);
        seekBar.setEnabled(false);
        textView2.setText("Adjust Power of the AC: 0%");

        connectMqtt();

        backArrow.setOnClickListener(v -> {
            Intent intent = new Intent(FanControl.this, MenuTab.class);
            startActivity(intent);
            finish();
        });



        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int mappedSpeed = mapUiToFanSpeed(progress);

                if (progress == 0) {
                    textView2.setText("Adjust Power of the AC: OFF");
                } else {
                    textView2.setText("Adjust Power of the AC: " + progress + "%");
                }

                if (fromUser) {
                    publishFanSpeed(mappedSpeed);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                publishFanSpeed(mapUiToFanSpeed(seekBar.getProgress()));
            }
        });
    }

    private void connectMqtt() {
        mqttExecutor.execute(() -> {
            try {
                Log.d(TAG, "Resolving broker host...");
                InetAddress[] addresses = InetAddress.getAllByName(BROKER_HOST);

                String ipv4Host = null;
                for (InetAddress address : addresses) {
                    Log.d(TAG, "Resolved address: " + address.getHostAddress());
                    if (address instanceof Inet4Address) {
                        ipv4Host = address.getHostAddress();
                        break;
                    }
                }

                if (ipv4Host == null) {
                    throw new Exception("No IPv4 address found for broker");
                }

                mqttClient = MqttClient.builder()
                        .useMqttVersion5()
                        .identifier("fancontrol-" + UUID.randomUUID())
                        .serverHost(ipv4Host)
                        .serverPort(BROKER_PORT)
                        .buildBlocking();

                Log.d(TAG, "Connecting to broker...");
                mqttClient.connect();
                isMqttConnected = true;
                Log.d(TAG, "Connected to broker");

                runOnUiThread(() -> seekBar.setEnabled(true));

            } catch (Exception e) {
                isMqttConnected = false;
                Log.e(TAG, "MQTT connection failed", e);
            }
        });
    }

    private void publishFanSpeed(int speed) {
        if (!isMqttConnected || mqttClient == null) {
            Log.d(TAG, "Publish skipped: MQTT not connected");
            return;
        }

        if (speed == lastSentSpeed) {
            return;
        }

        lastSentSpeed = speed;

        mqttExecutor.execute(() -> {
            try {
                mqttClient.publishWith()
                        .topic(FAN_TOPIC)
                        .payload(String.valueOf(speed).getBytes(StandardCharsets.UTF_8))
                        .send();

                Log.d(TAG, "Published fan speed: " + speed + " to " + FAN_TOPIC);

            } catch (Exception e) {
                Log.e(TAG, "Fan speed publish failed", e);
            }
        });
    }
    private int mapUiToFanSpeed(int uiProgress) {
        if (uiProgress == 0) {
            return 0;   // OFF
        }

        // Map 1..100 from UI to 70..100 for ESP32
        return 70 + Math.round((uiProgress / 100f) * 30f);
    }
    @Override
    protected void onDestroy() {
        mqttExecutor.execute(() -> {
            try {
                if (mqttClient != null && isMqttConnected) {
                    mqttClient.disconnect();
                    Log.d(TAG, "MQTT disconnected");
                }
            } catch (Exception e) {
                Log.e(TAG, "Disconnect failed", e);
            }
        });

        mqttExecutor.shutdown();
        super.onDestroy();
    }
}