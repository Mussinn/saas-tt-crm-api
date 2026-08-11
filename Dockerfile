# ==========================================
# 1. BUILD STAGE - Сборка
# ==========================================
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

# Копируем pom.xml для кэширования зависимостей
COPY pom.xml .

# Скачиваем зависимости (этот слой будет закэширован)
RUN mvn dependency:go-offline -B

# Копируем исходники
COPY src ./src

# Сборка JAR файла
RUN mvn clean package -DskipTests -Dmaven.test.skip=true

# ==========================================
# 2. RUNTIME STAGE - Только JAR
# ==========================================
FROM bellsoft/liberica-openjre-alpine:21

WORKDIR /app

# Создаем пользователя без прав
RUN addgroup -S appgroup && \
    adduser -S appuser -G appgroup && \
    chown -R appuser:appgroup /app

# Копируем только JAR файл (без исходников!)
COPY --from=build /app/target/*.jar app.jar

# Права на выполнение
RUN chmod 644 app.jar

# Переключаемся на пользователя без прав
USER appuser

# Переменные окружения
ENV JAVA_OPTS="-Xmx512m -XX:+UseContainerSupport -XX:+UseG1GC"

EXPOSE 8081

# Запуск с ограничениями памяти
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]