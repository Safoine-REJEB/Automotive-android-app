package com.example.automotiveapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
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

public class LockCar extends AppCompatActivity {

    private static final String TAG = "LockCarMQTT";
    private static final String BROKER_HOST = "broker.hivemq.com";
    private static final int BROKER_PORT = 1883;
    private static final String CMD_TOPIC = "car/lock/cmd";
    private static final String STATUS_TOPIC = "car/lock/status";

    ImageView lockon, lockoff, backarrow3;
    Button lockswitch;

    boolean isLocked = true;
    boolean isMqttConnected = false;

    Mqtt5BlockingClient mqttClient;
    final ExecutorService mqttExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock_car);

        lockon = findViewById(R.id.lockon);
        lockoff = findViewById(R.id.lockoff);
        lockswitch = findViewById(R.id.lockswitch);
        backarrow3 = findViewById(R.id.backarrow3);

        setLockUi(true);
        lockswitch.setEnabled(false);

        connectMqtt();

        backarrow3.setOnClickListener(v -> {
            Intent intent = new Intent(LockCar.this, MenuTab.class);
            startActivity(intent);
            finish();
        });

        lockswitch.setOnClickListener(v -> {
            if (!isMqttConnected || mqttClient == null) {
                Toast.makeText(LockCar.this, "MQTT not connected yet", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "Button pressed but MQTT is not connected");
                return;
            }

            String command = isLocked ? "UNLOCK" : "LOCK";
            Log.d(TAG, "Publishing command: " + command);
            Toast.makeText(LockCar.this, "Sending: " + command, Toast.LENGTH_SHORT).show();

            publishCommand(command);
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

                Log.d(TAG, "Using IPv4 broker address: " + ipv4Host);
                Log.d(TAG, "Creating MQTT client...");
                Log.d(TAG, "Host = " + ipv4Host);
                Log.d(TAG, "Port = " + BROKER_PORT);

                mqttClient = MqttClient.builder()
                        .useMqttVersion5()
                        .identifier("android-" + UUID.randomUUID())
                        .serverHost(ipv4Host)
                        .serverPort(BROKER_PORT)
                        .buildBlocking();

                Log.d(TAG, "Connecting to broker...");
                mqttClient.connect();
                Log.d(TAG, "connect() returned successfully");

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

                            final String finalPayloadText = payloadText;
                            Log.d(TAG, "Received on " + publish.getTopic() + " -> " + finalPayloadText);

                            runOnUiThread(() -> {
                                if ("LOCKED".equalsIgnoreCase(finalPayloadText)) {
                                    isLocked = true;
                                    setLockUi(true);
                                    Toast.makeText(LockCar.this, "Car locked", Toast.LENGTH_SHORT).show();
                                } else if ("UNLOCKED".equalsIgnoreCase(finalPayloadText)) {
                                    isLocked = false;
                                    setLockUi(false);
                                    Toast.makeText(LockCar.this, "Car unlocked", Toast.LENGTH_SHORT).show();
                                } else if ("CC3200_ONLINE".equalsIgnoreCase(finalPayloadText)) {
                                    Toast.makeText(LockCar.this, "CC3200 online", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(LockCar.this, "Status: " + finalPayloadText, Toast.LENGTH_SHORT).show();
                                }
                            });
                        })
                        .send();

                Log.d(TAG, "Subscribed to " + STATUS_TOPIC);

                runOnUiThread(() -> {
                    lockswitch.setEnabled(true);
                    Toast.makeText(LockCar.this, "MQTT connected", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                isMqttConnected = false;

                Log.e(TAG, "MQTT connection failed", e);
                Log.e(TAG, "Exception class: " + e.getClass().getName());
                Log.e(TAG, "Exception message: " + e.getMessage());

                runOnUiThread(() ->
                        Toast.makeText(
                                LockCar.this,
                                "MQTT failed: " + e.getClass().getSimpleName() + " / " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
            }
        });
    }

    private void publishCommand(String command) {
        mqttExecutor.execute(() -> {
            try {
                if (mqttClient == null || !isMqttConnected) {
                    Log.d(TAG, "Publish skipped: client not connected");
                    return;
                }

                mqttClient.publishWith()
                        .topic(CMD_TOPIC)
                        .payload(command.getBytes(StandardCharsets.UTF_8))
                        .send();

                Log.d(TAG, "Published " + command + " to " + CMD_TOPIC);

            } catch (Exception e) {
                Log.e(TAG, "Publish failed", e);

                runOnUiThread(() ->
                        Toast.makeText(LockCar.this, "Publish failed", Toast.LENGTH_SHORT).show()
                );
            }
        });
    }

    private void setLockUi(boolean locked) {
        if (locked) {
            lockon.setVisibility(View.VISIBLE);
            lockoff.setVisibility(View.GONE);
        } else {
            lockon.setVisibility(View.GONE);
            lockoff.setVisibility(View.VISIBLE);
        }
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