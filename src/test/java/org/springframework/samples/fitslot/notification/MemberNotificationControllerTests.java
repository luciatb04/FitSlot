package org.springframework.samples.fitslot.notification;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@ExtendWith(MockitoExtension.class)
class MemberNotificationControllerTests {

    @Mock
    private MemberNotificationService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new MemberNotificationController(service))
                .setMessageConverters(
                        new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void shouldReturnInstructorChangeNotifications() throws Exception {
        MemberNotificationResponse notification =
                new MemberNotificationResponse(
                        200,
                        90,
                        "Yoga",
                        LocalDate.of(2027, 1, 3),
                        LocalTime.of(10, 0),
                        "James Carter",
                        "Helen Leary",
                        "The instructor for Yoga has changed from James Carter to Helen Leary.",
                        LocalDateTime.of(2026, 12, 25, 15, 0),
                        false);
        when(service.getMyNotifications())
                .thenReturn(List.of(notification));

        mockMvc.perform(get("/api/v1/members/me/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(200))
                .andExpect(jsonPath("$[0].className").value("Yoga"))
                .andExpect(jsonPath("$[0].previousInstructorName")
                        .value("James Carter"))
                .andExpect(jsonPath("$[0].newInstructorName")
                        .value("Helen Leary"))
                .andExpect(jsonPath("$[0].message").value(
                        "The instructor for Yoga has changed from James Carter to Helen Leary."))
                .andExpect(jsonPath("$[0].read").value(false));

        verify(service).getMyNotifications();
    }

    @Test
    void shouldMarkAnInstructorChangeNotificationAsRead() throws Exception {
        mockMvc.perform(
                patch("/api/v1/members/me/notifications/200/read"))
                .andExpect(status().isNoContent());

        verify(service).markAsRead(200);
    }
}
