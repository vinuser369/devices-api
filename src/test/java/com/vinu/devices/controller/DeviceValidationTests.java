package com.vinu.devices.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vinu.devices.TestcontainersConfiguration;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.repository.DeviceRepository;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Checks that invalid requests are rejected with a 400 and change nothing. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DeviceValidationTests {

    private static final String DEVICES = "/api/v1/devices";
    private static final Instant CREATED = Instant.parse("2026-01-15T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeviceRepository repository;

    private Device device;

    /** Every test starts with one device, to check that rejected requests do not change it. */
    @BeforeEach
    void saveOneDevice() {
        repository.deleteAllInBatch();
        device = repository.saveAndFlush(new Device("Pixel 9", "Google", DeviceState.AVAILABLE, CREATED));
    }

    /** All errors are reported at once. The state is not one of them, because it has a default. */
    @Test
    void reportsAllMissingFieldsOnCreate() throws Exception {
        send(post(DEVICES), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The request has invalid fields"))
                .andExpect(jsonPath("$.errors.name").value("must not be blank"))
                .andExpect(jsonPath("$.errors.brand").value("must not be blank"));

        assertThat(repository.count()).isEqualTo(1);
    }

    /** Unlike on create, the state is required here. */
    @Test
    void requiresAllFieldsOnFullUpdate() throws Exception {
        send(put(DEVICES + "/{id}", device.getId()), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("must not be blank"))
                .andExpect(jsonPath("$.errors.brand").value("must not be blank"))
                .andExpect(jsonPath("$.errors.state").value("must not be null"));

        assertDeviceIsUnchanged();
    }

    /** A value may be left out, but if it is sent it must not be blank. The last value is a wide Unicode space. */
    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\\u2003"})
    void rejectsBlankValuesOnPartialUpdate(String blank) throws Exception {
        send(patch(DEVICES + "/{id}", device.getId()), """
                {"name": "%s", "brand": "%s"}
                """.formatted(blank, blank))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("must not be blank"))
                .andExpect(jsonPath("$.errors.brand").value("must not be blank"));

        assertDeviceIsUnchanged();
    }

    /** PostgreSQL cannot store a null character or half an emoji, so they must not reach the database. */
    @ParameterizedTest
    @ValueSource(strings = {"x\\u0000y", "x\\ud800y"})
    void rejectsCharactersThatCannotBeStored(String text) throws Exception {
        String body = """
                {"name": "%s", "brand": "%s", "state": "available"}
                """.formatted(text, text);

        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
                post(DEVICES), put(DEVICES + "/{id}", device.getId()), patch(DEVICES + "/{id}", device.getId())}) {
            send(request, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.name").value("must not contain invalid characters"))
                    .andExpect(jsonPath("$.errors.brand").value("must not contain invalid characters"));
        }

        assertThat(repository.count()).isEqualTo(1);
        assertDeviceIsUnchanged();
    }

    /** The filter is sent to the database as well, so the same rule applies. */
    @Test
    void rejectsABrandFilterThatCannotBeStored() throws Exception {
        mockMvc.perform(get(DEVICES).param("brand", "x\0y"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.brand").value("must not contain invalid characters"));
    }

    /** The rules must not reject normal text in other languages, or complete emoji. */
    @Test
    void acceptsAccentsAndEmoji() throws Exception {
        send(post(DEVICES), """
                {"name": "Téléphone 📱", "brand": "小米"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Téléphone 📱"));

        mockMvc.perform(get(DEVICES).param("brand", "小米"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Téléphone 📱"));
    }

    /** 255 characters is the size of the database columns, so 255 is accepted and 256 is not. */
    @Test
    void limitsTheLengthOfNameAndBrand() throws Exception {
        String longest = "x".repeat(255);
        String tooLong = "x".repeat(256);
        String body = """
                {"name": "%s", "brand": "%s", "state": "available"}
                """;

        send(post(DEVICES), body.formatted(longest, longest)).andExpect(status().isCreated());
        send(post(DEVICES), body.formatted(tooLong, tooLong))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.brand").exists());
        send(patch(DEVICES + "/{id}", device.getId()), body.formatted(tooLong, tooLong))
                .andExpect(status().isBadRequest());
    }

    /** Applies to creating, full updates and partial updates. */
    @Test
    void rejectsACreationTimeFromTheClient() throws Exception {
        String body = """
                {"name": "Pixel 10", "brand": "Google", "state": "available", "creationTime": "2020-01-01T00:00:00Z"}
                """;

        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
                post(DEVICES), put(DEVICES + "/{id}", device.getId()), patch(DEVICES + "/{id}", device.getId())}) {
            send(request, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.creationTime").value("is set by the server and cannot be sent"));
        }

        assertThat(repository.count()).isEqualTo(1);
        assertDeviceIsUnchanged();
    }

    /** Covers an unknown state, broken JSON and an empty body. */
    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": \"Pixel 10\", \"brand\": \"Google\", \"state\": \"broken\"}",
            "{not json",
            ""})
    void rejectsABodyThatCannotBeRead(String body) throws Exception {
        send(post(DEVICES), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    /** This is an invalid request, so it is a 400 and not a 404. */
    @Test
    void rejectsAnIdThatIsNotAUuid() throws Exception {
        send(patch(DEVICES + "/{id}", "123"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    /** The number is a valid int, but the number of rows to skip would not be. */
    @Test
    void rejectsAPageNumberThatIsTooLarge() throws Exception {
        mockMvc.perform(get(DEVICES).param("page", "2147483647").param("size", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The page number is too large"));
    }

    /** The response names the parameter that is wrong. */
    @ParameterizedTest
    @CsvSource({"page, -1, 0", "size, 0, 1", "size, -5, 1"})
    void rejectsAPageOrSizeThatIsTooSmall(String parameter, String value, int minimum) throws Exception {
        mockMvc.perform(get(DEVICES).param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + parameter).value("must be greater than or equal to " + minimum));
    }

    /** The last value is one more than the largest int. */
    @ParameterizedTest
    @CsvSource({"page, x", "size, abc", "page, 2147483648"})
    void rejectsAPageOrSizeThatIsNotANumber(String parameter, String value) throws Exception {
        mockMvc.perform(get(DEVICES).param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    /** The message names the field, unless the JSON itself is broken. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "{\"state\": 1}                 | Invalid value for field: state",
            "{\"state\": \"broken\"}        | Invalid value for field: state",
            "{\"stat\": \"in-use\"}         | Unknown field: stat",
            "{not json                     | The request body is missing or is not valid JSON"})
    void explainsWhatIsWrongWithTheBody(String body, String detail) throws Exception {
        send(patch(DEVICES + "/{id}", device.getId()), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(detail));

        assertDeviceIsUnchanged();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void assertDeviceIsUnchanged() {
        Device saved = repository.findById(device.getId()).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Pixel 9");
        assertThat(saved.getBrand()).isEqualTo("Google");
        assertThat(saved.getState()).isEqualTo(DeviceState.AVAILABLE);
        assertThat(saved.getCreationTime()).isEqualTo(CREATED);
    }
}
