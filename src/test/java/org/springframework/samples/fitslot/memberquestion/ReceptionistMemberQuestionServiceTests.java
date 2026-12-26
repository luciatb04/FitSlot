package org.springframework.samples.fitslot.memberquestion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReceptionistMemberQuestionServiceTests {

    @Mock
    private MemberQuestionRepository questionRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private UserService userService;

    private MemberQuestionService service;
    private MemberQuestion pendingQuestion;
    private User receptionist;

    @BeforeEach
    void setUp() {
        service = new MemberQuestionService(
                questionRepository,
                memberRepository,
                userService,
                Clock.fixed(
                        Instant.parse("2026-12-26T20:00:00Z"),
                        ZoneOffset.UTC));

        Member member = new Member();
        member.setId(12);
        member.setFirstName("Ada");
        member.setLastName("Lovelace");
        member.setEmail("ada@example.com");
        pendingQuestion = new MemberQuestion();
        pendingQuestion.setId(900);
        pendingQuestion.setMember(member);
        pendingQuestion.setQuestion("Where is the swimming pool?");
        pendingQuestion.setStatus(MemberQuestionStatus.PENDING);
        pendingQuestion.setSubmittedAt(
                LocalDateTime.of(2026, 12, 25, 10, 0));

        receptionist = new User();
        receptionist.setId(19);
        receptionist.setUsername("receptionist1");
    }

    @Test
    void shouldReturnQuestionsInOldestFirstOrderForReception() {
        when(questionRepository
                .findByStatusOrderBySubmittedAtAscIdAsc(
                        MemberQuestionStatus.PENDING))
                .thenReturn(List.of(pendingQuestion));

        List<ReceptionistMemberQuestionResponse> questions =
                service.getQuestionsForReceptionist(
                        MemberQuestionStatus.PENDING);

        assertEquals(1, questions.size());
        assertEquals(12, questions.get(0).memberId());
        assertEquals("Ada Lovelace", questions.get(0).memberName());
        assertEquals("ada@example.com", questions.get(0).memberEmail());
        assertEquals(
                MemberQuestionStatus.PENDING,
                questions.get(0).status());
        verify(questionRepository)
                .findByStatusOrderBySubmittedAtAscIdAsc(
                        MemberQuestionStatus.PENDING);
    }

    @Test
    void shouldRecordAnswerTimeAndReceptionistForPendingQuestion() {
        when(questionRepository.findByIdForUpdate(900))
                .thenReturn(Optional.of(pendingQuestion));
        when(userService.findCurrentUser()).thenReturn(receptionist);
        when(questionRepository.save(any(MemberQuestion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReceptionistMemberQuestionResponse response =
                service.answerQuestion(900, "  The pool is on floor one.  ");

        assertEquals("The pool is on floor one.", pendingQuestion.getAnswer());
        assertEquals(MemberQuestionStatus.ANSWERED, pendingQuestion.getStatus());
        assertEquals(
                LocalDateTime.of(2026, 12, 26, 20, 0),
                pendingQuestion.getAnsweredAt());
        assertEquals(receptionist, pendingQuestion.getAnsweredBy());
        assertEquals("receptionist1", response.answeredBy());
        verify(questionRepository).save(pendingQuestion);
    }

    @Test
    void shouldNotAllowAQuestionToBeAnsweredTwice() {
        pendingQuestion.setStatus(MemberQuestionStatus.ANSWERED);
        pendingQuestion.setAnswer("Already answered");
        when(questionRepository.findByIdForUpdate(900))
                .thenReturn(Optional.of(pendingQuestion));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.answerQuestion(900, "Second response"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("Already answered", pendingQuestion.getAnswer());
        verify(questionRepository, never()).save(any(MemberQuestion.class));
        verify(userService, never()).findCurrentUser();
    }

    @Test
    void shouldListAllQuestionsWhenNoStatusFilterIsProvided() {
        when(questionRepository.findAllByOrderBySubmittedAtAscIdAsc())
                .thenReturn(List.of(pendingQuestion));

        assertEquals(
                1,
                service.getQuestionsForReceptionist(null).size());
        verify(questionRepository).findAllByOrderBySubmittedAtAscIdAsc();
    }
}
