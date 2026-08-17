package com.saathi.subject.controller;

import com.saathi.common.dto.ApiResponse;
import com.saathi.subject.dto.SubjectCreateRequest;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.dto.SubjectUpdateRequest;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.service.SubjectService;
import com.saathi.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SubjectDto>>> getSubjects(@AuthenticationPrincipal User user) {
        List<SubjectDto> subjects = subjectService.getSubjectsForUser(user);
        return ResponseEntity.ok(ApiResponse.success(subjects, "Subjects retrieved successfully"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SubjectDto>> createSubject(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody SubjectCreateRequest request) {
        SubjectDto createdSubject = subjectService.createSubject(user, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(createdSubject, "Subject created successfully"));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<SubjectDto>> updateSubject(
            @AuthenticationPrincipal User user,
            @PathVariable("id") UUID subjectId,
            @Valid @RequestBody SubjectUpdateRequest request) {
        SubjectDto updatedSubject = subjectService.updateSubject(user, subjectId, request);
        return ResponseEntity.ok(ApiResponse.success(updatedSubject, "Subject updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSubject(
            @AuthenticationPrincipal User user,
            @PathVariable("id") UUID subjectId) {
        subjectService.deleteSubject(user, subjectId);
        return ResponseEntity.ok(ApiResponse.success(null, "Subject deleted successfully"));
    }
}
