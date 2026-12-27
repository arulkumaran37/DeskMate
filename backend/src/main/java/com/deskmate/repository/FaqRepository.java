package com.deskmate.repository;

import com.deskmate.entity.Faq;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FaqRepository extends JpaRepository<Faq, Long> {

    Page<Faq> findByCompanyIdOrderByUpdatedAtDescIdDesc(Long companyId, Pageable pageable);

    @Query(
        value = """
            SELECT f FROM Faq f
            WHERE f.company.id = :companyId
              AND (LOWER(f.question) LIKE LOWER(CONCAT('%', :pattern, '%')) ESCAPE '!'
                   OR LOWER(f.answer) LIKE LOWER(CONCAT('%', :pattern, '%')) ESCAPE '!')
            ORDER BY f.updatedAt DESC, f.id DESC
            """,
        countQuery = """
            SELECT COUNT(f) FROM Faq f
            WHERE f.company.id = :companyId
              AND (LOWER(f.question) LIKE LOWER(CONCAT('%', :pattern, '%')) ESCAPE '!'
                   OR LOWER(f.answer) LIKE LOWER(CONCAT('%', :pattern, '%')) ESCAPE '!')
            """
    )
    Page<Faq> searchByCompanyId(
        @Param("companyId") Long companyId,
        @Param("pattern") String escapedPattern,
        Pageable pageable
    );

    Optional<Faq> findByIdAndCompanyId(Long id, Long companyId);
}
