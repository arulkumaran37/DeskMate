package com.deskmate.service;

import com.deskmate.dto.FaqRequest;
import com.deskmate.dto.FaqResponse;
import com.deskmate.dto.PageResponse;
import com.deskmate.entity.Company;
import com.deskmate.entity.Faq;
import com.deskmate.exception.ResourceNotFoundException;
import com.deskmate.repository.CompanyRepository;
import com.deskmate.repository.FaqRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FaqService {

    private static final int MAX_PAGE_SIZE = 100;

    private final FaqRepository faqRepository;
    private final CompanyRepository companyRepository;

    public FaqService(FaqRepository faqRepository, CompanyRepository companyRepository) {
        this.faqRepository = faqRepository;
        this.companyRepository = companyRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<FaqResponse> list(Long companyId, String query, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        Pageable pageable = PageRequest.of(safePage, safeSize);

        String trimmed = query == null ? "" : query.trim();
        Page<Faq> result = trimmed.isEmpty()
            ? faqRepository.findByCompanyIdOrderByUpdatedAtDescIdDesc(companyId, pageable)
            : faqRepository.searchByCompanyId(companyId, escapeLike(trimmed), pageable);

        return PageResponse.from(result.map(FaqResponse::from));
    }

    @Transactional(readOnly = true)
    public FaqResponse getById(Long companyId, Long id) {
        Faq faq = findOwnedFaq(companyId, id);
        return FaqResponse.from(faq);
    }

    @Transactional
    public FaqResponse create(Long companyId, FaqRequest request) {
        Company company = companyRepository.getReferenceById(companyId);
        Faq faq = new Faq(company, request.question().trim(), request.answer().trim());
        Faq saved = faqRepository.save(faq);
        return FaqResponse.from(saved);
    }

    @Transactional
    public FaqResponse update(Long companyId, Long id, FaqRequest request) {
        Faq faq = findOwnedFaq(companyId, id);
        faq.update(request.question().trim(), request.answer().trim());
        Faq saved = faqRepository.saveAndFlush(faq);
        return FaqResponse.from(saved);
    }

    @Transactional
    public void delete(Long companyId, Long id) {
        Faq faq = findOwnedFaq(companyId, id);
        faqRepository.delete(faq);
    }

    private Faq findOwnedFaq(Long companyId, Long id) {
        // Returning the same 404 for missing and cross-company IDs prevents tenant enumeration.
        return faqRepository.findByIdAndCompanyId(id, companyId)
            .orElseThrow(() -> new ResourceNotFoundException("FAQ not found."));
    }

    private String escapeLike(String input) {
        return input
            .replace("!", "!!")
            .replace("%", "!%")
            .replace("_", "!_");
    }
}
