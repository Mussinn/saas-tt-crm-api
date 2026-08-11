package kz.teethtech.crm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import kz.teethtech.crm.domain.identity.repository.RefreshSessionRepository;
import kz.teethtech.crm.domain.warehouse.service.StockService;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "spring.profiles.active=test",
        "spring.cache.type=none",
        "app.scheduling.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.websocket.enabled=false",
        "management.health.redis.enabled=false",
        "minio.url=http://127.0.0.1:9",
        "minio.access-key=test",
        "minio.secret-key=test",
        "minio.bucket-name=test",
        "app.integrations.api-key=test-integration-key",
        "app.integrations.telegram.webhook-secret=test-telegram-secret"
})
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PostgresIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("teethtech_it").withUsername("test").withPassword("test");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("jwt.secret", () -> "NzQ5dXpKVGkzU0tGVWtOd3FhbHpLZ0pDVjNDUXRBZUtXU3JqSWhBMQ==");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired RefreshSessionRepository sessions;
    @Autowired StockService stockService;
    @Autowired kz.teethtech.crm.domain.notification.repository.NotificationPreferenceRepository notificationPreferences;
    @Autowired kz.teethtech.crm.domain.identity.repository.UserRepository users;

    @Test @Order(1)
    void flywayAppliesEveryMigrationAndHibernateValidatesSchema() {
        Integer version = jdbc.queryForObject("select max(version::int) from flyway_schema_history where success", Integer.class);
        assertThat(version).isEqualTo(27);
        assertThat(jdbc.queryForObject("select to_regclass('public.t_warehouse')", String.class)).isNull();
        assertThat(jdbc.queryForObject("select count(*) from t_outbox_events", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from t_invoice_status_rules where active", Integer.class)).isGreaterThanOrEqualTo(4);
    }

    @Test @Order(2)
    void sessionLoginRotatesRefreshTokenAndRejectsReplay() throws Exception {
        String loginBody = "{\"email\":\"admin@teethtech.kz\",\"password\":\"adminTeethtech\"}";
        String firstBody = mvc.perform(post("/api/v1/auth/sessions").contextPath("/api/v1")
                        .contentType(MediaType.APPLICATION_JSON).content(loginBody))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty()).andReturn().getResponse().getContentAsString();
        JsonNode first = json.readTree(firstBody);

        String refreshBody = json.createObjectNode().put("refreshToken", first.get("refreshToken").asText()).toString();
        String secondBody = mvc.perform(post("/api/v1/auth/sessions/refresh").contextPath("/api/v1")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode second = json.readTree(secondBody);
        assertThat(second.get("refreshToken").asText()).isNotEqualTo(first.get("refreshToken").asText());
        assertThat(sessions.count()).isEqualTo(2);

        mvc.perform(post("/api/v1/auth/sessions/refresh").contextPath("/api/v1")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody))
                .andExpect(status().isUnauthorized());
    }

    @Test @Order(3)
    void protectedApiRejectsAnonymousRequest() throws Exception {
        mvc.perform(post("/api/v1/admin/document-rules/payment-methods/CRYPTO").contextPath("/api/v1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CRYPTO\",\"name\":\"Crypto\",\"active\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test @Order(4) @WithMockUser(roles = "ADMIN")
    void documentRulesCanBeChangedWithoutRestart() throws Exception {
        mvc.perform(put("/api/v1/admin/document-rules/payment-methods/CRYPTO").contextPath("/api/v1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"IGNORED\",\"name\":\"Crypto\",\"active\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("CRYPTO"));
        assertThat(jdbc.queryForObject("select active from t_payment_method_rules where code='CRYPTO'", Boolean.class)).isTrue();
    }

    @Test @Order(5)
    void purchaseReceiptMovementCarriesAcquisitionCost() {
        var nomenclatureId = jdbc.queryForObject("select id from t_nomenclature order by code limit 1", java.util.UUID.class);
        var referenceId = java.util.UUID.randomUUID();

        stockService.receive(nomenclatureId, new java.math.BigDecimal("2"), "IT purchase receipt",
                "PURCHASE_RECEIPT", referenceId, new java.math.BigDecimal("3.50"));

        assertThat(jdbc.queryForObject(
                "select total_cost from t_stock_movement where reference_type='PURCHASE_RECEIPT' and reference_id=?",
                java.math.BigDecimal.class, referenceId)).isEqualByComparingTo("7.0000");
    }

    @Test @Order(6)
    void stockWriteOffConsumesLotsByFefoAndUpdatesBalanceAtomically() {
        var nomenclatureId = jdbc.queryForObject("select id from t_nomenclature order by code limit 1", java.util.UUID.class);
        var firstLot = java.util.UUID.randomUUID();
        var secondLot = java.util.UUID.randomUUID();
        jdbc.update("insert into t_stock_lots(id,nomenclature_id,lot_number,expires_at,initial_quantity,remaining_quantity,unit_cost) values (?,?,?,?,2,2,1)",
                firstLot,nomenclatureId,"IT-EARLY-"+firstLot,java.sql.Date.valueOf("2026-08-01"));
        jdbc.update("insert into t_stock_lots(id,nomenclature_id,lot_number,expires_at,initial_quantity,remaining_quantity,unit_cost) values (?,?,?,?,3,3,1)",
                secondLot,nomenclatureId,"IT-LATE-"+secondLot,java.sql.Date.valueOf("2026-09-01"));
        var before = jdbc.queryForObject("select quantity from t_stock_balance where nomenclature_id=?", java.math.BigDecimal.class,nomenclatureId);

        stockService.writeOff(nomenclatureId,new java.math.BigDecimal("4"),"INTEGRATION_TEST",java.util.UUID.randomUUID());

        assertThat(jdbc.queryForObject("select remaining_quantity from t_stock_lots where id=?",java.math.BigDecimal.class,firstLot)).isEqualByComparingTo("0");
        assertThat(jdbc.queryForObject("select remaining_quantity from t_stock_lots where id=?",java.math.BigDecimal.class,secondLot)).isEqualByComparingTo("1");
        assertThat(jdbc.queryForObject("select quantity from t_stock_balance where nomenclature_id=?",java.math.BigDecimal.class,nomenclatureId))
                .isEqualByComparingTo(before.subtract(new java.math.BigDecimal("4")));
    }

    @Test @Order(8)
    void activeInventoryBlocksStockMutationEvenIfCacheWasPreviouslyUnlocked() {
        var checkId = java.util.UUID.randomUUID();
        var userId = jdbc.queryForObject("select id from t_users order by created_at limit 1", java.util.UUID.class);
        var lockingStatus = jdbc.queryForObject(
                "select code from t_inventory_status_rules where locks_warehouse and is_active limit 1", String.class);
        jdbc.update("insert into t_inventory_check(id,status,created_by_user_id,started_at) values (?,?,?,now())",
                checkId, lockingStatus, userId);
        var nomenclatureId = jdbc.queryForObject(
                "select id from t_nomenclature order by code limit 1", java.util.UUID.class);

        try {
            assertThatThrownBy(() -> stockService.writeOff(
                    nomenclatureId, java.math.BigDecimal.ONE,
                    "INVENTORY_LOCK_TEST", java.util.UUID.randomUUID()))
                    .isInstanceOf(kz.teethtech.crm.domain.warehouse.exception.WarehouseLockedException.class);
        } finally {
            jdbc.update("delete from t_inventory_check where id=?", checkId);
        }
    }

    @Test @Order(7)
    void externalIntegrationAuthenticatesKeyAndIsIdempotent() throws Exception {
        String body = "{\"sourceCode\":\"TELEGRAM\",\"externalId\":\"it-message-1\",\"message\":\"Новая заявка\"}";
        mvc.perform(post("/api/v1/integrations/incoming-requests").contextPath("/api/v1")
                        .header("X-Integration-Key","wrong").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/integrations/incoming-requests").contextPath("/api/v1")
                        .header("X-Integration-Key","test-integration-key").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.duplicate").value(false));
        mvc.perform(post("/api/v1/integrations/incoming-requests").contextPath("/api/v1")
                        .header("X-Integration-Key","test-integration-key").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicate").value(true));
        assertThat(jdbc.queryForObject("select count(*) from t_incoming_requests where source_code='TELEGRAM' and external_id='it-message-1'",Integer.class)).isOne();
    }

    @Test @Order(9)
    void telegramWebhookRejectsMissingSecret() throws Exception {
        String message = "{\"update_id\":814340760,\"message\":{\"message_id\":2,\"date\":1784413919,\"text\":\"Здравствуйте, нужна коронка на 26 зуб\",\"from\":{\"id\":1287832949,\"first_name\":\"Musin\",\"username\":\"musinerkebulan\"},\"chat\":{\"id\":1287832949,\"type\":\"private\"}}}";

        mvc.perform(post("/api/v1/integrations/telegram/webhook").contextPath("/api/v1")
                        .contentType(MediaType.APPLICATION_JSON).content(message))
                .andExpect(status().isUnauthorized());
    }

    @Test @Order(10) @WithMockUser(roles = "ADMIN")
    void prometheusEndpointExportsCrmMetrics() throws Exception {
        mvc.perform(get("/api/v1/actuator/prometheus").contextPath("/api/v1"))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentAsString()).contains("crm_outbox_pending"));
    }

    @Test @Order(11) @org.springframework.transaction.annotation.Transactional
    void newNotificationPreferenceWithMapsIdIsPersistedAsNewEntity() {
        var user = users.findByEmail("admin@teethtech.kz").orElseThrow();
        notificationPreferences.deleteById(user.getId());
        notificationPreferences.flush();
        var preference = new kz.teethtech.crm.domain.notification.entity.NotificationPreference();
        preference.setUser(user);
        preference.setUserId(user.getId());
        preference.setTelegramChatId("1287832949");
        preference.setTelegramEnabled(true);

        notificationPreferences.saveAndFlush(preference);

        assertThat(notificationPreferences.findById(user.getId())).get()
                .extracting(kz.teethtech.crm.domain.notification.entity.NotificationPreference::getTelegramChatId)
                .isEqualTo("1287832949");
    }
}
