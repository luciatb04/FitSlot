package org.springframework.samples.fitslot.memberquestion;

import java.time.LocalDateTime;

import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.model.BaseEntity;
import org.springframework.samples.fitslot.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "member_questions")
@Getter
@Setter
public class MemberQuestion extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @NotNull
    @Column(nullable = false, length = 1000)
    private String question;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberQuestionStatus status;

    @Column(length = 2000)
    private String answer;

    @NotNull
    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answered_by_user_id")
    private User answeredBy;
}
