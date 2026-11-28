#include <WiFi.h>
#include <PubSubClient.h>

char ssid[] = "Redmi Note 13";
char password[] = "Kappa105";

char mqttServer[] = "broker.hivemq.com";
int mqttPort = 1883;

const int relayPin = 9;   // change if needed

WiFiClient wifiClient;
PubSubClient client(wifiClient);

void printWifiStatus() {
  Serial.println("----- WIFI STATUS -----");
  Serial.print("WiFi.status() = ");
  Serial.println(WiFi.status());
  Serial.print("IP Address: ");
  Serial.println(WiFi.localIP());
  Serial.println("-----------------------");
}

void callback(char* topic, byte* payload, unsigned int length) {
  Serial.println("MQTT message arrived");
  Serial.print("Topic: ");
  Serial.println(topic);

  String msg = "";
  for (unsigned int i = 0; i < length; i++) {
    msg += (char)payload[i];
  }

  msg.trim();

  Serial.print("Payload: ");
  Serial.println(msg);

  if (msg == "LOCK") {
    Serial.println("Command = LOCK");
    digitalWrite(relayPin, HIGH);
    Serial.println("Relay set to HIGH");
    if (client.publish("car/lock/status", "LOCKED")) {
      Serial.println("Published status: LOCKED");
    } else {
      Serial.println("Failed to publish status: LOCKED");
    }
  } 
  else if (msg == "UNLOCK") {
    Serial.println("Command = UNLOCK");
    digitalWrite(relayPin, LOW);
    Serial.println("Relay set to LOW");
    if (client.publish("car/lock/status", "UNLOCKED")) {
      Serial.println("Published status: UNLOCKED");
    } else {
      Serial.println("Failed to publish status: UNLOCKED");
    }
  } 
  else {
    Serial.println("Unknown command received");
  }
}

void connectWiFi() {
  Serial.println();
  Serial.println("Starting WiFi connection...");
  Serial.print("SSID: ");
  Serial.println(ssid);

  WiFi.begin(ssid, password);

  int count = 0;
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
    count++;

    if (count % 10 == 0) {
      Serial.println();
      Serial.print("Still connecting, WiFi.status() = ");
      Serial.println(WiFi.status());
    }
  }

  Serial.println();
  Serial.println("WiFi connected successfully");
  printWifiStatus();
}

void reconnectMqtt() {
  while (!client.connected()) {
    Serial.println("Attempting MQTT connection...");

    String clientId = "cc3200-";
    clientId += String(random(0xffff), HEX);

    Serial.print("Client ID: ");
    Serial.println(clientId);
    Serial.print("Broker: ");
    Serial.print(mqttServer);
    Serial.print(":");
    Serial.println(mqttPort);

    if (client.connect((char*)clientId.c_str())) {
      Serial.println("MQTT connected");

      if (client.subscribe("car/lock/cmd")) {
        Serial.println("Subscribed to topic: car/lock/cmd");
      } else {
        Serial.println("Subscription failed: car/lock/cmd");
      }

      if (client.publish("car/lock/status", "CC3200_ONLINE")) {
        Serial.println("Published status: CC3200_ONLINE");
      } else {
        Serial.println("Failed to publish: CC3200_ONLINE");
      }

    } else {
      Serial.print("MQTT connect failed, client.state() = ");
      Serial.println(client.state());
      Serial.println("Retrying in 2 seconds...");
      delay(2000);
    }
  }
}

void setup() {
  Serial.begin(9600);
  delay(2000);

  Serial.println("==================================");
  Serial.println("CC3200 MQTT RELAY DEBUG START");
  Serial.println("==================================");

  pinMode(relayPin, OUTPUT);
  digitalWrite(relayPin, LOW);
  Serial.print("Relay pin initialized: ");
  Serial.println(relayPin);
  Serial.println("Relay default set to LOW");

  connectWiFi();

  client.setServer(mqttServer, mqttPort);
  client.setCallback(callback);

  Serial.println("MQTT server and callback configured");
}

void loop() {
  if (!client.connected()) {
    Serial.println("MQTT not connected inside loop()");
    reconnectMqtt();
  }

  client.loop();
}
