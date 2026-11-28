package com.example.automotiveapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;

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

public class LocateCar extends AppCompatActivity {

    private static final String TAG = "LocateCarMQTT";
    private static final String BROKER_HOST = "broker.hivemq.com";
    private static final int BROKER_PORT = 1883;
    private static final String CMD_TOPIC = "car/locate/cmd";

    private ImageView backArrow16;
    private Button locateButton;

    private boolean isMqttConnected = false;
    private Mqtt5BlockingClient mqttClient;
    private final ExecutorService mqttExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_locate_car);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        backArrow16 = findViewById(R.id.backArrow16);
        locateButton = findViewById(R.id.button);

        locateButton.setEnabled(false);

        connectMqtt();

        backArrow16.setOnClickListener(v -> {
            Intent intent = new Intent(LocateCar.this, MenuTab.class);
            startActivity(intent);
            finish();
        });

        locateButton.setOnClickListener(v -> {
            if (!isMqttConnected || mqttClient == null) {
                Log.d(TAG, "Locate pressed but MQTT not connected");
                return;
            }

            publishLocateCommand();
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
                        .identifier("locatecar-" + UUID.randomUUID())
                        .serverHost(ipv4Host)
                        .serverPort(BROKER_PORT)
                        .buildBlocking();

                Log.d(TAG, "Connecting to broker...");
                mqttClient.connect();

                isMqttConnected = true;
                Log.d(TAG, "Connected to broker");

                runOnUiThread(() -> locateButton.setEnabled(true));

            } catch (Exception e) {
                isMqttConnected = false;
                Log.e(TAG, "MQTT connection failed", e);
            }
        });
    }

    private void publishLocateCommand() {
        mqttExecutor.execute(() -> {
            try {
                mqttClient.publishWith()
                        .topic(CMD_TOPIC)
                        .payload("LOCATE".getBytes(StandardCharsets.UTF_8))
                        .send();

                Log.d(TAG, "Published LOCATE to " + CMD_TOPIC);

            } catch (Exception e) {
                Log.e(TAG, "Publish failed", e);
            }
        });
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