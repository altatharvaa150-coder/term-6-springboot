package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (isBlank(skill)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill query parameter is required");
        }
        return developerRepository.findDevelopersBySkill(skill.trim()).stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        validateRequiredFields(
                requestDTO.getName(),
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getBio(),
                requestDTO.getYearsOfExperience()
        );

        String email = requestDTO.getEmail().trim();
        String phone = requestDTO.getPhoneNumber().trim();
        String githubUrl = normalizeOptional(requestDTO.getGithubUrl());
        String linkedInUrl = normalizeOptional(requestDTO.getLinkedInUrl());

        validateUniqueFields(null, email, phone, githubUrl, linkedInUrl);

        Developer developer = new Developer();
        developer.setName(requestDTO.getName().trim());
        developer.setEmail(email);
        developer.setPhoneNumber(phone);
        developer.setBio(requestDTO.getBio().trim());
        developer.setCity(normalizeOptional(requestDTO.getCity()));
        developer.setYearsOfExperience(requestDTO.getYearsOfExperience());
        developer.setGithubInURL(githubUrl);
        developer.setLinkedInURL(linkedInUrl);
        developer.setSkills(resolveSkills(requestDTO.getSkills()));

        Developer saved = developerRepository.save(developer);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        validateRequiredFields(
                requestDTO.getName(),
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getBio(),
                requestDTO.getYearsOfExperience()
        );

        String email = requestDTO.getEmail().trim();
        String phone = requestDTO.getPhoneNumber().trim();
        String githubUrl = normalizeOptional(requestDTO.getGithubUrl());
        String linkedInUrl = normalizeOptional(requestDTO.getLinkedInUrl());

        validateUniqueFields(developerId, email, phone, githubUrl, linkedInUrl);

        existing.setName(requestDTO.getName().trim());
        existing.setEmail(email);
        existing.setPhoneNumber(phone);
        existing.setBio(requestDTO.getBio().trim());
        existing.setCity(normalizeOptional(requestDTO.getCity()));
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(githubUrl);
        existing.setLinkedInURL(linkedInUrl);
        existing.setSkills(resolveSkills(requestDTO.getSkills()));

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        if (requestDTO.getName() != null) {
            if (isBlank(requestDTO.getName())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
            }
            existing.setName(requestDTO.getName().trim());
        }

        if (requestDTO.getEmail() != null) {
            if (isBlank(requestDTO.getEmail())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email must not be blank");
            }
            String email = requestDTO.getEmail().trim();
            checkUniqueConflict(developerId, developerRepository.findByEmail(email), "Email already in use");
            existing.setEmail(email);
        }

        if (requestDTO.getPhoneNumber() != null) {
            if (isBlank(requestDTO.getPhoneNumber())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone number must not be blank");
            }
            String phone = requestDTO.getPhoneNumber().trim();
            checkUniqueConflict(developerId, developerRepository.findByPhoneNumber(phone), "Phone number already in use");
            existing.setPhoneNumber(phone);
        }

        if (requestDTO.getBio() != null) {
            if (isBlank(requestDTO.getBio())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bio must not be blank");
            }
            existing.setBio(requestDTO.getBio().trim());
        }

        if (requestDTO.getCity() != null) {
            existing.setCity(normalizeOptional(requestDTO.getCity()));
        }

        if (requestDTO.getYearsOfExperience() != null) {
            if (requestDTO.getYearsOfExperience() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Years of experience cannot be negative");
            }
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }

        if (requestDTO.getGithubUrl() != null) {
            String githubUrl = normalizeOptional(requestDTO.getGithubUrl());
            if (githubUrl != null) {
                checkUniqueConflict(developerId, developerRepository.findByGithubInURL(githubUrl), "GitHub URL already in use");
            }
            existing.setGithubInURL(githubUrl);
        }

        if (requestDTO.getLinkedInUrl() != null) {
            String linkedInUrl = normalizeOptional(requestDTO.getLinkedInUrl());
            if (linkedInUrl != null) {
                checkUniqueConflict(developerId, developerRepository.findByLinkedInURL(linkedInUrl), "LinkedIn URL already in use");
            }
            existing.setLinkedInURL(linkedInUrl);
        }

        if (requestDTO.getSkills() != null) {
            existing.setSkills(resolveSkills(requestDTO.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));
    }

    private void validateRequiredFields(String name, String email, String phoneNumber, String bio, Double yearsOfExperience) {
        if (isBlank(name) || isBlank(email) || isBlank(phoneNumber) || isBlank(bio)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "name, email, phoneNumber, and bio are required");
        }
        if (yearsOfExperience != null && yearsOfExperience < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "yearsOfExperience cannot be negative");
        }
    }

    private void validateUniqueFields(Long currentId, String email, String phone, String githubUrl, String linkedInUrl) {
        checkUniqueConflict(currentId, developerRepository.findByEmail(email), "Email already in use");
        checkUniqueConflict(currentId, developerRepository.findByPhoneNumber(phone), "Phone number already in use");
        if (githubUrl != null) {
            checkUniqueConflict(currentId, developerRepository.findByGithubInURL(githubUrl), "GitHub URL already in use");
        }
        if (linkedInUrl != null) {
            checkUniqueConflict(currentId, developerRepository.findByLinkedInURL(linkedInUrl), "LinkedIn URL already in use");
        }
    }

    private void checkUniqueConflict(Long currentId, Optional<Developer> existing, String message) {
        if (existing.isPresent() && !existing.get().getDeveloperId().equals(currentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }

    private List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, String> uniqueNames = new LinkedHashMap<>();
        for (String raw : skillNames) {
            if (!isBlank(raw)) {
                String trimmed = raw.trim();
                uniqueNames.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }
        List<Skill> resolved = new ArrayList<>();
        for (String name : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name, "General")));
            resolved.add(skill);
        }
        return resolved;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String normalizeOptional(String value) {
        if (isBlank(value)) {
            return null;
        }
        return value.trim();
    }
}
