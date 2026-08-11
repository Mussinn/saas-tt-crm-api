package kz.teethtech.crm.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "Bearer Authentication";

    @Bean
    OpenAPI teethTechOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TeethTech CRM API")
                        .version("v1")
                        .description("Контракт backend для frontend TeethTech CRM. Все даты передаются в ISO-8601, " +
                                "UUID — строкой. Защищённые методы требуют заголовок `Authorization: Bearer <JWT>`."))
                .components(new Components().addSecuritySchemes(BEARER_AUTH,
                        new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                        .addSecuritySchemes("Integration API Key", new SecurityScheme()
                                .name("X-Integration-Key")
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }

    @Bean
    OpenApiCustomizer commonApiResponses() {
        Map<String, String> responses = new LinkedHashMap<>();
        responses.put("400", "Некорректные параметры или тело запроса");
        responses.put("401", "JWT отсутствует, истёк или недействителен");
        responses.put("403", "У пользователя недостаточно прав");
        responses.put("404", "Запрошенная сущность не найдена");
        responses.put("409", "Операция конфликтует с текущим состоянием данных");
        responses.put("500", "Непредвиденная ошибка сервера");

        return openApi -> openApi.getPaths().forEach((url, path) -> path.readOperations().forEach(operation -> {
            responses.forEach((code, description) -> {
                if (!operation.getResponses().containsKey(code)) {
                    operation.getResponses().addApiResponse(code, new ApiResponse().description(description));
                }
            });
            operation.getResponses().forEach((code, response) -> {
                if (response.getDescription() == null || response.getDescription().isBlank()
                        || "OK".equals(response.getDescription())) {
                    response.setDescription(successDescription(code));
                }
            });
            if (operation.getDescription() == null || operation.getDescription().isBlank()) {
                operation.setDescription("Выполняет операцию «" + operation.getSummary() + "». " +
                        "Точный формат данных указан в схемах запроса и ответа ниже.");
            }
            if (url.endsWith("/auth/login")) {
                operation.setSecurity(java.util.List.of());
            }
        }));
    }

    @Bean
    OperationCustomizer endpointDocumentationCustomizer() {
        return (operation, handlerMethod) -> {
            appendAccessRules(operation, handlerMethod);
            if (operation.getParameters() != null) {
                operation.getParameters().forEach(parameter -> {
                    if (parameter.getDescription() == null || parameter.getDescription().isBlank()) {
                        parameter.setDescription(parameterDescription(parameter.getName()));
                    }
                });
            }
            return operation;
        };
    }

    private void appendAccessRules(io.swagger.v3.oas.models.Operation operation, HandlerMethod method) {
        if (method.getBeanType().getSimpleName().equals("AuthController")) return;
        PreAuthorize authorization = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), PreAuthorize.class);
        if (authorization == null) {
            authorization = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), PreAuthorize.class);
        }
        String access = authorization == null
                ? "Любой авторизованный пользователь"
                : authorization.value().replace("hasAnyRole", "роли").replace("hasRole", "роль");
        String description = operation.getDescription() == null ? "" : operation.getDescription();
        if (!description.contains("Доступ:")) {
            operation.setDescription(description + "\n\n**Доступ:** " + access + ".");
        }
    }

    private String parameterDescription(String name) {
        if (name == null) return "Параметр запроса";
        return switch (name) {
            case "id" -> "UUID запрашиваемой сущности";
            case "taskId" -> "UUID производственной задачи";
            case "orderId" -> "UUID заказа";
            case "userId" -> "UUID сотрудника";
            case "workTypeId" -> "UUID вида работы";
            case "statusId", "nextStatusId" -> "UUID статуса workflow";
            case "nomenclatureId" -> "UUID позиции складской номенклатуры";
            case "attachmentId" -> "UUID вложения";
            case "code" -> "Стабильный уникальный код правила";
            case "page" -> "Номер страницы, начиная с 0";
            case "size" -> "Количество элементов на странице";
            case "limit" -> "Максимальное количество элементов в ответе";
            case "year" -> "Год календаря в формате YYYY";
            case "month" -> "Номер месяца от 1 до 12";
            case "start" -> "Начало периода в ISO-8601 с часовым поясом";
            case "end" -> "Конец периода в ISO-8601 с часовым поясом";
            case "search" -> "Необязательная строка поиска";
            default -> "Параметр " + name;
        };
    }

    private String successDescription(String code) {
        return switch (code) {
            case "201" -> "Сущность успешно создана";
            case "202" -> "Запрос принят в обработку";
            case "204" -> "Операция выполнена, тело ответа отсутствует";
            default -> "Операция выполнена успешно";
        };
    }
}
