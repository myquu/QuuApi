package com.quu.model;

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
public class EmergencyBlastHotkeyCategory {

	private int id;
	private String name;
	private String defaltImageURL;
	private String color;
	private String accessPin;
	private int hotQuuCount;
	
}
