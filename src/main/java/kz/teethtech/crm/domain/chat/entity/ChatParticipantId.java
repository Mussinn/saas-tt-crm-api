package kz.teethtech.crm.domain.chat.entity;

import lombok.*;
import java.io.Serializable;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
public class ChatParticipantId implements Serializable {
    private UUID conversation;
    private UUID user;
}
