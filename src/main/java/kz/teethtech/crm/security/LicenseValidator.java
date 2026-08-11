package kz.teethtech.crm.security;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Base64;

@Component
@ConditionalOnProperty(name = "app.license.enabled", havingValue = "true")
public class LicenseValidator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LicenseValidator.class);

    private final Path licensePath;
    private final Path jsonPath;
    private final Path pubKeyPath;
    private final String configuredFingerprint;

    public LicenseValidator(
            @Value("${app.license.signature-path:/app/config/license.lic}") String signaturePath,
            @Value("${app.license.data-path:/app/config/license.json}") String dataPath,
            @Value("${app.license.public-key-path:/app/config/public.pem}") String publicKeyPath,
            @Value("${app.license.server-fingerprint:}") String configuredFingerprint) {
        this.licensePath = Paths.get(signaturePath);
        this.jsonPath = Paths.get(dataPath);
        this.pubKeyPath = Paths.get(publicKeyPath);
        this.configuredFingerprint = configuredFingerprint;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("=========================================");
        log.info("   🔐 ПРОВЕРКА ЛИЦЕНЗИИ CRM");
        log.info("=========================================");

        // 1. Проверяем наличие файлов
        checkFilesExist();

        try {
            // 2. Читаем файлы
            byte[] licenseBytes = Files.readAllBytes(jsonPath);
            byte[] signatureBytes = Files.readAllBytes(licensePath);
            byte[] pubKeyBytes = Files.readAllBytes(pubKeyPath);

            // 3. Проверяем цифровую подпись
            if (!verifyRsaSignature(licenseBytes, signatureBytes, pubKeyBytes)) {
                throw new IllegalStateException("❌ Цифровая подпись лицензии НЕДЕЙСТВИТЕЛЬНА!");
            }
            log.info("✅ Цифровая подпись подтверждена");

            // 4. Парсим JSON
            String jsonContent = new String(licenseBytes);

            // 5. Проверяем срок действия
            checkExpiry(jsonContent);

            // 6. Проверяем привязку к серверу (fingerprint)
            checkFingerprint(jsonContent);

            // 7. Успех!
            String clientName = extractJsonField(jsonContent, "clientName");
            String expiresAt = extractJsonField(jsonContent, "expiresAt");

            log.info("=========================================");
            log.info("✅ ЛИЦЕНЗИЯ УСПЕШНО ПРОВЕРЕНА!");
            log.info("   🏢 Клиент: {}", clientName);
            log.info("   📅 Истекает: {}", expiresAt);
            log.info("=========================================");

        } catch (Exception e) {
            log.error("❌ ОШИБКА ПРОВЕРКИ ЛИЦЕНЗИИ: {}", e.getMessage());
            throw new IllegalStateException("Ошибка проверки лицензии: " + e.getMessage(), e);
        }
    }

    private void checkFilesExist() {
        log.info("📁 Проверка файлов лицензии...");

        if (!Files.exists(licensePath)) {
            throw new IllegalStateException("❌ Файл лицензии не найден: " + licensePath);
        }
        log.info("   ✅ license.lic: {}", licensePath);

        if (!Files.exists(jsonPath)) {
            throw new IllegalStateException("❌ Файл данных лицензии не найден: " + jsonPath);
        }
        log.info("   ✅ license.json: {}", jsonPath);

        if (!Files.exists(pubKeyPath)) {
            throw new IllegalStateException("❌ Публичный ключ не найден: " + pubKeyPath);
        }
        log.info("   ✅ public.pem: {}", pubKeyPath);
    }

    private boolean verifyRsaSignature(byte[] data, byte[] signature, byte[] pubKeyBytes) throws Exception {
        try {
            String keyText = new String(pubKeyBytes, java.nio.charset.StandardCharsets.US_ASCII);

            // Очищаем от заголовков PEM
            String pemContent = keyText
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");

            byte[] derBytes = Base64.getDecoder().decode(pemContent);

            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(derBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PublicKey publicKey = keyFactory.generatePublic(keySpec);

            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(publicKey);
            sig.update(data);

            boolean valid = sig.verify(signature);
            if (!valid) {
                log.error("❌ Неверная подпись!");
            }
            return valid;

        } catch (Exception e) {
            log.error("❌ Ошибка проверки подписи: {}", e.getMessage());
            return false;
        }
    }

    private void checkExpiry(String jsonContent) {
        String expiresAtStr = extractJsonField(jsonContent, "expiresAt");
        if (expiresAtStr == null || expiresAtStr.isEmpty()) {
            throw new IllegalStateException("❌ В лицензии отсутствует поле expiresAt");
        }

        try {
            LocalDateTime expiresAt = LocalDateTime.parse(expiresAtStr, DateTimeFormatter.ISO_DATE_TIME);
            LocalDateTime now = LocalDateTime.now();

            log.info("📅 Проверка срока действия...");
            log.info("   Истекает: {}", expiresAt);
            log.info("   Сейчас:   {}", now);

            if (now.isAfter(expiresAt)) {
                throw new IllegalStateException("❌ Срок действия лицензии ИСТЕК: " + expiresAt);
            }

            log.info("✅ Срок действия в силе");
        } catch (java.time.format.DateTimeParseException e) {
            // Пробуем другой формат (yyyy-MM-dd)
            try {
                LocalDateTime expiresAt = LocalDateTime.parse(expiresAtStr + "T23:59:59");
                LocalDateTime now = LocalDateTime.now();

                if (now.isAfter(expiresAt)) {
                    throw new IllegalStateException("❌ Срок действия лицензии ИСТЕК: " + expiresAt);
                }
                log.info("✅ Срок действия в силе");
            } catch (Exception e2) {
                throw new IllegalStateException("❌ Некорректный формат даты: " + expiresAtStr);
            }
        }
    }

    private void checkFingerprint(String jsonContent) {
        String expectedFingerprint = extractJsonField(jsonContent, "serverFingerprint");
        String currentFingerprint = getCurrentFingerprint();

        log.info("🔑 Проверка привязки к серверу...");
        log.info("   Ожидаемый: {}", expectedFingerprint);
        log.info("   Текущий:   {}", currentFingerprint);

        // Если в лицензии указан "ANY" - пропускаем проверку
        if (expectedFingerprint == null || expectedFingerprint.equalsIgnoreCase("ANY")) {
            log.warn("⚠️  Лицензия не привязана к конкретному серверу");
            return;
        }

        if (!expectedFingerprint.equalsIgnoreCase(currentFingerprint)) {
            throw new IllegalStateException(
                    "❌ Лицензия не привязана к этому серверу!\n" +
                            "   Ожидаемый fingerprint: " + expectedFingerprint + "\n" +
                            "   Текущий fingerprint:   " + currentFingerprint
            );
        }

        log.info("✅ Привязка к серверу подтверждена");
    }

    private String getCurrentFingerprint() {
        // 1. Если передан через переменную окружения - используем его
        if (configuredFingerprint != null && !configuredFingerprint.isBlank()) {
            log.debug("   📌 Используем fingerprint из SERVER_FINGERPRINT");
            return configuredFingerprint.trim();
        }

        // 2. Fallback: получаем MAC-адрес (для Windows)
        log.debug("   📌 Используем MAC-адрес (fallback)");
        return getSystemMacAddress();
    }

    private String extractJsonField(String json, String field) {
        Pattern pattern = Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private String getSystemMacAddress() {
        try {
            java.util.Enumeration<java.net.NetworkInterface> networks =
                    java.net.NetworkInterface.getNetworkInterfaces();

            while (networks.hasMoreElements()) {
                java.net.NetworkInterface network = networks.nextElement();
                byte[] mac = network.getHardwareAddress();

                if (mac != null && mac.length == 6) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < mac.length; i++) {
                        sb.append(String.format("%02x", mac[i]));
                        if (i < mac.length - 1) sb.append(":");
                    }
                    String result = sb.toString();

                    // Игнорируем нулевые MAC-адреса
                    if (!result.equals("00:00:00:00:00:00") &&
                            !result.startsWith("00:00:00")) {
                        return result;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("⚠️  Не удалось получить MAC-адрес: {}", e.getMessage());
        }
        return "UNKNOWN";
    }
}