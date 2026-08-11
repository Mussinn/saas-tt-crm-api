package kz.teethtech.crm.domain.integration.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramUpdateDto(@JsonProperty("update_id") Long updateId, TelegramMessageDto message,
                                @JsonProperty("callback_query") TelegramCallbackQueryDto callbackQuery) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TelegramMessageDto(@JsonProperty("message_id") Long messageId, Long date, String text,
                                     TelegramUserDto from, TelegramChatDto chat, TelegramContactDto contact) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TelegramUserDto(Long id,
                                  @JsonProperty("first_name") String firstName,
                                  @JsonProperty("last_name") String lastName,
                                  String username) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TelegramChatDto(Long id, String type) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TelegramContactDto(@JsonProperty("phone_number") String phoneNumber,
                                     @JsonProperty("user_id") Long userId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TelegramCallbackQueryDto(String id, TelegramUserDto from,
                                           TelegramMessageDto message, String data) {}
}
