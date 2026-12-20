package com.vinu.devices.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vinu.devices.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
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
}
