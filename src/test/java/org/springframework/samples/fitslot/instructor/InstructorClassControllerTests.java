package org.springframework.samples.fitslot.instructor;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.samples.fitslot.classes.ClassSessionStatus;
import org.springframework.samples.fitslot.classes.ReservationStatus;
import org.springframework.samples.fitslot.classes.Room;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class InstructorClassControllerTests {

    private static final String URL = "/api/v1/instructors/me/classes";

    @Mock
    private InstructorClassService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new InstructorClassController(service))
                .setMessageConverters(
                        new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void shouldReturnClassesWithDateAndStatusFilters() throws Exception {
        LocalDate date = LocalDate.of(2027, 1, 10);
        InstructorClassResponse response = new InstructorClassResponse(
                110,
                "Yoga",
                date,
                LocalTime.of(10, 0),
                LocalTime.of(11, 0),
                new ClassLocationResponse(
                        "Test Gym",
                        "Test Address",
                        Room.CLASS_ROOM_1),
                ClassSessionStatus.UPCOMING,
                10,
                4,
                2,
                6);
        when(service.getMyClasses(date, ClassSessionStatus.UPCOMING))
                .thenReturn(List.of(response));

        mockMvc.perform(get(URL)
                .param("date", "2027-01-10")
                .param("status", "UPCOMING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Yoga"))
                .andExpect(jsonPath("$[0].date").value("2027-01-10"))
                .andExpect(jsonPath("$[0].startTime").value("10:00:00"))
                .andExpect(jsonPath("$[0].location.gymName").value("Test Gym"))
                .andExpect(jsonPath("$[0].location.address").value("Test Address"))
                .andExpect(jsonPath("$[0].location.room").value("CLASS_ROOM_1"))
                .andExpect(jsonPath("$[0].status").value("UPCOMING"))
                .andExpect(jsonPath("$[0].confirmedBookings").value(4))
                .andExpect(jsonPath("$[0].waitingListBookings").value(2))
                .andExpect(jsonPath("$[0].availableSpots").value(6));

        verify(service).getMyClasses(date, ClassSessionStatus.UPCOMING);
    }

    @Test
    void shouldReturnParticipantsForClass() throws Exception {
        ClassParticipantResponse participant = new ClassParticipantResponse(
                501,
                31,
                "Ada",
                "Lovelace",
                LocalDateTime.of(2026, 12, 1, 9, 30),
                ReservationStatus.CONFIRMED,
                null);
        when(service.getClassParticipants(110))
                .thenReturn(List.of(participant));

        mockMvc.perform(get(URL + "/110/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservationId").value(501))
                .andExpect(jsonPath("$[0].memberId").value(31))
                .andExpect(jsonPath("$[0].firstName").value("Ada"))
                .andExpect(jsonPath("$[0].lastName").value("Lovelace"))
                .andExpect(jsonPath("$[0].reservationTime")
                        .value("2026-12-01T09:30:00"))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].waitingListPosition").doesNotExist());

        verify(service).getClassParticipants(110);
    }

    @Test
    void shouldIncludeWaitingListPositionForWaitingParticipant()
            throws Exception {
        ClassParticipantResponse participant = new ClassParticipantResponse(
                502,
                32,
                "Grace",
                "Hopper",
                LocalDateTime.of(2026, 12, 1, 9, 45),
                ReservationStatus.WAITING_LIST,
                1);
        when(service.getClassParticipants(110))
                .thenReturn(List.of(participant));

        mockMvc.perform(get(URL + "/110/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("WAITING_LIST"))
                .andExpect(jsonPath("$[0].waitingListPosition").value(1));
    }

    @Test
    void shouldCancelAnInstructorClass() throws Exception {
        mockMvc.perform(post(URL + "/110/cancel"))
                .andExpect(status().isNoContent());

        verify(service).cancelClass(110);
    }
}
