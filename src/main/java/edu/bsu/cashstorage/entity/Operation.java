package edu.bsu.cashstorage.entity;

import edu.bsu.cashstorage.entity.enums.OperationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "operations")
@Accessors(chain = true)
@EntityListeners(AuditingEntityListener.class) // Включает прослушку событий
public class Operation {
    @Id
    @Column(nullable = false)
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    // for future integration
    @Column(nullable = false)
    private String externalSystemOperationId;

    private UUID userId;

    @Enumerated(EnumType.ORDINAL)
    @Column(nullable = false)
    private OperationType operationType;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne
    @JoinColumn(name = "account_outcome_id")
    private Account accountOutcome;

    @ManyToOne
    @JoinColumn(name = "account_income_id")
    private Account accountIncome;

    @Column(nullable = false)
    private ZonedDateTime operationDate;

    private String description;

    @ManyToOne
    @JoinColumn(name = "place_id")
    private Place place;

    private BigDecimal income;

    private BigDecimal outcome;

    @Column(nullable = false)
    private Boolean deleted;
    @Column(nullable = false)
    private Boolean isProcessed;
    @Column(nullable = false)
    @CreatedDate
    private Instant created;
    @Column(nullable = false)
    @LastModifiedDate
    private Instant updated;
}
