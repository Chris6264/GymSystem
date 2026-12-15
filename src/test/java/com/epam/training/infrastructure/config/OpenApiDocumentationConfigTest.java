package com.epam.training.infrastructure.config;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OpenApiDocumentationConfigTest {
    private final OpenApiDocumentationConfig config=new OpenApiDocumentationConfig();
    @Test void registersComponentsWhenSpecificationHasNoPathsOrComponents() {
        var doc=new OpenAPI(); config.gymOpenApiCustomizer().customise(doc);
        var components=doc.getComponents(); assertNotNull(components); assertEquals(6,components.getResponses().size());
        assertTrue(components.getSchemas().containsKey("ApiProblem")); assertTrue(components.getHeaders().containsKey("TransactionId"));
    }
    @Test void addsHeaderOnlyToApiResponsesAndDoesNotMutateReferenceObjects() {
        var success=new ApiResponse().description("Success"); var unauthorized=new ApiResponse().$ref("#/components/responses/Unauthorized"); var docsResponse=new ApiResponse().description("Documentation");
        var apiOperation=new Operation().responses(new ApiResponses().addApiResponse("200",success).addApiResponse("401",unauthorized));
        var docsOperation=new Operation().responses(new ApiResponses().addApiResponse("200",docsResponse));
        var openApi=new OpenAPI().components(new Components()).paths(new Paths().addPathItem("/api/example",new PathItem().get(apiOperation)).addPathItem("/v3/api-docs",new PathItem().get(docsOperation)).addPathItem("/api/empty",new PathItem().get(new Operation())));
        config.gymOpenApiCustomizer().customise(openApi);
        assertEquals("#/components/headers/TransactionId",success.getHeaders().get("X-Transaction-Id").get$ref());
        assertTrue(unauthorized.getHeaders()==null||unauthorized.getHeaders().isEmpty()); assertTrue(docsResponse.getHeaders()==null||docsResponse.getHeaders().isEmpty());
        assertNotNull(openApi.getComponents().getResponses().get("Unauthorized").getHeaders().get("WWW-Authenticate"));
    }
}
