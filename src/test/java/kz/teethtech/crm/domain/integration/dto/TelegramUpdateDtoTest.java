package kz.teethtech.crm.domain.integration.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramUpdateDtoTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void readsTelegramSnakeCasePayload() throws Exception {
        String payload = """
                {"update_id":814340760,"message":{"message_id":2,"date":1784413919,
                "text":"Здравствуйте","from":{"id":1287832949,"first_name":"Musin",
                "last_name":"Test","username":"musinerkebulan"},
                "chat":{"id":1287832949,"type":"private"}}}
                """;

        TelegramUpdateDto update = json.readValue(payload, TelegramUpdateDto.class);

        assertThat(update.updateId()).isEqualTo(814340760L);
        assertThat(update.message().messageId()).isEqualTo(2L);
        assertThat(update.message().from().firstName()).isEqualTo("Musin");
        assertThat(update.message().from().lastName()).isEqualTo("Test");
    }

    @Test
    void readsContactAndCallbackQuery() throws Exception {
        TelegramUpdateDto contact = json.readValue("""
                {"update_id":10,"message":{"message_id":3,"from":{"id":7},"chat":{"id":7},
                "contact":{"phone_number":"+77010000000","user_id":7}}}
                """, TelegramUpdateDto.class);
        TelegramUpdateDto callback = json.readValue("""
                {"update_id":11,"callback_query":{"id":"cb-1","from":{"id":7},"data":"form:confirm",
                "message":{"message_id":4,"chat":{"id":7}}}}
                """, TelegramUpdateDto.class);

        assertThat(contact.message().contact().phoneNumber()).isEqualTo("+77010000000");
        assertThat(callback.callbackQuery().data()).isEqualTo("form:confirm");
        assertThat(callback.callbackQuery().message().chat().id()).isEqualTo(7L);
    }
}
