package com.example.automotiveapp;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.hivemq.client.mqtt.MqttClient;
import com.hivemq.client.mqtt.mqtt5.Mqtt5BlockingClient;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ParkAssist extends AppCompatActivity {

    private static final String TAG = "ParkAssistMQTT";
    private static final String BROKER_HOST = "broker.hivemq.com";
    private static final int BROKER_PORT = 1883;
    private static final String STATUS_TOPIC = "parking/phase";

    private ImageView p1, p2, p3, p4;

    private boolean isMqttConnected = false;
    private Mqtt5BlockingClient mqttClient;
    private final ExecutorService mqttExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_park_assist);

        p1 = findViewById(R.id.p1);
        p2 = findViewById(R.id.p2);
        p3 = findViewById(R.id.p3);
        p4 = findViewById(R.id.p4);

        setParkUi("P1");   // idle default
        connectMqtt();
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

                Log.d(TAG, "Using IPv4 broker address: " + ipv4Host);

                mqttClient = MqttClient.builder()
                        .useMqttVersion5()
                        .identifier("parkassist-" + UUID.randomUUID())
                        .serverHost(ipv4Host)
                        .serverPort(BROKER_PORT)
                        .buildBlocking();

                Log.d(TAG, "Connecting to broker...");
                mqttClient.connect();

                isMqttConnected = true;
                Log.d(TAG, "Connected to broker");

                mqttClient.toAsync().subscribeWith()
                        .topicFilter(STATUS_TOPIC)
                        .callback(publish -> {
                            String payloadText = "";

                            if (publish.getPayload().isPresent()) {
                                ByteBuffer buffer = publish.getPayload().get();
                                byte[] bytes = new byte[buffer.remaining()];
                                buffer.get(bytes);
                                payloadText = new String(bytes, StandardCharsets.UTF_8);
                            }

                            final String rawPayload = payloadText;
                            final String phase = normalizePhase(rawPayload);

                            Log.d(TAG, "Received on " + publish.getTopic() + " -> " + rawPayload);
                            Log.d(TAG, "Normalized phase -> " + phase);

                            runOnUiThread(() -> {
                                setParkUi(phase);
                            });
                        })
                        .send();

                Log.d(TAG, "Subscribed to " + STATUS_TOPIC);

                runOnUiThread(() ->
                        Toast.makeText(ParkAssist.this, "MQTT connected", Toast.LENGTH_SHORT).show()
                );

            } catch (Exception e) {
                isMqttConnected = false;

                Log.e(TAG, "MQTT connection failed", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                ParkAssist.this,
                                "MQTT failed: " + e.getClass().getSimpleName() + " / " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
            }
        });
    }

    private String normalizePhase(String payload) {
        if (payload == null) return "P1";

        String value = payload.trim().toUpperCase();

        switch (value) {
            case "P1":
            case "1":
            case "IDLE":
                return "P1";

            case "P2":
            case "2":
                return "P2";

            case "P3":
            case "3":
                return "P3";

            case "P4":
            case "4":
                return "P4";

            default:
                Log.d(TAG, "Unknown payload, fallback to P1: " + value);
                return "P1";
        }
    }

    private void setParkUi(String phase) {
        p1.setVisibility(View.GONE);
        p2.setVisibility(View.GONE);
        p3.setVisibility(View.GONE);
        p4.setVisibility(View.GONE);

        switch (phase) {
            case "P2":
                p2.setVisibility(View.VISIBLE);
                break;

            case "P3":
                p3.setVisibility(View.VISIBLE);
                break;

            case "P4":
                p4.setVisibility(View.VISIBLE);
                break;

            case "P1":
            default:
                p1.setVisibility(View.VISIBLE);
                break;
        }

        Log.d(TAG, "Displayed phase: " + phase);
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