package com.quu.vcreative.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@NoArgsConstructor  //This is needed to deserialize from the JSON to object in controller.
@AllArgsConstructor
@Getter
@Setter

public class CampaignOut {

	@JsonProperty("VC_POID")
	private String vcPoid;  //If we used the exact case as above then a duplicate attribute gets created with the same name but with the first letter in small case.
	
	@JsonProperty("LineItems")
	private List<LineItemOut> lineItems;
		
}