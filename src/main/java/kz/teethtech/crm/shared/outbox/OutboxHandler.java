package kz.teethtech.crm.shared.outbox;public interface OutboxHandler{boolean supports(String eventType);void handle(OutboxEvent event)throws Exception;}
