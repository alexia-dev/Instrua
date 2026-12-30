package com.instrua.commercial;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Regression test using Spring's OSS MVC/JPA stack with the CI PostgreSQL instance. */
@SpringBootTest
@AutoConfigureMockMvc
class TenantLoginIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    private static final String PASSWORD = "DemoPassword123!";
    private String body(Object data) throws Exception { return json.writeValueAsString(data); }
    private JsonNode payload(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }
    private JsonNode createClinic(String tag) throws Exception {
        String email = "owner-" + tag + "@example.invalid";
        return payload(mvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("ownerName","Dono ficticio","email",email,
                    "password",PASSWORD,"companyName","Clinica ficticia " + tag,
                    "companySlug","test-" + tag,"companyEmail",email,"timezone","America/Sao_Paulo"))))
                .andExpect(status().isCreated()).andReturn());
    }
    private String login(String tag) throws Exception {
        JsonNode authenticated = payload(mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("email","owner-" + tag + "@example.invalid","password",PASSWORD))))
                .andExpect(status().isOk()).andReturn());
        String token = authenticated.path("accessToken").asText();
        assertFalse(token.isBlank());
        return "Bearer " + token;
    }

    @Test
    void loginRestoresMembershipAndTwoOwnersCannotCrossTenants() throws Exception {
        String a = UUID.randomUUID().toString().substring(0, 12);
        String b = UUID.randomUUID().toString().substring(0, 12);
        String companyA = createClinic(a).path("company").path("id").asText();
        String companyB = createClinic(b).path("company").path("id").asText();
        assertFalse(companyA.isBlank());
        assertNotEquals(companyA, companyB);

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("email","owner-" + a + "@example.invalid","password","incorrect"))))
                .andExpect(status().is4xxClientError());

        String ownerA = login(a), ownerB = login(b);
        String baseA = "/api/v1/companies/" + companyA;
        String baseB = "/api/v1/companies/" + companyB;
        mvc.perform(get("/api/v1/companies").header("Authorization",ownerA))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(companyA));
        mvc.perform(post(baseA + "/clients").header("Authorization",ownerA)
                .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("name","Pessoa ficticia A"))))
                .andExpect(status().isCreated());
        mvc.perform(get(baseA + "/clients").header("Authorization",login(a)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Pessoa ficticia A"));

        mvc.perform(get(baseA + "/clients").header("Authorization",ownerB))
                .andExpect(status().isNotFound());
        mvc.perform(post(baseA + "/clients").header("Authorization",ownerB)
                .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("name","Tentativa cruzada"))))
                .andExpect(status().isNotFound());
        mvc.perform(get(baseB + "/clients").header("Authorization",ownerB))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }
}
