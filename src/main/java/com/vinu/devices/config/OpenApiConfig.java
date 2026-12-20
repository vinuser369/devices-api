package com.vinu.devices.config;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds the API description and the error format to the Swagger documentation. */
@Configuration
class OpenApiConfig {

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Devices API")
                .version("v1")
                .description("API for persisting and managing device resources"));
    }

    /** Documents the body of every error response, so the controller only has to describe when it happens. */
    @Bean
    OpenApiCustomizer errorResponses() {
        Content content = new Content().addMediaType(
                org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                new MediaType().schema(new io.swagger.v3.oas.models.media.Schema<>().$ref("Error")));

        return openApi -> {
            ModelConverters.getInstance(true).read(ErrorBody.class).forEach(openApi.getComponents()::addSchemas);
            openApi.getPaths().values().stream()
                    .flatMap(path -> path.readOperations().stream())
                    .flatMap(operation -> operation.getResponses().entrySet().stream())
                    .filter(response -> response.getKey().startsWith("4"))
                    .forEach(response -> response.getValue().setContent(content));
        };
    }

    /** Only describes the error format for the documentation. The real errors are Spring's ProblemDetail. */
    @Schema(name = "Error")
    private record ErrorBody(
            @Schema(example = "Bad Request") String title,
            @Schema(example = "400") int status,
            @Schema(example = "The request has invalid fields") String detail,
            @Schema(description = "Only sent for invalid fields: what is wrong with each one") Map<String, String> errors) {
    }
}
