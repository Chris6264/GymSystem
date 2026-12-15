package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

/** Checks generated contract rather than merely asserting that the Swagger HTML loads. */
class OpenApiIntegrationTest extends AbstractRestIntegrationTest {
    private static final Map<String, Set<String>> OPERATIONS=Map.ofEntries(
            Map.entry("/api/auth/login",Set.of("get")), Map.entry("/api/auth/password",Set.of("put")),
            Map.entry("/api/trainees",Set.of("post")), Map.entry("/api/trainees/{username}",Set.of("get","put","delete")),
            Map.entry("/api/trainees/{username}/status",Set.of("patch")), Map.entry("/api/trainees/{username}/trainers",Set.of("put")),
            Map.entry("/api/trainees/{username}/unassigned-trainers",Set.of("get")), Map.entry("/api/trainees/{username}/trainings",Set.of("get")),
            Map.entry("/api/trainers",Set.of("post")), Map.entry("/api/trainers/{username}",Set.of("get","put")),
            Map.entry("/api/trainers/{username}/status",Set.of("patch")), Map.entry("/api/trainers/{username}/trainings",Set.of("get")),
            Map.entry("/api/trainings",Set.of("post")), Map.entry("/api/training-types",Set.of("get")));
    private static final Set<String> HTTP_METHODS=Set.of("get","post","put","delete","patch","head","options","trace");
    private JsonNode specification() throws Exception { return body(call("GET","/v3/api-docs",null,null,200)); }
    private JsonNode operation(JsonNode doc,String path,String method) { return doc.path("paths").path(path).path(method); }
    private JsonNode resolve(JsonNode doc,JsonNode node) {
        if (!node.has("$ref")) return node;
        String ref=node.path("$ref").asText(); assertTrue(ref.startsWith("#/"),"Unexpected external reference");
        var target=doc.at(ref.substring(1)); assertFalse(target.isMissingNode(),"Unresolved reference: "+ref); return target;
    }
    private void verifyRefs(JsonNode doc,JsonNode node) {
        if(node.isObject() && node.has("$ref")) resolve(doc,node);
        node.forEach(child->verifyRefs(doc,child));
    }
    @Test void allSeventeenOperationsAreGeneratedWithoutDocumentationEndpoints() throws Exception {
        var doc=specification(); assertEquals("Gym System API",doc.path("info").path("title").asText());
        assertEquals("3.0.0",doc.path("info").path("version").asText());
        var actual=new LinkedHashMap<String,Set<String>>();
        for(var entry:doc.path("paths").properties()) {
            var methods=new HashSet<String>(); for(var method:entry.getValue().properties()) if(HTTP_METHODS.contains(method.getKey())) methods.add(method.getKey());
            if(!methods.isEmpty()) actual.put(entry.getKey(),methods);
        }
        assertEquals(OPERATIONS,actual); assertEquals(17,actual.values().stream().mapToInt(Set::size).sum());
    }
    @Test void exactlyFifteenOperationsRequireBasicAuthenticationAndNoInternalDtoLeaks() throws Exception {
        var doc=specification(); var basic=doc.path("components").path("securitySchemes").path("basicAuth");
        assertEquals("http",basic.path("type").asText()); assertEquals("basic",basic.path("scheme").asText());
        int protectedCount=0;
        for(var entry:OPERATIONS.entrySet()) for(String method:entry.getValue()) {
            var op=operation(doc,entry.getKey(),method); boolean publicRegistration=method.equals("post")&&Set.of("/api/trainers","/api/trainees").contains(entry.getKey());
            var security=op.has("security")?op.path("security"):doc.path("security");
            boolean requiresBasic=false; for(var requirement:security) if(requirement.has("basicAuth")) requiresBasic=true;
            assertEquals(!publicRegistration,requiresBasic,method+" "+entry.getKey()); if(requiresBasic) protectedCount++;
            for(var parameter:op.path("parameters")) assertFalse(Set.of("password","request","authenticationRequest").contains(resolve(doc,parameter).path("name").asText()));
            assertFalse(op.toString().contains("#/components/schemas/AuthenticationRequest"));
        }
        assertEquals(15,protectedCount);
    }
    @Test void reusableErrorResponsesAndAllTransactionHeaderReferencesResolve() throws Exception {
        var doc=specification(); var components=doc.path("components");
        for(String name:List.of("BadRequest","Unauthorized","Forbidden","NotFound","Conflict","InternalServerError")) {
            var response=components.path("responses").path(name); assertFalse(response.isMissingNode(),name);
            assertEquals("#/components/schemas/ApiProblem",response.path("content").path("application/problem+json").path("schema").path("$ref").asText());
            assertEquals("#/components/headers/TransactionId",response.path("headers").path("X-Transaction-Id").path("$ref").asText());
        }
        assertTrue(components.path("responses").path("Unauthorized").path("headers").has("WWW-Authenticate"));
        assertEquals("uuid",components.path("headers").path("TransactionId").path("schema").path("format").asText());
        assertTrue(components.path("schemas").path("ApiProblem").path("properties").has("errors"));
        for(var entry:OPERATIONS.entrySet()) for(String method:entry.getValue()) {
            var responses=operation(doc,entry.getKey(),method).path("responses"); assertTrue(responses.has("200")); assertTrue(responses.has("500"));
            for(var response:responses.properties()) assertTrue(resolve(doc,response.getValue()).path("headers").has("X-Transaction-Id"),method+" "+entry.getKey()+" "+response.getKey());
        }
        verifyRefs(doc,doc);
    }
    @Test void successfulCatalogResponseIsAnArrayAndPasswordChangeHasNoResponseBody() throws Exception {
        var doc=specification(); var response=resolve(doc,operation(doc,"/api/training-types","get").path("responses").path("200"));
        var content=response.path("content"); assertFalse(content.isEmpty());
        var schema=resolve(doc,content.properties().iterator().next().getValue().path("schema"));
        assertTrue(schema.path("type").asText().equals("array") || (schema.path("type").isArray() && schema.path("type").size()==1 && schema.path("type").get(0).asText().equals("array"))); var item=resolve(doc,schema.path("items"));
        assertTrue(item.path("properties").has("trainingTypeId")); assertTrue(item.path("properties").has("trainingTypeName"));
        var password=operation(doc,"/api/auth/password","put");
        assertTrue(resolve(doc,password.path("responses").path("200")).path("content").isEmpty());
        var request=resolve(doc,password.path("requestBody")); var payload=resolve(doc,request.path("content").path("application/json").path("schema"));
        assertTrue(payload.path("properties").has("newPassword")); assertFalse(payload.path("properties").has("username"));
    }
    @Test void searchFiltersAreOptionalQueryParametersNotRequestBodies() throws Exception {
        var doc=specification();
        for(String role:List.of("trainees","trainers")) {
            var op=operation(doc,"/api/"+role+"/{username}/trainings","get"); assertFalse(op.hasNonNull("requestBody"));
            var names=new HashSet<String>();
            for(var paramNode:op.path("parameters")) {
                var param=resolve(doc,paramNode); String name=param.path("name").asText(); names.add(name);
                if(name.equals("username")) { assertEquals("path",param.path("in").asText()); assertTrue(param.path("required").asBoolean()); }
                else { assertEquals("query",param.path("in").asText()); assertFalse(param.path("required").asBoolean()); }
            }
            assertEquals(role.equals("trainees")?Set.of("username","fromDate","toDate","trainerName","trainingTypeId"):Set.of("username","fromDate","toDate","traineeName"),names);
        }
    }
}
