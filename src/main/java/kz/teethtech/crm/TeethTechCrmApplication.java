package kz.teethtech.crm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.event.EventListener;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import kz.teethtech.crm.shared.repository.SoftDeleteJpaRepository;

@SpringBootApplication
@EnableCaching
@EnableJpaRepositories(basePackages = "kz.teethtech.crm", repositoryBaseClass = SoftDeleteJpaRepository.class)
public class TeethTechCrmApplication {

    public static void main(String[] args) {
        // Этот вывод отработает мгновенно, до старта тяжелого контекста Spring
        System.out.println("\n>>> НАПОМИНАНИЕ ДЛЯ ЗАПУСКА ЛОКАЛЬНОЙ ИНФРАСТРУКТУРЫ:");
        System.out.println("docker compose up -d postgres-db redis-cache minio-storage minio-init-buckets\n");

        SpringApplication.run(TeethTechCrmApplication.class, args);
    }

    // Этот метод сработает АВТОМАТИЧЕСКИ, когда приложение полностью поднимется
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        System.out.println("\n=================================================");
        System.out.println("🚀 Приложение TeethTech CRM успешно запущено!");
        System.out.println("🔗 Swagger UI доступен по ссылке:");
        System.out.println("http://localhost:8081/api/v1/swagger-ui/index.html#/");
        System.out.println("docker compose up -d redis-cache minio-storage minio-init-buckets");
        System.out.println("=================================================\n");
    }
}
