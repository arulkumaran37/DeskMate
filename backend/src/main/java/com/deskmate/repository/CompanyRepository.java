package com.deskmate.repository;

import com.deskmate.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    boolean existsByWidgetKey(String widgetKey);
}
