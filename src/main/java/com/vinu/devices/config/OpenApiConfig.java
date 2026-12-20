package com.vinu.devices.config;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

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

    /** Documents the error responses in one place, so the controller only has to describe when a 4xx happens. */
    @Bean
    OpenApiCustomizer errorResponses() {
        return openApi -> {
            ModelConverters.getInstance(true).read(ErrorBody.class).forEach(openApi.getComponents()::addSchemas);
            openApi.getPaths().values().stream()
                    .flatMap(path -> path.readOperations().stream())
                    .forEach(OpenApiConfig::describeErrors);
        };
    }

    private static void describeErrors(Operation operation) {
        operation.getResponses().addApiResponse("500", new ApiResponse()
                .description("Unexpected error. The details are only in the logs"));

        operation.getResponses().forEach((status, response) -> {
            if (status.startsWith("4") || status.startsWith("5")) {
                response.setContent(new Content().addMediaType(
                        org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        new MediaType()
                                .schema(new io.swagger.v3.oas.models.media.Schema<>().$ref("Error"))
                                .example(example(status, response, operation))));
            }
        });
    }

    /** The messages are copies of the real ones, so clients see what they will get. */
    private static Map<String, Object> example(String status, ApiResponse response, Operation operation) {
        return switch (status) {
            case "400" -> invalidRequestExample(operation);
            case "404" -> example(404, "Device 123e4567-e89b-12d3-a456-426614174000 was not found");
            case "409" -> example(409, "The device was changed by another request. Fetch it again and retry.");
            case "500" -> example(500, "Something went wrong. Please try again later.");
            default -> example(Integer.parseInt(status), response.getDescription());
        };
    }

    /** What can be wrong depends on the endpoint: a field in the body, the ID in the path, or a list parameter. */
    private static Map<String, Object> invalidRequestExample(Operation operation) {
        if (operation.getRequestBody() != null) {
            Map<String, Object> example = example(400, "The request has invalid fields");
            example.put("errors", Map.of("name", "must not be blank"));
            return example;
        }
        if (operation.getParameters().stream().anyMatch(parameter -> "path".equals(parameter.getIn()))) {
            return example(400, "Failed to convert 'id' with value: 'abc'");
        }
        Map<String, Object> example = example(400, "The request has invalid parameters");
        example.put("errors", Map.of("page", "must be greater than or equal to 0"));
        return example;
    }

    private static Map<String, Object> example(int status, String detail) {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("title", HttpStatus.valueOf(status).getReasonPhrase());
        example.put("status", status);
        example.put("detail", detail);
        return example;
    }

    /** Only describes the error format for the documentation. The real errors are Spring's ProblemDetail. */
    @Schema(name = "Error")
    private record ErrorBody(
            @Schema(example = "Bad Request") String title,
            @Schema(example = "400") int status,
            @Schema(example = "The request has invalid fields") String detail,
            @Schema(description = "Only sent for invalid fields or parameters: what is wrong with each one")
            Map<String, String> errors) {
    }
}
