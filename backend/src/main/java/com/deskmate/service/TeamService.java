package com.deskmate.service;

import com.deskmate.dto.CreateAgentRequest;
import com.deskmate.dto.TeamMemberResponse;
import com.deskmate.entity.Company;
import com.deskmate.entity.Role;
import com.deskmate.entity.User;
import com.deskmate.exception.ConflictException;
import com.deskmate.exception.ResourceNotFoundException;
import com.deskmate.repository.CompanyRepository;
import com.deskmate.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class TeamService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public TeamService(
        UserRepository userRepository,
        CompanyRepository companyRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<TeamMemberResponse> listMembers(Long companyId) {
        return userRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(companyId)
            .stream()
            .map(TeamMemberResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public TeamMemberResponse getMember(Long companyId, Long memberId) {
        // Same 404 whether the member does not exist or belongs to another company.
        User member = userRepository.findByIdAndCompanyId(memberId, companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Team member not found."));
        return TeamMemberResponse.from(member);
    }

    @Transactional
    public TeamMemberResponse addAgent(Long companyId, CreateAgentRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        Company company = companyRepository.getReferenceById(companyId);
        String passwordHash = passwordEncoder.encode(request.password());

        // Role is always forced to AGENT on the server.
        User agent = new User(
            company,
            request.name().trim(),
            normalizedEmail,
            passwordHash,
            Role.AGENT
        );

        User saved = userRepository.save(agent);
        return TeamMemberResponse.from(saved);
    }
}
