package org.springframework.samples.fitslot.memberquestion;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/members/me/questions")
public class MemberQuestionController {

    private final MemberQuestionService questionService;

    public MemberQuestionController(MemberQuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    public ResponseEntity<MemberQuestionResponse> submitQuestion(
            @Valid @RequestBody MemberQuestionRequest request) {
        MemberQuestionResponse response =
                questionService.submitQuestion(request.question());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<MemberQuestionResponse>> getMyQuestions() {
        return ResponseEntity.ok(questionService.getMyQuestions());
    }
}
