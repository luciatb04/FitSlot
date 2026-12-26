package org.springframework.samples.fitslot.memberquestion;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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
class MemberQuestionControllerTests {

    @Mock
    private MemberQuestionService questionService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new MemberQuestionController(questionService))
                .setMessageConverters(
                        new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void shouldSubmitAQuestionAndReturnItAsPending() throws Exception {
        when(questionService.submitQuestion(
                "How can I use the sauna?"))
                .thenReturn(new MemberQuestionResponse(
                        900,
                        "How can I use the sauna?",
                        MemberQuestionStatus.PENDING,
                        null,
                        LocalDateTime.of(2026, 12, 26, 20, 0),
                        null));

        mockMvc.perform(post("/api/v1/members/me/questions")
                .contentType("application/json")
                .content("""
                        {"question":"How can I use the sauna?"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(900))
                .andExpect(jsonPath("$.question")
                        .value("How can I use the sauna?"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.answer").doesNotExist())
                .andExpect(jsonPath("$.submittedAt")
                        .value("2026-12-26T20:00:00"));

        verify(questionService)
                .submitQuestion("How can I use the sauna?");
    }

    @Test
    void shouldRejectBlankOrOversizedQuestions() throws Exception {
        mockMvc.perform(post("/api/v1/members/me/questions")
                .contentType("application/json")
                .content("""
                        {"question":"   "}
                        """))
                .andExpect(status().isBadRequest());

        String oversizedQuestion = "q".repeat(1001);
        mockMvc.perform(post("/api/v1/members/me/questions")
                .contentType("application/json")
                .content(new ObjectMapper().writeValueAsString(
                        new MemberQuestionRequest(oversizedQuestion))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnCurrentMembersQuestions() throws Exception {
        when(questionService.getMyQuestions()).thenReturn(List.of(
                new MemberQuestionResponse(
                        900,
                        "How can I use the sauna?",
                        MemberQuestionStatus.PENDING,
                        null,
                        LocalDateTime.of(2026, 12, 26, 20, 0),
                        null)));

        mockMvc.perform(get("/api/v1/members/me/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(900))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        verify(questionService).getMyQuestions();
    }
}
