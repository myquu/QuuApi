package com.quu.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AccessLevel;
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
public class EmergencyBlastHotkeyIn {

	private int id;
	private String name;
	private int type;
	private int minutesAlive;
	private int duration;
	private String category;
	private String rt1;
    private String rt2;
	private String imageUrl;
    //The image name is not passed from controller. It is a constant that will be saved only if image param comes with a value from controller.
  	private String imageName;  	
  	
	private List<String> radio_station_ids;
	private List<String> option_ids;
	  	
  	//This is not an attribute of the BBCampaign post. It is set outside but we use that value inside every campaign.
  	private int activate;
  	
}
