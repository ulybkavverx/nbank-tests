# базовый докер образ
# каждый раз с нуля строить базовый образ (java, mvn, git)
# голый докер образ и устанавливать java, mvn
# если можно создать образ ПОВЕРХ другого образа, где все уже установлено
# Маркетплейс всех докер образов - docker hub
FROM maven:3.9.11-eclipse-temurin-24

# Рабочая папка внутри контейнера
WORKDIR /app

# копирование помника
COPY pom.xml .

# загрузка зависимостей и кеширование
RUN mvn dependency:go-offline

# копирование всего проекта
COPY . .

# Запуск API и UI тестов с сохранением логов и генерацией отчёта
CMD ["/bin/bash", "-c", "\
        mkdir -p /app/logs; \
        LOG_FILE=/app/logs/run.log; \
        echo '>>> Running API tests' > \"$LOG_FILE\"; \
        mvn test -q -P api >> \"$LOG_FILE\" 2>&1; \
        API_EXIT_CODE=$?; \
        echo '>>> Running UI tests' >> \"$LOG_FILE\"; \
        mvn test -q -P ui >> \"$LOG_FILE\" 2>&1; \
        UI_EXIT_CODE=$?; \
        echo '>>> Generating Surefire report' >> \"$LOG_FILE\"; \
        mvn -DskipTests=true surefire-report:report >> \"$LOG_FILE\" 2>&1 || true; \
        echo '>>> Test execution finished' >> \"$LOG_FILE\"; \
        cat \"$LOG_FILE\"; \
        if [ \"$API_EXIT_CODE\" -ne 0 ] || [ \"$UI_EXIT_CODE\" -ne 0 ]; then exit 1; fi; \
        exit 0"]