package org.springframework.samples.fitslot.memberquestion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReceptionistMemberQuestionIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MemberQuestionRepository questionRepository;

    @Test
    @WithMockUser(username = "receptionist1", authorities = "RECEPTIONIST")
    void shouldPersistReceptionResponseAndTrackWhoAnswered()
            throws Exception {
        MemberQuestion question = new MemberQuestion();
        question.setMember(memberRepository.findById(1).orElseThrow());
        question.setQuestion("Where is the swimming pool?");
        question.setStatus(MemberQuestionStatus.PENDING);
        question.setSubmittedAt(LocalDateTime.now().minusHours(1));
        Integer questionId = questionRepository.save(question).getId();

        mockMvc.perform(post(
                        "/api/v1/receptionist/member-questions/"
                                + questionId + "/answer")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"answer":"The pool is on floor one."}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.memberName").value("James Smith"))
                .andExpect(jsonPath("$.answer")
                        .value("The pool is on floor one."))
                .andExpect(jsonPath("$.answeredBy").value("receptionist1"));

        MemberQuestion answered = questionRepository
                .findById(questionId)
                .orElseThrow();
        assertEquals(MemberQuestionStatus.ANSWERED, answered.getStatus());
        assertEquals("The pool is on floor one.", answered.getAnswer());
        assertEquals("receptionist1",
                answered.getAnsweredBy().getUsername());
    }
}
