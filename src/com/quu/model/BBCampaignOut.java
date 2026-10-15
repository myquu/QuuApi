package com.quu.model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
//Used for BBs and EmergencyBlasts
public class BBCampaignOut {

	private int id;  
	private String name;
	private List<BBScheduleOut> schedules;
	private int active;	
	
}
