package org.springframework.samples.fitslot.notification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.samples.fitslot.classes.ClassSession;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.model.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "member_notifications")
@Getter
@Setter
public class MemberNotification extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_session_id", nullable = false)
    private ClassSession classSession;

    @NotNull
    @Column(name = "class_name", nullable = false)
    private String className;

    @NotNull
    @Column(name = "class_date", nullable = false)
    private LocalDate classDate;

    @NotNull
    @Column(name = "class_start_time", nullable = false)
    private LocalTime classStartTime;

    @Column(name = "previous_instructor_name")
    private String previousInstructorName;

    @NotNull
    @Column(name = "new_instructor_name", nullable = false)
    private String newInstructorName;

    @NotNull
    @Column(nullable = false)
    private String message;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "is_read", nullable = false)
    private boolean read;
}
