package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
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

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        if (isBlank(requestDTO.getTitle()) || isBlank(requestDTO.getDescription()) || requestDTO.getOwnerId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "title, description, and ownerId are required");
        }

        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());

        Project project = new Project();
        project.setTitle(requestDTO.getTitle().trim());
        project.setDescription(requestDTO.getDescription().trim());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        applyMembers(project, requestDTO.getMembers());

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        return ProjectResponseDTO.from(findProjectOrThrow(projectId));
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);

        if (isBlank(requestDTO.getTitle())
                || isBlank(requestDTO.getDescription())
                || requestDTO.getStatus() == null
                || requestDTO.getOwnerId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "title, description, status, and ownerId are required for PUT");
        }

        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());

        existing.setTitle(requestDTO.getTitle().trim());
        existing.setDescription(requestDTO.getDescription().trim());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        applyMembers(existing, requestDTO.getMembers());

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);

        if (requestDTO.getTitle() != null) {
            if (isBlank(requestDTO.getTitle())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must not be blank");
            }
            existing.setTitle(requestDTO.getTitle().trim());
        }

        if (requestDTO.getDescription() != null) {
            if (isBlank(requestDTO.getDescription())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not be blank");
            }
            existing.setDescription(requestDTO.getDescription().trim());
        }

        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }

        if (requestDTO.getOwnerId() != null) {
            existing.setOwner(findDeveloperOrThrow(requestDTO.getOwnerId()));
        }

        if (requestDTO.getMembers() != null) {
            applyMembers(existing, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (isBlank(skill)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill query parameter is required");
        }
        return projectRepository.findProjectsBySkill(skill.trim()).stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId).stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));
    }

    private void applyMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        if (memberRequests == null) {
            project.getMembers().clear();
            return;
        }

        Set<Long> requestedDeveloperIds = new HashSet<>();
        for (ProjectMemberRequestDTO item : memberRequests) {
            if (item.getDeveloperId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Member developerId is required");
            }
            if (!requestedDeveloperIds.add(item.getDeveloperId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Duplicate member developerId: " + item.getDeveloperId());
            }
        }

        Map<Long, ProjectMember> existingByDevId = new HashMap<>();
        for (ProjectMember existing : project.getMembers()) {
            existingByDevId.put(existing.getDeveloper().getDeveloperId(), existing);
        }

        project.getMembers().removeIf(m -> !requestedDeveloperIds.contains(m.getDeveloper().getDeveloperId()));

        for (ProjectMemberRequestDTO item : memberRequests) {
            MemberRole role = item.getRole() != null ? item.getRole() : MemberRole.CONTRIBUTOR;
            ProjectMember existingMember = existingByDevId.get(item.getDeveloperId());
            if (existingMember != null) {
                existingMember.setMemberRole(role);
            } else {
                Developer dev = findDeveloperOrThrow(item.getDeveloperId());
                ProjectMember member = new ProjectMember();
                member.setProject(project);
                member.setDeveloper(dev);
                member.setMemberRole(role);
                project.getMembers().add(member);
            }
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
