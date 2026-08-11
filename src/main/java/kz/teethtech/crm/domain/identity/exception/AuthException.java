package kz.teethtech.crm.domain.identity.exception;

public class AuthException extends RuntimeException {
    public AuthException(String userName) {
        super("Полнователь с именем " + userName + " заблокирован");
    }
}
