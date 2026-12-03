package org.springframework.samples.fitslot.membership;

import java.time.LocalDate;

import org.springframework.samples.fitslot.model.BaseEntity;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "membership_freezes")
@Getter
@Setter
public class MembershipFreeze extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subscription_id", nullable = false)
    private MemberSubscription subscription;

    @NotNull
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @NotNull
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @NotNull
    @Column(name = "certificate_name", nullable = false)
    private String certificateName;

    @NotNull
    @Column(name = "certificate_content_type", nullable = false)
    private String certificateContentType;

    @NotNull
    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "certificate_content", nullable = false)
    private byte[] certificateContent;
}
