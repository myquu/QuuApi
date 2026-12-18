package com.quu.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true) 
public class NextupScheduleIn {

	private String name;
	
	private String start_time = "00:00";  //If JSON omits this attribute, then default to this value
	private String end_time = "23:59";
	
    private List<String> radio_station_ids;
    private List<String> day_ids;
}
