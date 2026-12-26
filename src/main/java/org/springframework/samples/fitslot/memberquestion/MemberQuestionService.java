package org.springframework.samples.fitslot.memberquestion;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.samples.fitslot.exceptions.ResourceNotFoundException;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MemberQuestionService {

    private final MemberQuestionRepository questionRepository;
    private final MemberRepository memberRepository;
    private final UserService userService;
    private final Clock clock;

    public MemberQuestionService(
            MemberQuestionRepository questionRepository,
            MemberRepository memberRepository,
            UserService userService,
            Clock clock) {
        this.questionRepository = questionRepository;
        this.memberRepository = memberRepository;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional
    public MemberQuestionResponse submitQuestion(String questionText) {
        Member member = getCurrentMember();
        String normalizedQuestion = questionText.trim();

        MemberQuestion question = new MemberQuestion();
        question.setMember(member);
        question.setQuestion(normalizedQuestion);
        question.setStatus(MemberQuestionStatus.PENDING);
        question.setSubmittedAt(LocalDateTime.now(clock));

        return MemberQuestionResponse.fromEntity(
                questionRepository.save(question));
    }

    @Transactional(readOnly = true)
    public List<MemberQuestionResponse> getMyQuestions() {
        Member member = getCurrentMember();
        return questionRepository
                .findByMember_IdOrderBySubmittedAtDescIdDesc(member.getId())
                .stream()
                .map(MemberQuestionResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReceptionistMemberQuestionResponse> getQuestionsForReceptionist(
            MemberQuestionStatus status) {
        List<MemberQuestion> questions = status == null
                ? questionRepository.findAllByOrderBySubmittedAtAscIdAsc()
                : questionRepository
                        .findByStatusOrderBySubmittedAtAscIdAsc(status);

        return questions.stream()
                .map(ReceptionistMemberQuestionResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ReceptionistMemberQuestionResponse answerQuestion(
            Integer questionId,
            String answerText) {
        MemberQuestion question = questionRepository
                .findByIdForUpdate(questionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member question",
                        "ID",
                        questionId));

        if (question.getStatus() != MemberQuestionStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This question has already been answered");
        }

        User receptionist = userService.findCurrentUser();
        question.setAnswer(answerText.trim());
        question.setStatus(MemberQuestionStatus.ANSWERED);
        question.setAnsweredAt(LocalDateTime.now(clock));
        question.setAnsweredBy(receptionist);

        return ReceptionistMemberQuestionResponse.fromEntity(
                questionRepository.save(question));
    }

    private Member getCurrentMember() {
        User currentUser = userService.findCurrentUser();
        return memberRepository.findByUser_Id(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member",
                        "User",
                        currentUser.getId()));
    }
}
