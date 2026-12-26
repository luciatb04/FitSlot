package org.springframework.samples.fitslot.memberquestion;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/receptionist/member-questions")
public class ReceptionistMemberQuestionController {

    private final MemberQuestionService questionService;

    public ReceptionistMemberQuestionController(
            MemberQuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping
    public ResponseEntity<List<ReceptionistMemberQuestionResponse>> getQuestions(
            @RequestParam(required = false) MemberQuestionStatus status) {
        return ResponseEntity.ok(
                questionService.getQuestionsForReceptionist(status));
    }

    @PostMapping("/{questionId}/answer")
    public ResponseEntity<ReceptionistMemberQuestionResponse> answerQuestion(
            @PathVariable Integer questionId,
            @Valid @RequestBody MemberQuestionAnswerRequest request) {
        return ResponseEntity.ok(
                questionService.answerQuestion(
                        questionId,
                        request.answer()));
    }
}
