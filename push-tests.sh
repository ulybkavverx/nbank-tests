#!/bin/bash

# если команда завершилась с ошибкой, скрипт должен остановиться
set -e

# Настройки
IMAGE_NAME=nbank-tests # название локал докер образа
DOCKERHUB_USERNAME=vladavlada21 # имя акка Docker Hub
TAG=latest # версия образа

# Проверка наличия токена
# проверка, пустая ли переменная DOCKERHUB_TOKEN, флаг -z -> проверяет, пустая ли строка
# завершение работы скрипта с кодом 1, те с ошибкой (0 - успех, 1 - ошибка)
if [ -z "$DOCKERHUB_TOKEN" ]; then
    echo "Ошибка: DOCKERHUB_TOKEN не установлен"
    exit 1
fi

# Проверка наличия докер образа
# скрывает вывод команды -> > /dev/null
docker image inspect "$IMAGE_NAME:$TAG" > /dev/null

# Авторизация в Docker Hub
# передаём токен в docker login через стандартный ввод
echo ">>> Авторизация в Docker Hub"
echo "$DOCKERHUB_TOKEN" | docker login \
    --username "$DOCKERHUB_USERNAME" \
    --password-stdin

# Тегирование образа
# nbank-tests:latest -> vladavlada21/nbank-tests:latest
echo ">>> Тегирование образа"
docker tag "$IMAGE_NAME:latest" \
      "$DOCKERHUB_USERNAME/$IMAGE_NAME:$TAG"

# Публикация образа
# отправка образа в удаленную репу Docker Hub
echo ">>> Публикация образа в Docker Hub"
docker push "$DOCKERHUB_USERNAME/$IMAGE_NAME:$TAG"

# Результат
echo ">>> Образ успешно опубликован!"
echo "Скачать образ можно командой:"
echo "docker pull $DOCKERHUB_USERNAME/$IMAGE_NAME:$TAG"