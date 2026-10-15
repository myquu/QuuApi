package com.quu.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)

public class EmergencyBlastHotkeysIn {
    
	@JsonProperty("emergencyBlasts")	
	private List<EmergencyBlastHotkeyIn> emergencyBlastList;
	private int activate;
	
}