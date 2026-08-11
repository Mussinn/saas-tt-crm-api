package kz.teethtech.crm.domain.chat.exception;

import org.springframework.security.access.AccessDeniedException;

public class ChatAccessDeniedException extends AccessDeniedException {
    public ChatAccessDeniedException() { super("Пользователь не является участником чата"); }
}
