package com.saathi.subject.service;

import com.saathi.subject.dto.SubjectCreateRequest;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.dto.SubjectUpdateRequest;
import com.saathi.subject.entity.Subject;
import com.saathi.subject.repository.SubjectRepository;
import com.saathi.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;

    public SubjectService(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    @Transactional(readOnly = true)
    public List<SubjectDto> getSubjectsForUser(User user) {
        return subjectRepository.findByUserId(user.getId())
                .stream()
                .map(SubjectDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public SubjectDto createSubject(User user, SubjectCreateRequest request) {
        Subject subject = new Subject(
                user,
                request.getName().trim(),
                request.getCode() != null ? request.getCode().trim() : null,
                request.getCategory()
        );
        if (request.getColorCode() != null && !request.getColorCode().isBlank()) {
            subject.setColorCode(request.getColorCode().trim());
        }

        Subject savedSubject = subjectRepository.save(subject);
        return SubjectDto.fromEntity(savedSubject);
    }

    @Transactional
    public SubjectDto updateSubject(User user, UUID subjectId, SubjectUpdateRequest request) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found"));

        if (subject.getUser() == null || !subject.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("You do not have permission to modify this subject");
        }

        subject.setName(request.getName().trim());
        if (request.getCode() != null) {
            subject.setCode(request.getCode().trim());
        }
        if (request.getColorCode() != null && !request.getColorCode().isBlank()) {
            subject.setColorCode(request.getColorCode().trim());
        }
        if (request.getCategory() != null) {
            subject.setCategory(request.getCategory());
        }

        Subject updatedSubject = subjectRepository.save(subject);
        return SubjectDto.fromEntity(updatedSubject);
    }

    @Transactional
    public void deleteSubject(User user, UUID subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found"));

        if (subject.getUser() == null || !subject.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("You do not have permission to delete this subject");
        }

        subjectRepository.delete(subject);
    }
}
