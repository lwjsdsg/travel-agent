package com.travel.aligo.memory.longterm.service;

import com.travel.aligo.memory.longterm.entity.UserPreference;
import java.util.List;

public interface PreferenceService {

    void save(String userId, String type, String value);

    void append(String userId, String type, String value);

    void overwrite(String userId, String type, String value);

    List<UserPreference> get(String userId);
}