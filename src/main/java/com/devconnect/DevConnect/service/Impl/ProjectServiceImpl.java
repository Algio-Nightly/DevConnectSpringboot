package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        validateRequiredFields(
                requestDTO.getTitle(),
                requestDTO.getDescription(),
                requestDTO.getStatus(),
                requestDTO.getOwnerId()
        );

        Developer owner = resolveDeveloper(requestDTO.getOwnerId(), "Owner developer not found with id: ");

        Project project = new Project();
        project.setTitle(requestDTO.getTitle());
        project.setDescription(requestDTO.getDescription());
        project.setStatus(requestDTO.getStatus());
        project.setOwner(owner);
        replaceMembers(project, requestDTO.getMembers());

        Project saved = projectRepository.save(project);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));
        return toResponseDTO(project);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        validateRequiredFields(
                requestDTO.getTitle(),
                requestDTO.getDescription(),
                requestDTO.getStatus(),
                requestDTO.getOwnerId()
        );

        Developer owner = resolveDeveloper(requestDTO.getOwnerId(), "Owner developer not found with id: ");

        existing.setTitle(requestDTO.getTitle());
        existing.setDescription(requestDTO.getDescription());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        replaceMembers(existing, requestDTO.getMembers());

        Project saved = projectRepository.save(existing);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        if (requestDTO.getTitle() != null) {
            if (!hasText(requestDTO.getTitle())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must not be blank");
            }
            existing.setTitle(requestDTO.getTitle());
        }
        if (requestDTO.getDescription() != null) {
            if (!hasText(requestDTO.getDescription())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not be blank");
            }
            existing.setDescription(requestDTO.getDescription());
        }
        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getOwnerId() != null) {
            Developer owner = resolveDeveloper(requestDTO.getOwnerId(), "Owner developer not found with id: ");
            existing.setOwner(owner);
        }
        if (requestDTO.getMembers() != null) {
            replaceMembers(existing, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        return projectRepository.findProjectsBySkill(skill)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    private void validateRequiredFields(String title, String description, ProjectStatus status, Long ownerId) {
        if (!hasText(title) || !hasText(description) || status == null || ownerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "title, description, status, and ownerId are required");
        }
    }

    private Developer resolveDeveloper(Long developerId, String notFoundPrefix) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, notFoundPrefix + developerId));
    }

    private void replaceMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        project.getMembers().clear();
        if (memberRequests == null || memberRequests.isEmpty()) {
            return;
        }

        Set<Long> seenDeveloperIds = new HashSet<>();
        for (ProjectMemberRequestDTO memberReq : memberRequests) {
            if (memberReq.getDeveloperId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "developerId is required for each project member");
            }
            if (!seenDeveloperIds.add(memberReq.getDeveloperId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Duplicate developerId in project members: " + memberReq.getDeveloperId());
            }

            Developer dev = resolveDeveloper(memberReq.getDeveloperId(), "Member developer not found with id: ");
            ProjectMember member = new ProjectMember();
            member.setProject(project);
            member.setDeveloper(dev);
            member.setMemberRole(memberReq.getMemberRole());
            project.getMembers().add(member);
        }
    }

    private ProjectResponseDTO toResponseDTO(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.setProjectId(project.getProjectId());
        dto.setTitle(project.getTitle());
        dto.setDescription(project.getDescription());
        dto.setStatus(project.getStatus());
        dto.setCreatedAt(project.getCreatedAt());
        dto.setUpdatedAt(project.getUpdatedAt());

        if (project.getOwner() != null) {
            Developer owner = project.getOwner();
            dto.setOwner(new DeveloperSummaryDTO(
                    owner.getDeveloperId(),
                    owner.getName(),
                    owner.getEmail()
            ));
        }

        List<ProjectMemberSummaryDTO> memberDTOs = project.getMembers() == null
                ? List.of()
                : project.getMembers().stream().map(member -> {
                    ProjectMemberSummaryDTO mDto = new ProjectMemberSummaryDTO();
                    mDto.setId(member.getId());
                    mDto.setMemberRole(member.getMemberRole());
                    mDto.setJoinedAt(member.getJoinedAt());
                    if (member.getDeveloper() != null) {
                        mDto.setDeveloperId(member.getDeveloper().getDeveloperId());
                        mDto.setDeveloperName(member.getDeveloper().getName());
                        mDto.setDeveloperEmail(member.getDeveloper().getEmail());
                    }
                    return mDto;
                }).toList();
        dto.setMembers(memberDTOs);

        return dto;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
