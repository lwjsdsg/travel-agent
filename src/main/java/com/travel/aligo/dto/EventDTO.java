package com.travel.aligo.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class EventDTO {

    private String departureCity;  // 出发地
    private String destinationCity;  // 目的地
    private String departureDate;  // 出行时间
    private String returnCity;  // 返程地
    private String tripPurpose;  // 出行目的

    // 通过构造器初始化所有字段
    public EventDTO(String departureCity, String destinationCity, String departureDate, String returnCity, String tripPurpose) {
        this.departureCity = departureCity;
        this.destinationCity = destinationCity;
        this.departureDate = departureDate;
        this.returnCity = returnCity;
        this.tripPurpose = tripPurpose;
    }
}