#!/usr/bin/env bash

# CARA-Opt: 5 Java Spring Boot Mikroservisi + Web Dashboard Başlatma Scripti
PIDS=()

cleanup() {
    echo ""
    echo "[-] Mikroservisler ve Dashboard durduruluyor..."
    for pid in "${PIDS[@]}"; do
        if kill -0 "$pid" 2>/dev/null; then
            kill "$pid" 2>/dev/null
        fi
    done
    exit 0
}

trap cleanup SIGINT SIGTERM

echo ">>> Java Spring Boot Mikroservisleri ve CARA-Opt Dashboard Başlatılıyor..."

java -Xms32m -Xmx128m -jar service-product/target/service-product-1.0.0-SNAPSHOT.jar > /dev/null 2>&1 &
PID=$!
PIDS+=($PID)
echo "[+] Product Service (Port: 8001) başlatıldı. [PID: $PID]"

java -Xms32m -Xmx128m -jar service-cart/target/service-cart-1.0.0-SNAPSHOT.jar > /dev/null 2>&1 &
PID=$!
PIDS+=($PID)
echo "[+] Cart Service (Port: 8002) başlatıldı. [PID: $PID]"

java -Xms32m -Xmx128m -jar service-inventory/target/service-inventory-1.0.0-SNAPSHOT.jar > /dev/null 2>&1 &
PID=$!
PIDS+=($PID)
echo "[+] Inventory Service (Port: 8003) başlatıldı. [PID: $PID]"

java -Xms32m -Xmx128m -jar service-payment/target/service-payment-1.0.0-SNAPSHOT.jar > /dev/null 2>&1 &
PID=$!
PIDS+=($PID)
echo "[+] Payment Service (Port: 8004) başlatıldı. [PID: $PID]"

java -Xms32m -Xmx128m -jar service-order/target/service-order-1.0.0-SNAPSHOT.jar > /dev/null 2>&1 &
PID=$!
PIDS+=($PID)
echo "[+] Order Service (Port: 8005) başlatıldı. [PID: $PID]"

java -Xms32m -Xmx128m -jar service-dashboard/target/service-dashboard-1.0.0-SNAPSHOT.jar > /dev/null 2>&1 &
PID=$!
PIDS+=($PID)
echo "[+] CARA-Opt Dashboard & Controller (Port: 8080) başlatıldı. [PID: $PID]"

echo ">>> Tüm servisler ve Dashboard ayakta!"
echo ">>> Web Dashboard Adresi: http://localhost:8080"
echo ">>> Durdurmak için Ctrl+C tuşlayın..."
wait
