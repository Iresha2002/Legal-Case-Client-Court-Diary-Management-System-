package com.legal.diary_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "reminders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id")
    private LegalCase legalCase;

    @Setter
    @Column(name = "client_name", length = 150)
    private String clientName;

    @Setter
    @Column(name = "reminder_type", nullable = false, length = 60)
    private String reminderType;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(name = "reminder_date", nullable = false)
    private LocalDate reminderDate;

    @Setter
    @Column(name = "reminder_time", nullable = false)
    private LocalTime reminderTime;

    @Setter
    @Column
    private String notes;

    @Setter
    @Column(nullable = false, length = 20)
    private String status = "Upcoming";

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public Reminder(
            User user,
            LegalCase legalCase,
            String clientName,
            String reminderType,
            String title,
            LocalDate reminderDate,
            LocalTime reminderTime,
            String notes
    ) {
        this.user = user;
        this.legalCase = legalCase;
        this.clientName = clientName;
        this.reminderType = reminderType;
        this.title = title;
        this.reminderDate = reminderDate;
        this.reminderTime = reminderTime;
        this.notes = notes;
        this.status = "Upcoming";
    }
}
