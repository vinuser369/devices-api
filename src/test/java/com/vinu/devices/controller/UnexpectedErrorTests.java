package com.vinu.devices.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vinu.devices.service.DeviceService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Checks that clients get a general message, without internal details, when something breaks. */
@WebMvcTest(DeviceController.class)
class UnexpectedErrorTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeviceService service;

    /** The exact message is checked, so the text of the exception cannot be part of it. */
    @Test
    void hidesTheDetailsOfUnexpectedErrors() throws Exception {
        when(service.get(any())).thenThrow(new IllegalStateException("secret database details"));

        mockMvc.perform(get("/api/v1/devices/{id}", UUID.randomUUID()))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("Something went wrong. Please try again later."));
    }
}
