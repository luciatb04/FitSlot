package org.springframework.samples.fitslot.membership;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.exceptions.ResourceNotFoundException;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MembershipFreezeService {

    private static final int MAX_FREEZE_DAYS_PER_YEAR = 30;
    private static final int MAX_FREEZE_DAYS = 30;
    private static final long MAX_CERTIFICATE_BYTES = 5 * 1024 * 1024;
    private static final List<String> ALLOWED_CONTENT_TYPES =
        List.of("application/pdf", "image/jpeg", "image/png");

    private final MemberService memberService;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final MembershipFreezeRepository freezeRepository;
    private final Clock clock;

    public MembershipFreezeService(
            MemberService memberService,
            MemberSubscriptionRepository subscriptionRepository,
            MembershipFreezeRepository freezeRepository,
            Clock clock) {
        this.memberService = memberService;
        this.subscriptionRepository = subscriptionRepository;
        this.freezeRepository = freezeRepository;
        this.clock = clock;
    }

    @Transactional
    public MemberMembershipResponse findMyMembership(String username) {
        Member member = memberService.findByUsername(username);
        LocalDate today = LocalDate.now(clock);
        synchronizeFreezeStatus(member.getId(), today);

        List<MemberSubscription> subscriptions = subscriptionRepository
            .findByMember_IdOrderByStartDateDesc(member.getId());

        MemberSubscription currentSubscription = subscriptions
            .stream()
            .filter(candidate -> candidate.getStatus() == SubscriptionStatus.ACTIVE
                || candidate.getStatus() == SubscriptionStatus.FROZEN)
            .filter(candidate -> !candidate.getStartDate().isAfter(today)
                && !candidate.getEndDate().isBefore(today))
            .findFirst()
            .orElse(null);
        if (currentSubscription != null) {
            return toResponse(currentSubscription, today, currentSubscription.getStatus());
        }

        MemberSubscription expiredSubscription = subscriptions
            .stream()
            .filter(candidate -> !candidate.getStartDate().isAfter(today))
            .filter(candidate -> candidate.getStatus() == SubscriptionStatus.EXPIRED
                || ((candidate.getStatus() == SubscriptionStatus.ACTIVE
                    || candidate.getStatus() == SubscriptionStatus.FROZEN)
                    && candidate.getEndDate().isBefore(today)))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException(
                "Membership history",
                "member",
                member.getId()
            ));

        return toResponse(expiredSubscription, today, SubscriptionStatus.EXPIRED);
    }

    @Transactional
    public MemberMembershipResponse freeze(
            String username,
            Integer subscriptionId,
            LocalDate startDate,
            LocalDate endDate,
            MultipartFile injuryCertificate) {
        Member member = memberService.findByUsername(username);
        LocalDate today = LocalDate.now(clock);
        synchronizeFreezeStatus(member.getId(), today);

        if (startDate == null || startDate.isBefore(today)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A membership freeze cannot start in the past"
            );
        }
        if (endDate == null || endDate.isBefore(startDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Freeze end date must be on or after the start date"
            );
        }
        if (endDate.isAfter(startDate.plusDays(MAX_FREEZE_DAYS - 1))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A membership freeze cannot last more than " + MAX_FREEZE_DAYS + " days"
            );
        }

        MembershipDocument document = readAndValidateCertificate(injuryCertificate);

        MemberSubscription subscription = subscriptionRepository
            .findByIdAndMember_IdForUpdate(subscriptionId, member.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Membership", "ID", subscriptionId));

        if (subscription.getStatus() != SubscriptionStatus.ACTIVE
                || subscription.getStartDate().isAfter(today)
                || subscription.getEndDate().isBefore(today)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only a current active membership can be frozen"
            );
        }

        boolean anotherFreezeIsPending = freezeRepository
            .findBySubscription_IdOrderByStartDateDesc(subscription.getId())
            .stream()
            .anyMatch(existing -> !existing.getEndDate().isBefore(today));
        if (anotherFreezeIsPending) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This membership already has a current or scheduled freeze"
            );
        }

        validateAnnualLimit(member.getId(), startDate, endDate);
        int freezeDays = Math.toIntExact(ChronoUnit.DAYS.between(startDate, endDate) + 1);
        LocalDate originalEndDate = subscription.getEndDate();
        // Once the membership has ended there are no days left to give back
        if (!startDate.isAfter(originalEndDate)) {
            subscription.setEndDate(originalEndDate.plusDays(freezeDays));
        }
        subscription.setFrozenDaysUsed(subscription.getFrozenDaysUsed() + freezeDays);
        subscription.setStatus(!today.isBefore(startDate) && !today.isAfter(endDate)
            ? SubscriptionStatus.FROZEN
            : SubscriptionStatus.ACTIVE);
        subscriptionRepository.save(subscription);

        MembershipFreeze freeze = new MembershipFreeze();
        freeze.setSubscription(subscription);
        freeze.setStartDate(startDate);
        freeze.setEndDate(endDate);
        freeze.setCertificateName(document.name());
        freeze.setCertificateContentType(document.contentType());
        freeze.setCertificateContent(document.content());
        freezeRepository.save(freeze);

        return toResponse(subscription, today, subscription.getStatus());
    }

    @Transactional
    public void synchronizeFreezeStatus(Integer memberId, LocalDate today) {
        List<MemberSubscription> subscriptions = subscriptionRepository
            .findByMember_IdOrderByStartDateDesc(memberId)
            .stream()
            .filter(subscription -> subscription.getStatus() == SubscriptionStatus.ACTIVE
                || subscription.getStatus() == SubscriptionStatus.FROZEN)
            .toList();
        for (MemberSubscription subscription : subscriptions) {
            List<MembershipFreeze> freezes =
                freezeRepository.findBySubscription_IdOrderByStartDateDesc(subscription.getId());
            if (freezes.isEmpty() && subscription.getStatus() == SubscriptionStatus.FROZEN) {
                continue;
            }
            boolean isCurrentlyFrozen = freezes.stream()
                .anyMatch(freeze -> !today.isBefore(freeze.getStartDate())
                    && !today.isAfter(freeze.getEndDate()));
            SubscriptionStatus expectedStatus = isCurrentlyFrozen
                ? SubscriptionStatus.FROZEN
                : SubscriptionStatus.ACTIVE;
            if (subscription.getStatus() != expectedStatus) {
                subscription.setStatus(expectedStatus);
                subscriptionRepository.save(subscription);
            }
        }
    }

    private void validateAnnualLimit(Integer memberId, LocalDate startDate, LocalDate endDate) {
        List<MembershipFreeze> existingFreezes = freezeRepository.findBySubscription_Member_Id(memberId);
        for (int year = startDate.getYear(); year <= endDate.getYear(); year++) {
            LocalDate yearStart = Year.of(year).atDay(1);
            LocalDate yearEnd = Year.of(year).atDay(Year.of(year).length());
            LocalDate requestedStart = startDate.isAfter(yearStart) ? startDate : yearStart;
            LocalDate requestedEnd = endDate.isBefore(yearEnd) ? endDate : yearEnd;
            long requestedDays = ChronoUnit.DAYS.between(requestedStart, requestedEnd) + 1;
            long alreadyUsed = existingFreezes.stream()
                .mapToLong(freeze -> daysWithinYear(freeze.getStartDate(), freeze.getEndDate(), yearStart, yearEnd))
                .sum();

            if (alreadyUsed + requestedDays > MAX_FREEZE_DAYS_PER_YEAR) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The annual limit of 30 freezing days would be exceeded for " + year
                );
            }
        }
    }

    private long daysWithinYear(
            LocalDate periodStart,
            LocalDate periodEnd,
            LocalDate yearStart,
            LocalDate yearEnd) {
        if (periodEnd.isBefore(yearStart) || periodStart.isAfter(yearEnd)) {
            return 0;
        }
        LocalDate overlapStart = periodStart.isAfter(yearStart) ? periodStart : yearStart;
        LocalDate overlapEnd = periodEnd.isBefore(yearEnd) ? periodEnd : yearEnd;
        return ChronoUnit.DAYS.between(overlapStart, overlapEnd) + 1;
    }

    private MembershipDocument readAndValidateCertificate(MultipartFile certificate) {
        if (certificate == null || certificate.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An injury certificate is required");
        }
        if (certificate.getSize() > MAX_CERTIFICATE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The injury certificate must be 5 MB or smaller");
        }

        String contentType = certificate.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The injury certificate must be a PDF, JPEG or PNG file"
            );
        }

        try {
            byte[] content = certificate.getBytes();
            if (!hasValidSignature(content, contentType)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The injury certificate file content does not match its format"
                );
            }
            String originalName = StringUtils.cleanPath(
                certificate.getOriginalFilename() == null ? "injury-certificate" : certificate.getOriginalFilename()
            );
            String safeName = originalName.substring(originalName.lastIndexOf('/') + 1);
            if (safeName.length() > 255) {
                safeName = safeName.substring(safeName.length() - 255);
            }
            return new MembershipDocument(safeName, contentType.toLowerCase(Locale.ROOT), content);
        } catch (IOException exception) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The injury certificate could not be read",
                exception
            );
        }
    }

    private boolean hasValidSignature(byte[] content, String contentType) {
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "application/pdf" -> content.length >= 5
                && content[0] == '%'
                && content[1] == 'P'
                && content[2] == 'D'
                && content[3] == 'F'
                && content[4] == '-';
            case "image/png" -> content.length >= 8
                && content[0] == (byte) 0x89
                && content[1] == 'P'
                && content[2] == 'N'
                && content[3] == 'G'
                && content[4] == 0x0D
                && content[5] == 0x0A
                && content[6] == 0x1A
                && content[7] == 0x0A;
            case "image/jpeg" -> content.length >= 3
                && content[0] == (byte) 0xFF
                && content[1] == (byte) 0xD8
                && content[2] == (byte) 0xFF;
            default -> false;
        };
    }

    private MemberMembershipResponse toResponse(
            MemberSubscription subscription,
            LocalDate today,
            SubscriptionStatus status) {
        int usedThisYear = freezeRepository.findBySubscription_Member_Id(subscription.getMember().getId())
            .stream()
            .mapToInt(freeze -> Math.toIntExact(daysWithinYear(
                freeze.getStartDate(),
                freeze.getEndDate(),
                Year.of(today.getYear()).atDay(1),
                Year.of(today.getYear()).atDay(Year.of(today.getYear()).length())))
            )
            .sum();
        MembershipFreezeResponse freezePeriod = freezeRepository
            .findBySubscription_IdOrderByStartDateDesc(subscription.getId())
            .stream()
            .filter(freeze -> !freeze.getEndDate().isBefore(today))
            .findFirst()
            .map(freeze -> new MembershipFreezeResponse(
                    freeze.getId(),
                    freeze.getStartDate(),
                    freeze.getEndDate()))
            .orElse(null);

        Integer entryQuota = subscription.getTier().getEntryQuota();
        Integer remainingEntries = subscription.getRemainingEntries();
        if (entryQuota != null && remainingEntries == null) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Remaining sessions are not configured for this membership"
            );
        }

        return new MemberMembershipResponse(
            subscription.getId(),
            subscription.getTier().getName(),
            status,
            subscription.getStartDate(),
            subscription.getEndDate(),
            usedThisYear,
            Math.max(0, MAX_FREEZE_DAYS_PER_YEAR - usedThisYear),
            freezePeriod,
            entryQuota,
            remainingEntries
        );
    }

    private record MembershipDocument(String name, String contentType, byte[] content) {
    }
}
