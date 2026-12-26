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
class ReceptionistMemberQuestionControllerTests {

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
                        new ReceptionistMemberQuestionController(
                                questionService))
                .setMessageConverters(
                        new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void shouldFilterQuestionQueueAndIncludeMemberContactDetails()
            throws Exception {
        when(questionService.getQuestionsForReceptionist(
                MemberQuestionStatus.PENDING))
                .thenReturn(List.of(pendingResponse()));

        mockMvc.perform(get("/api/v1/receptionist/member-questions")
                .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(900))
                .andExpect(jsonPath("$[0].memberName").value("Ada Lovelace"))
                .andExpect(jsonPath("$[0].memberEmail")
                        .value("ada@example.com"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        verify(questionService).getQuestionsForReceptionist(
                MemberQuestionStatus.PENDING);
    }

    @Test
    void shouldSubmitAnswerAndReturnAnsweredQuestion() throws Exception {
        ReceptionistMemberQuestionResponse answered =
                new ReceptionistMemberQuestionResponse(
                        900,
                        12,
                        "Ada Lovelace",
                        "ada@example.com",
                        "Where is the swimming pool?",
                        MemberQuestionStatus.ANSWERED,
                        "The pool is on floor one.",
                        LocalDateTime.of(2026, 12, 25, 10, 0),
                        LocalDateTime.of(2026, 12, 26, 20, 0),
                        "receptionist1");
        when(questionService.answerQuestion(
                900,
                "The pool is on floor one."))
                .thenReturn(answered);

        mockMvc.perform(post(
                        "/api/v1/receptionist/member-questions/900/answer")
                .contentType("application/json")
                .content("""
                        {"answer":"The pool is on floor one."}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.answer")
                        .value("The pool is on floor one."))
                .andExpect(jsonPath("$.answeredBy").value("receptionist1"));

        verify(questionService).answerQuestion(
                900,
                "The pool is on floor one.");
    }

    @Test
    void shouldRejectBlankOrOversizedAnswers() throws Exception {
        mockMvc.perform(post(
                        "/api/v1/receptionist/member-questions/900/answer")
                .contentType("application/json")
                .content("""
                        {"answer":"   "}
                        """))
                .andExpect(status().isBadRequest());

        String oversizedAnswer = "a".repeat(2001);
        mockMvc.perform(post(
                        "/api/v1/receptionist/member-questions/900/answer")
                .contentType("application/json")
                .content(new ObjectMapper().writeValueAsString(
                        new MemberQuestionAnswerRequest(oversizedAnswer))))
                .andExpect(status().isBadRequest());
    }

    private ReceptionistMemberQuestionResponse pendingResponse() {
        return new ReceptionistMemberQuestionResponse(
                900,
                12,
                "Ada Lovelace",
                "ada@example.com",
                "Where is the swimming pool?",
                MemberQuestionStatus.PENDING,
                null,
                LocalDateTime.of(2026, 12, 25, 10, 0),
                null,
                null);
    }
}
