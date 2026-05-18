package com.travel.aligo.memory.longterm.service;

import com.travel.aligo.memory.longterm.entity.UserPreference;
import com.travel.aligo.memory.longterm.repository.UserPreferenceRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class PreferenceServiceImpl implements PreferenceService {

    private final UserPreferenceRepository repository;
    private final PreferenceKeyNormalizer keyNormalizer;

    public PreferenceServiceImpl(UserPreferenceRepository repository,
                                 PreferenceKeyNormalizer keyNormalizer) {
        this.repository = repository;
        this.keyNormalizer = keyNormalizer;
    }

    @Override
    public void save(String userId, String key, String value) {
        append(userId, key, value);
    }

    @Override
    public void append(String userId, String rawKey, String value) {
        if (value == null || value.isBlank()) {
            return;
        }

        // 第一步：用 OpenAI 标准化 key
        String normalizedKey = keyNormalizer.normalize(rawKey);

        List<UserPreference> existingList = repository.findByUserId(userId);
        UserPreference existing = existingList.stream()
                .filter(p -> normalizedKey.equals(p.getType()))
                .findFirst()
                .orElse(null);

        if (existing == null) {
            UserPreference p = new UserPreference();
            p.setUserId(userId);
            p.setType(normalizedKey);
            p.setValue(value.trim());
            p.setUpdateTime(LocalDateTime.now());
            repository.save(p);
        } else {
            String merged = mergeValue(existing.getValue(), value);
            existing.setValue(merged);
            existing.setUpdateTime(LocalDateTime.now());
            repository.save(existing);
        }
    }

    @Override
    public void overwrite(String userId, String rawKey, String value) {
        if (value == null || value.isBlank()) {
            return;
        }

        // 第一步：用 OpenAI 标准化 key
        String normalizedKey = keyNormalizer.normalize(rawKey);

        List<UserPreference> existingList = repository.findByUserId(userId);
        UserPreference existing = existingList.stream()
                .filter(p -> normalizedKey.equals(p.getType()))
                .findFirst()
                .orElse(null);

        if (existing == null) {
            UserPreference p = new UserPreference();
            p.setUserId(userId);
            p.setType(normalizedKey);
            p.setValue(value.trim());
            p.setUpdateTime(LocalDateTime.now());
            repository.save(p);
        } else {
            existing.setValue(value.trim());
            existing.setUpdateTime(LocalDateTime.now());
            repository.save(existing);
        }
    }

    private String mergeValue(String oldValue, String newValue) {
        Set<String> set = new LinkedHashSet<>();

        if (oldValue != null && !oldValue.isBlank()) {
            for (String v : oldValue.split(",")) {
                if (!v.isBlank()) {
                    set.add(v.trim());
                }
            }
        }

        if (newValue != null && !newValue.isBlank()) {
            for (String v : newValue.split(",")) {
                if (!v.isBlank()) {
                    set.add(v.trim());
                }
            }
        }

        return String.join(",", set);
    }

    @Override
    public List<UserPreference> get(String userId) {
        return repository.findByUserId(userId);
    }
}