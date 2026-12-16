#!/bin/bash

# Останавливать скрипт при ошибке
set -euo pipefail

# Основные настройки и пути
IMAGE_NAME="nbank-tests"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
OUTPUT_DIR="$PROJECT_ROOT/test-output/$(date +"%Y%m%d_%H%M")"

# Переход в папку с Docker Compose
cd "$SCRIPT_DIR"

# Флаг, чтобы останавливать только то окружение, которое скрипт действительно начал поднимать
COMPOSE_STARTED=false

# Остановка окружения при завершении скрипта
cleanup() {
    EXIT_CODE=$?

    if [ "$COMPOSE_STARTED" = true ]; then
        echo ">>> Остановка тестового окружения"
        docker compose down --remove-orphans || true
    fi

    exit "$EXIT_CODE"
}

trap cleanup EXIT

# Сборка Docker-образа с автотестами
echo ">>> Сборка образа с тестами"
docker build -t "$IMAGE_NAME" "$PROJECT_ROOT"

# Запуск тестового окружения
echo ">>> Запуск тестового окружения"
COMPOSE_STARTED=true
docker compose up -d

# Ожидание готовности сервисов (до 60 сек на каждый порт)
for port in 5433 4111 80 4444; do
    echo ">>> Ожидание сервиса на порту $port"

    for i in {1..30}; do
        if nc -z localhost "$port"; then
            echo ">>> Порт $port доступен"
            break
        fi

        if [ "$i" -eq 30 ]; then
            echo "Ошибка: сервис на порту $port не запустился"
            exit 1
        fi

        sleep 2
    done
done

# Создание папок для логов и отчетов
mkdir -p "$OUTPUT_DIR/logs"
mkdir -p "$OUTPUT_DIR/results"
mkdir -p "$OUTPUT_DIR/report"

# Запуск API и UI автотестов в отдельном контейнере
echo ">>> Запуск API и UI тестов"
docker run --rm \
    -p 8090:8090 \
    -v "$OUTPUT_DIR/logs":/app/logs \
    -v "$OUTPUT_DIR/results":/app/target/surefire-reports \
    -v "$OUTPUT_DIR/report":/app/target/site \
    -e APIBASEURL=http://host.docker.internal:4111 \
    -e UIBASEURL=http://host.docker.internal \
    -e SELENOID_URL=http://host.docker.internal:4444 \
    -e UIREMOTE=http://host.docker.internal:4444/wd/hub \
    -e SELENOID_UI_URL=http://host.docker.internal:6567 \
    -e DB_URL=jdbc:postgresql://host.docker.internal:5433/nbank \
    "$IMAGE_NAME"

# Вывод расположения результатов
echo ">>> Тесты завершены. Результаты: $OUTPUT_DIR"
