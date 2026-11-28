#include <WiFi.h>
#include <PubSubClient.h>

const char* WIFI_SSID = "Redmi Note 13";
const char* WIFI_PASSWORD = "Kappa105";

const char* MQTT_BROKER = "broker.hivemq.com";
const int   MQTT_PORT = 1883;
const char* MQTT_CLIENT_ID = "esp32_grove_distance_01";

// MQTT topics
const char* TOPIC_PHASE      = "parking/phase";
const char* TOPIC_LOCATE_CMD = "car/locate/cmd";
const char* TOPIC_FAN_SPEED  = "car/fan/speed";

// Parking assist hardware
const int ULTRASONIC_SIG_PIN = 26;
const int BUZZER_PIN = 25;

// Fan via L298N Motor A
const int FAN_ENA_PIN = 18;   // PWM to ENA
const int FAN_IN1_PIN = 19;   // fixed direction
const int FAN_IN2_PIN = 21;   // fixed direction

// ESP32 PWM settings for fan
const int FAN_PWM_CHANNEL = 0;
const int FAN_PWM_FREQ = 5000;
const int FAN_PWM_RESOLUTION = 8;

WiFiClient espClient;
PubSubClient mqttClient(espClient);

enum Phase {
  P1_FAR,
  P2_WARN,
  P3_CLOSE,
  P4_VERY_CLOSE
};

Phase currentPhase = P1_FAR;
Phase lastPublishedPhase = P1_FAR;

unsigned long lastDistanceRead = 0;
float lastDistance = -1.0;

// Locate double-beep state
bool locateActive = false;
int locateStep = 0;
unsigned long locateStepStart = 0;

// Optional stored fan value
int fanPercent = 0;

float readDistanceCm() {
  pinMode(ULTRASONIC_SIG_PIN, OUTPUT);
  digitalWrite(ULTRASONIC_SIG_PIN, LOW);
  delayMicroseconds(2);

  digitalWrite(ULTRASONIC_SIG_PIN, HIGH);
  delayMicroseconds(12);
  digitalWrite(ULTRASONIC_SIG_PIN, LOW);

  pinMode(ULTRASONIC_SIG_PIN, INPUT);

  unsigned long duration = pulseIn(ULTRASONIC_SIG_PIN, HIGH, 30000);
  if (duration == 0) return -1.0;

  float distanceCm = duration * 0.0343 / 2.0;
  return distanceCm;
}

Phase getPhaseFromDistance(float d) {
  if (d < 0) return currentPhase;
  if (d > 60) return P1_FAR;
  if (d > 35) return P2_WARN;
  if (d > 15) return P3_CLOSE;
  return P4_VERY_CLOSE;
}

const char* phaseToText(Phase p) {
  switch (p) {
    case P1_FAR: return "P1";
    case P2_WARN: return "P2";
    case P3_CLOSE: return "P3";
    case P4_VERY_CLOSE: return "P4";
    default: return "P1";
  }
}

void connectWiFi() {
  Serial.print("Connecting to WiFi");
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);

  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }

  Serial.println();
  Serial.print("WiFi connected, IP: ");
  Serial.println(WiFi.localIP());
}

void startLocateSequence() {
  locateActive = true;
  locateStep = 0;
  locateStepStart = millis();
  digitalWrite(BUZZER_PIN, HIGH);
  Serial.println("Locate command received -> double beep started");
}

void updateLocateSequence() {
  if (!locateActive) return;

  unsigned long now = millis();

  switch (locateStep) {
    case 0: // first beep ON
      if (now - locateStepStart >= 180) {
        digitalWrite(BUZZER_PIN, LOW);
        locateStep = 1;
        locateStepStart = now;
      }
      break;

    case 1: // silence
      if (now - locateStepStart >= 180) {
        digitalWrite(BUZZER_PIN, HIGH);
        locateStep = 2;
        locateStepStart = now;
      }
      break;

    case 2: // second beep ON
      if (now - locateStepStart >= 180) {
        digitalWrite(BUZZER_PIN, LOW);
        locateStep = 3;
        locateStepStart = now;
      }
      break;

    case 3: // done
      if (now - locateStepStart >= 120) {
        locateActive = false;
        Serial.println("Locate double beep finished");
      }
      break;
  }
}

void setFanSpeedPercent(int percent) {
  percent = constrain(percent, 0, 100);
  fanPercent = percent;

  int pwmValue = map(percent, 0, 100, 0, 255);

  if (percent == 0) {
    ledcWrite(FAN_PWM_CHANNEL, 0);
    digitalWrite(FAN_IN1_PIN, LOW);
    digitalWrite(FAN_IN2_PIN, LOW);
  } else {
    // Fixed direction, speed only
    digitalWrite(FAN_IN1_PIN, HIGH);
    digitalWrite(FAN_IN2_PIN, LOW);
ledcWrite(FAN_ENA_PIN, pwmValue);  }

  Serial.print("Fan speed set to ");
  Serial.print(percent);
  Serial.print("% | PWM=");
  Serial.println(pwmValue);
}

void publishPhaseIfChanged() {
  if (currentPhase != lastPublishedPhase) {
    mqttClient.publish(TOPIC_PHASE, phaseToText(currentPhase), true);
    lastPublishedPhase = currentPhase;
  }
}

void updateBuzzer(Phase p) {
  static unsigned long lastToggle = 0;
  static bool buzzerState = false;
  unsigned long now = millis();

  switch (p) {
    case P1_FAR:
      digitalWrite(BUZZER_PIN, LOW);
      buzzerState = false;
      break;

    case P2_WARN:
      if (now - lastToggle >= 500) {
        buzzerState = !buzzerState;
        digitalWrite(BUZZER_PIN, buzzerState ? HIGH : LOW);
        lastToggle = now;
      }
      break;

    case P3_CLOSE:
      if (now - lastToggle >= 180) {
        buzzerState = !buzzerState;
        digitalWrite(BUZZER_PIN, buzzerState ? HIGH : LOW);
        lastToggle = now;
      }
      break;

    case P4_VERY_CLOSE:
      digitalWrite(BUZZER_PIN, HIGH);
      buzzerState = true;
      break;
  }
}

void mqttCallback(char* topic, byte* payload, unsigned int length) {
  String message = "";

  for (unsigned int i = 0; i < length; i++) {
    message += (char)payload[i];
  }

  message.trim();
  message.toUpperCase();

  Serial.print("MQTT message on topic: ");
  Serial.print(topic);
  Serial.print(" -> ");
  Serial.println(message);

  if (String(topic) == TOPIC_LOCATE_CMD && message == "LOCATE") {
    startLocateSequence();
    return;
  }

  if (String(topic) == TOPIC_FAN_SPEED) {
    int percent = message.toInt();
    setFanSpeedPercent(percent);
    return;
  }
}

void connectMQTT() {
  while (!mqttClient.connected()) {
    Serial.print("Connecting to MQTT...");

    if (mqttClient.connect(MQTT_CLIENT_ID)) {
      Serial.println("connected");

      mqttClient.subscribe(TOPIC_LOCATE_CMD);
      mqttClient.subscribe(TOPIC_FAN_SPEED);

      mqttClient.publish(TOPIC_PHASE, phaseToText(currentPhase), true);
      lastPublishedPhase = currentPhase;

      Serial.println("Subscribed to topics:");
      Serial.println(TOPIC_LOCATE_CMD);
      Serial.println(TOPIC_FAN_SPEED);
    } else {
      Serial.print("failed, rc=");
      Serial.print(mqttClient.state());
      Serial.println(" retrying in 1 second");
      delay(1000);
    }
  }
}

void setup() {
  Serial.begin(115200);

  pinMode(BUZZER_PIN, OUTPUT);
  digitalWrite(BUZZER_PIN, LOW);

  pinMode(FAN_IN1_PIN, OUTPUT);
  pinMode(FAN_IN2_PIN, OUTPUT);
  digitalWrite(FAN_IN1_PIN, LOW);
  digitalWrite(FAN_IN2_PIN, LOW);

ledcAttach(FAN_ENA_PIN, FAN_PWM_FREQ, FAN_PWM_RESOLUTION);
ledcWrite(FAN_ENA_PIN, 0);

  connectWiFi();

  mqttClient.setServer(MQTT_BROKER, MQTT_PORT);
  mqttClient.setCallback(mqttCallback);
  connectMQTT();
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    connectWiFi();
  }

  if (!mqttClient.connected()) {
    connectMQTT();
  }

  mqttClient.loop();

  if (millis() - lastDistanceRead >= 120) {
    lastDistanceRead = millis();
    lastDistance = readDistanceCm();
    currentPhase = getPhaseFromDistance(lastDistance);

    Serial.print("Distance: ");
    Serial.print(lastDistance);
    Serial.print(" cm | Phase: ");
    Serial.println(phaseToText(currentPhase));

    publishPhaseIfChanged();
  }

  if (locateActive) {
    updateLocateSequence();
  } else {
    updateBuzzer(currentPhase);
  }
}