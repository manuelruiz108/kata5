#!/usr/bin/env bash
set -e

trap 'kill $(jobs -p) 2>/dev/null || true' EXIT INT TERM

docker compose up -d --wait

JAR="../fibonacci-service/target/fibonacci-service-1.0.jar"

java -jar "$JAR" f1-v1 localhost 8081 http://localhost:8500 fibonacci_service_v1 &
java -jar "$JAR" f2-v1 localhost 8082 http://localhost:8500 fibonacci_service_v1 &
java -jar "$JAR" f1-v2 localhost 8083 http://localhost:8500 fibonacci_service_v2 &
java -jar "$JAR" f2-v2 localhost 8084 http://localhost:8500 fibonacci_service_v2 &

wait