package com.quu.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

//This class is used with createBillboardsAndDependants.

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)

public class NextupCampaignIn {
	
	private int id;  //If null is passed it will have its default value of 0  
	private String name;
    private String advertiser;
    private String type;
    private String start_date;
    private String end_date;    
        
    private String rt1;
    private String rt2;
    
    
  	//This is not an attribute of the BBCampaign post. It is set outside but we use that value inside every campaign.
  	private int activate;
        
    @JsonProperty("schedule")	
	private NextupScheduleIn schedule;
}
