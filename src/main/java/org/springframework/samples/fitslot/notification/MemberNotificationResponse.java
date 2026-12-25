package org.springframework.samples.fitslot.notification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record MemberNotificationResponse(
        Integer id,
        Integer classSessionId,
        String className,
        LocalDate classDate,
        LocalTime classStartTime,
        String previousInstructorName,
        String newInstructorName,
        String message,
        LocalDateTime createdAt,
        boolean read) {

    public static MemberNotificationResponse fromEntity(
            MemberNotification notification) {
        return new MemberNotificationResponse(
                notification.getId(),
                notification.getClassSession().getId(),
                notification.getClassName(),
                notification.getClassDate(),
                notification.getClassStartTime(),
                notification.getPreviousInstructorName(),
                notification.getNewInstructorName(),
                notification.getMessage(),
                notification.getCreatedAt(),
                notification.isRead());
    }
}
