package kz.teethtech.crm.domain.integration.repository;

import kz.teethtech.crm.domain.integration.entity.TelegramBotSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramBotSettingsRepository extends JpaRepository<TelegramBotSettings, Short> {}

