package com.deskmate.controller;

import com.deskmate.dto.CreateAgentRequest;
import com.deskmate.dto.TeamMemberResponse;
import com.deskmate.security.AuthenticatedUser;
import com.deskmate.service.TeamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/team")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public ResponseEntity<List<TeamMemberResponse>> list(
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(teamService.listMembers(user.companyId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamMemberResponse> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(teamService.getMember(user.companyId(), id));
    }

    @PostMapping("/agents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TeamMemberResponse> addAgent(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody CreateAgentRequest request
    ) {
        TeamMemberResponse created = teamService.addAgent(user.companyId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
