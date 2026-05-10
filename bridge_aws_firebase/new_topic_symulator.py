import paho.mqtt.client as mqtt

# --- KONFIGURACJA ---
BROKER_ADDRESS = "35.158.118.93" 
PORT = 1883

# KLUCZOWE: To ID musi istnieć w Twojej kolekcji 'mailboxes' w Firebase
DEVICE_ID = "FFF1F1F1F1F1" 

# Nowy format tematu: mailbox/{mac_address}/status/stan/{metric}
TOPIC = f"mailbox/{DEVICE_ID}/status/stan/temperature"

client = mqtt.Client()

try:
    print(f"Connecting to broker: {BROKER_ADDRESS}...")
    client.connect(BROKER_ADDRESS, PORT, 60)
    
    # Przykładowa nowa temperatura
    new_temp = "10.2" 
    
    print(f"Wysyłanie danych dla urządzenia: {DEVICE_ID}")
    print(f"Temat: {TOPIC}")
    
    client.publish(TOPIC, payload=new_temp, qos=1)
    
    print("Wiadomość wysłana pomyślnie!")
    client.disconnect()
except Exception as e:
    print(f"Blad: {e}")