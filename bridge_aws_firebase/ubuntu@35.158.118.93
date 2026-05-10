import paho.mqtt.client as mqtt
import firebase_admin
from firebase_admin import credentials, firestore

# 1. Inicjalizacja Firebase
cred = credentials.Certificate("serviceAccountKey.json")
firebase_admin.initialize_app(cred)
db = firestore.client()

#BROKER_ADDRESS = "35.158.118.93"
BROKER_ADDRESS = "localhost"
PORT = 1883

# Słownik do przechowywania ostatnio wysłanych wartości (żeby uniknąć pętli)
last_sent_config = {}

# --- FUNKCJA WYSYŁAJĄCA Z FIREBASE DO MQTT ---
def on_snapshot(col_snapshot, changes, read_time):
    for change in changes:
        # Reagujemy tylko na modyfikacje istniejących dokumentów
        if change.type.name == 'MODIFIED':
            doc = change.document
            data = doc.to_dict()
            device_id = doc.id
            user_hash = data.get('ownerId', 'unknown_user') # Pobieramy ownerId z dokumentu
            
            config = data.get('config', {})
            new_interval = config.get('interval')
            new_led = config.get('led')

            # Sprawdzamy czy interwał się zmienił
            prev = last_sent_config.get(device_id, {})
            
            if new_interval != prev.get('interval'):
                topic = f"mailbox/{device_id}/cmd/interval"
                client.publish(topic, payload=str(new_interval), qos=1, retain=True)
                # Logowanie wysłania komendy do MQTT
                print(f"[FB -> MQTT] Wysłano nowy interwał: {new_interval} na temat: {topic}")
            
            if new_led != prev.get('led'):
                topic = f"mailbox/{device_id}/cmd/led"
                # Zamieniamy boolean na tekst "true"/"false"
                payload = "true" if new_led else "false"
                client.publish(topic, payload=payload, qos=1, retain=True)
                print(f"[FB -> MQTT] Wysłano stan LED: {payload} na temat: {topic}")

            # Aktualizujemy lokalny "cache" wartości
            last_sent_config[device_id] = {'interval': new_interval, 'led': new_led}

# --- STANDARDOWA OBSŁUGA MQTT (NADAWANIE Z ESP DO FIREBASE) ---
def on_connect(client, userdata, flags, rc):
    print(f"Połączono z brokerem MQTT (Kod: {rc})")
    # Subskrypcja topików: mailbox/{device_id}/status/stan/{metric}
    client.subscribe("mailbox/+/status/stan/#")
    print("Oczekiwanie na dane z ESP lub zmiany w Firebase...")

def on_message(client, userdata, msg):
    try:
        # Parsowanie topiku: mailbox/{device_id}/status/stan/{metric}
        parts = msg.topic.split('/')
        device_id = parts[1]  # device_id = pełny MAC (12 znaków hex)
        metric = parts[4]     # metric = temperature, humidity, low_battery_flag, is_box_in
        payload = msg.payload.decode('utf-8')

        # Mapowanie nazw z MQTT na pola Firestore
        mapping = {
            "temperature": "temperature",
            "humidity": "humidity",
            "low_battery_flag": "isBatteryLow",
            "is_box_in": "isBoxFull"
        }

        if metric in mapping:
            field_name = mapping[metric]
            if metric in ["temperature", "humidity"]:
                value = float(payload)
            else:
                value = payload.lower() in ['true', '1', 'on']

            doc_ref = db.collection('mailboxes').document(device_id)
            doc_ref.update({
                f"status.{field_name}": value,
                "status.lastSeen": firestore.SERVER_TIMESTAMP
            })
            print(f"[MQTT -> FB] Aktualizacja {device_id}: {field_name} = {value}")
    except Exception as e:
        print(f"Blad MQTT: {e}")

# Inicjalizacja klienta MQTT
client = mqtt.Client()
client.on_connect = on_connect
client.on_message = on_message

print("Uruchamianie dwukierunkowego mostka...")
client.connect(BROKER_ADDRESS, PORT, 60)

# Uruchomienie nasłuchiwania Firebase w tle
col_query = db.collection('mailboxes')
query_watch = col_query.on_snapshot(on_snapshot)

client.loop_forever()