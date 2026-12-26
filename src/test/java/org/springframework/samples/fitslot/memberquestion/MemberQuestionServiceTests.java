package org.springframework.samples.fitslot.memberquestion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;

@ExtendWith(MockitoExtension.class)
class MemberQuestionServiceTests {

    @Mock
    private MemberQuestionRepository questionRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private UserService userService;

    private MemberQuestionService service;
    private Member member;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-26T20:00:00Z"),
                ZoneOffset.UTC);
        service = new MemberQuestionService(
                questionRepository,
                memberRepository,
                userService,
                clock);

        User user = new User();
        user.setId(50);
        member = new Member();
        member.setId(12);
        when(userService.findCurrentUser()).thenReturn(user);
        when(memberRepository.findByUser_Id(50))
                .thenReturn(Optional.of(member));
    }

    @Test
    void shouldSaveTrimmedQuestionAsPendingForCurrentMember() {
        when(questionRepository.save(any(MemberQuestion.class)))
                .thenAnswer(invocation -> {
                    MemberQuestion question = invocation.getArgument(0);
                    question.setId(900);
                    return question;
                });

        MemberQuestionResponse response =
                service.submitQuestion("  How can I use the sauna?  ");

        ArgumentCaptor<MemberQuestion> captor =
                ArgumentCaptor.forClass(MemberQuestion.class);
        verify(questionRepository).save(captor.capture());
        MemberQuestion saved = captor.getValue();

        assertEquals(12, saved.getMember().getId());
        assertEquals("How can I use the sauna?", saved.getQuestion());
        assertEquals(MemberQuestionStatus.PENDING, saved.getStatus());
        assertNull(saved.getAnswer());
        assertNull(saved.getAnsweredAt());
        assertEquals(
                LocalDateTime.of(2026, 12, 26, 20, 0),
                saved.getSubmittedAt());
        assertEquals(900, response.id());
    }

    @Test
    void shouldListQuestionsOnlyForCurrentMemberInRepositoryOrder() {
        MemberQuestion question = new MemberQuestion();
        question.setId(901);
        question.setMember(member);
        question.setQuestion("Where can I find the pool schedule?");
        question.setStatus(MemberQuestionStatus.PENDING);
        question.setSubmittedAt(LocalDateTime.of(2026, 12, 26, 19, 0));
        when(questionRepository
                .findByMember_IdOrderBySubmittedAtDescIdDesc(12))
                .thenReturn(List.of(question));

        List<MemberQuestionResponse> questions = service.getMyQuestions();

        assertEquals(1, questions.size());
        assertEquals(901, questions.get(0).id());
        assertEquals(
                "Where can I find the pool schedule?",
                questions.get(0).question());
        assertEquals(MemberQuestionStatus.PENDING, questions.get(0).status());
        verify(questionRepository)
                .findByMember_IdOrderBySubmittedAtDescIdDesc(12);
    }
}
