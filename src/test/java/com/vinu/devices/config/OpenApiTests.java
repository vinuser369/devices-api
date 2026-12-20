package com.vinu.devices.config;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vinu.devices.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Checks the part of the Swagger documentation that is added by our own code. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiTests {

    @Autowired
    private MockMvc mockMvc;

    /** Without our configuration, the documentation would not show what an error looks like. */
    @Test
    void documentsTheErrorFormat() throws Exception {
        String notFound = "$.paths['/api/v1/devices/{id}'].get.responses['404'].content['application/problem+json']";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(notFound + ".schema.$ref").value("#/components/schemas/Error"))
                .andExpect(jsonPath("$.components.schemas.Error.properties.detail").exists());
    }

    /** A 500 can happen on every endpoint, so it is added to all of them in one place. */
    @Test
    void documentsUnexpectedErrorsOnEveryEndpoint() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths.*.*.responses['500'].content['application/problem+json'].example.status")
                        .value(contains(500, 500, 500, 500, 500, 500)));
    }

    /** With only the general example, a 404 would be documented as a "Bad Request" with status 400. */
    @ParameterizedTest
    @CsvSource({"404, Not Found", "409, Conflict", "500, Internal Server Error"})
    void showsAnExampleThatMatchesTheStatus(int status, String title) throws Exception {
        String example = "$.paths['/api/v1/devices/{id}'].delete.responses['" + status + "']"
                + ".content['application/problem+json'].example";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath(example + ".status").value(status))
                .andExpect(jsonPath(example + ".title").value(title));
    }

    /** What can be wrong depends on the endpoint, so one general example would not fit all of them. */
    @Test
    void showsAnInvalidRequestExampleThatFitsTheEndpoint() throws Exception {
        String example = ".responses['400'].content['application/problem+json'].example";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/v1/devices'].post" + example + ".errors.name")
                        .value("must not be blank"))
                .andExpect(jsonPath("$.paths['/api/v1/devices'].get" + example + ".errors.page")
                        .value("must be greater than or equal to 0"))
                .andExpect(jsonPath("$.paths['/api/v1/devices/{id}'].get" + example + ".detail")
                        .value("Failed to convert 'id' with value: 'abc'"));
    }
}
