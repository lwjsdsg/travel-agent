package com.travel.aligo.ai;

import java.util.List;

public interface AiService {

    String chat(String prompt);

    List<Float> embedding(String input);

}
