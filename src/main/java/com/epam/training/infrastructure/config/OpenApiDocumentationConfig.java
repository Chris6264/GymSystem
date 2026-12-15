package com.epam.training.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiDocumentationConfig {

    private static final String TRANSACTION_HEADER = "X-Transaction-Id";
    private static final String PROBLEM_SCHEMA = "#/components/schemas/ApiProblem";
    private static final String TRANSACTION_REF = "#/components/headers/TransactionId";

    @Bean
    public OpenApiCustomizer gymOpenApiCustomizer() {
        return openApi -> {
            Components components = openApi.getComponents();

            if (components == null) {
                components = new Components();
                openApi.setComponents(components);
            }

            registerSchemas(components);
            registerHeaders(components);
            registerResponses(components);

            if (openApi.getPaths() == null) return;

            openApi.getPaths().forEach((path, pathItem) -> {
                if (!path.startsWith("/api/")) return;

                pathItem.readOperations().forEach(operation -> {
                    if (operation.getResponses() == null) return;

                    operation.getResponses().values().forEach(response -> {
                        if (response.get$ref() == null) addTransactionHeader(response);
                    });
                });
            });
        };
    }

    private void registerSchemas(Components components) {
        ObjectSchema problem = new ObjectSchema();

        problem.addProperty("type", new StringSchema().format("uri"));
        problem.addProperty("title", new StringSchema().example("Bad Request"));
        problem.addProperty("status", new IntegerSchema().example(400));
        problem.addProperty("detail", new StringSchema().example("One or more fields are invalid"));
        problem.addProperty("instance", new StringSchema().format("uri"));

        ObjectSchema errors = new ObjectSchema();
        errors.setAdditionalProperties(new ArraySchema().items(new StringSchema()));
        problem.addProperty("errors", errors);

        components.addSchemas("ApiProblem", problem);
    }

    private void registerHeaders(Components components) {
        components.addHeaders("TransactionId", new Header()
                .description("Unique transaction identifier used to correlate application logs")
                .schema(new StringSchema().format("uuid")));
    }

    private void registerResponses(Components components) {
        components.addResponses("BadRequest", problemResponse("Invalid request data"));
        components.addResponses("Forbidden", problemResponse("Access to this resource is not allowed"));
        components.addResponses("NotFound", problemResponse("Requested resource not found"));
        components.addResponses("Conflict", problemResponse("Resource state conflict"));
        components.addResponses("InternalServerError", problemResponse("Unexpected server error"));

        ApiResponse unauthorized = problemResponse("Invalid or missing credentials");
        unauthorized.addHeaderObject("WWW-Authenticate", new Header()
                .description("HTTP Basic authentication challenge")
                .schema(new StringSchema()));

        components.addResponses("Unauthorized", unauthorized);
    }

    private ApiResponse problemResponse(String description) {
        ApiResponse response = new ApiResponse().description(description)
                .content(new Content().addMediaType("application/problem+json",
                        new MediaType().schema(new Schema<>().$ref(PROBLEM_SCHEMA))));

        addTransactionHeader(response);
        return response;
    }

    private void addTransactionHeader(ApiResponse response) {
        response.addHeaderObject(TRANSACTION_HEADER, new Header().$ref(TRANSACTION_REF));
    }
}