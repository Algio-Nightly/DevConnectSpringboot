package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository,
                                SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));
        return toResponseDTO(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        return developerRepository.findDevelopersBySkill(skill)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        validateRequiredFields(
                requestDTO.getName(),
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getBio()
        );

        if (developerRepository.existsByEmailOrPhoneNumber(requestDTO.getEmail(), requestDTO.getPhoneNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Developer with given email or phone number already exists");
        }
        if (hasText(requestDTO.getLinkedInUrl())
                && developerRepository.existsByLinkedInURL(requestDTO.getLinkedInUrl())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Developer with given LinkedIn URL already exists");
        }
        if (hasText(requestDTO.getGitHubUrl())
                && developerRepository.existsByGithubInURL(requestDTO.getGitHubUrl())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Developer with given GitHub URL already exists");
        }

        Developer developer = new Developer();
        applyFullFields(
                developer,
                requestDTO.getName(),
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getBio(),
                requestDTO.getCity(),
                requestDTO.getYearsOfExperience(),
                requestDTO.getLinkedInUrl(),
                requestDTO.getGitHubUrl(),
                requestDTO.getSkillIds()
        );

        Developer saved = developerRepository.save(developer);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));

        validateRequiredFields(
                requestDTO.getName(),
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getBio()
        );

        checkUpdateDuplicates(
                developerId,
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getLinkedInUrl(),
                requestDTO.getGitHubUrl()
        );

        applyFullFields(
                existing,
                requestDTO.getName(),
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getBio(),
                requestDTO.getCity(),
                requestDTO.getYearsOfExperience(),
                requestDTO.getLinkedInUrl(),
                requestDTO.getGitHubUrl(),
                requestDTO.getSkillIds()
        );

        Developer saved = developerRepository.save(existing);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));

        checkUpdateDuplicates(
                developerId,
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getLinkedInUrl(),
                requestDTO.getGitHubUrl()
        );

        if (requestDTO.getName() != null) {
            if (!hasText(requestDTO.getName())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
            }
            existing.setName(requestDTO.getName());
        }
        if (requestDTO.getEmail() != null) {
            if (!hasText(requestDTO.getEmail())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email must not be blank");
            }
            existing.setEmail(requestDTO.getEmail());
        }
        if (requestDTO.getPhoneNumber() != null) {
            if (!hasText(requestDTO.getPhoneNumber())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone number must not be blank");
            }
            existing.setPhoneNumber(requestDTO.getPhoneNumber());
        }
        if (requestDTO.getBio() != null) {
            if (!hasText(requestDTO.getBio())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bio must not be blank");
            }
            existing.setBio(requestDTO.getBio());
        }
        if (requestDTO.getCity() != null) {
            existing.setCity(requestDTO.getCity());
        }
        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }
        if (requestDTO.getLinkedInUrl() != null) {
            existing.setLinkedInURL(requestDTO.getLinkedInUrl());
        }
        if (requestDTO.getGitHubUrl() != null) {
            existing.setGithubInURL(requestDTO.getGitHubUrl());
        }
        if (requestDTO.getSkillIds() != null) {
            existing.setSkills(resolveSkills(requestDTO.getSkillIds()));
        }

        Developer saved = developerRepository.save(existing);
        return toResponseDTO(saved);
    }

    private void validateRequiredFields(String name, String email, String phoneNumber, String bio) {
        if (!hasText(name) || !hasText(email) || !hasText(phoneNumber) || !hasText(bio)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "name, email, phoneNumber, and bio are required");
        }
    }

    private void checkUpdateDuplicates(Long developerId, String email, String phoneNumber,
                                       String linkedInUrl, String gitHubUrl) {
        if (email != null && developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }
        if (phoneNumber != null && developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number already in use");
        }
        if (hasText(linkedInUrl) && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedInUrl, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LinkedIn URL already in use");
        }
        if (hasText(gitHubUrl) && developerRepository.existsByGithubInURLAndDeveloperIdNot(gitHubUrl, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "GitHub URL already in use");
        }
    }

    private void applyFullFields(Developer developer, String name, String email, String phoneNumber,
                                 String bio, String city, Double yearsOfExperience,
                                 String linkedInUrl, String gitHubUrl, List<Long> skillIds) {
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phoneNumber);
        developer.setBio(bio);
        developer.setCity(city);
        developer.setYearsOfExperience(yearsOfExperience);
        developer.setLinkedInURL(linkedInUrl);
        developer.setGithubInURL(gitHubUrl);
        developer.setSkills(resolveSkills(skillIds));
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> uniqueIds = new HashSet<>(skillIds);
        List<Skill> found = skillRepository.findAllById(uniqueIds);
        if (found.size() != uniqueIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more skill IDs were not found");
        }
        return found;
    }

    private DeveloperResponseDTO toResponseDTO(Developer developer) {
        DeveloperResponseDTO dto = new DeveloperResponseDTO();
        dto.setDeveloperId(developer.getDeveloperId());
        dto.setName(developer.getName());
        dto.setEmail(developer.getEmail());
        dto.setPhoneNumber(developer.getPhoneNumber());
        dto.setBio(developer.getBio());
        dto.setCity(developer.getCity());
        dto.setYearsOfExperience(developer.getYearsOfExperience());
        dto.setLinkedInUrl(developer.getLinkedInURL());
        dto.setGitHubUrl(developer.getGithubInURL());
        dto.setCreatedAt(developer.getCreatedAt());
        dto.setUpdatedAt(developer.getUpdatedAt());

        List<SkillSummaryDTO> skillDTOs = developer.getSkills() == null
                ? List.of()
                : developer.getSkills().stream()
                .map(skill -> new SkillSummaryDTO(skill.getSkillId(), skill.getName(), skill.getCategory()))
                .toList();
        dto.setSkills(skillDTOs);
        return dto;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
