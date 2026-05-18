package com.travel.aligo.memory.longterm.dto;

import lombok.Data;

@Data
public class MemoryExtractResult {

    private String type;   // preference / trip / none
    private String key;
    private String value;

}
