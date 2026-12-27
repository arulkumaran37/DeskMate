package com.deskmate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
    name = "companies",
    uniqueConstraints = @UniqueConstraint(name = "uk_companies_widget_key", columnNames = "widget_key")
)
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "widget_key", nullable = false, length = 64)
    private String widgetKey;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(3)")
    private Instant createdAt;

    protected Company() {
    }

    public Company(String name, String widgetKey) {
        this.name = name;
        this.widgetKey = widgetKey;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getWidgetKey() {
        return widgetKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
