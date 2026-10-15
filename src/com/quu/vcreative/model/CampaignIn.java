package com.quu.vcreative.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;


@NoArgsConstructor  //This is needed to deserialize from the JSON to object in controller.
//@RequiredArgsConstructor  //picks only those fields that are marked @NonNull
@AllArgsConstructor
@Getter
@Setter
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)  //This is so fields passed from controller but not declared here are ignored.
public class CampaignIn {

	//@JsonIgnore
	private String VC_advertiser_ID;
	
	@JsonProperty("VC_advertiser")
	private String advertiserName;
	
	@JsonProperty
	private String VC_POID;
	
	@JsonProperty("VC_PO_name")
	private String orderName;
		
	//@JsonProperty("VC_source")
	//private String source;
	
	@JsonProperty("LineItems")
	private List<LineItemIn> lineItems;
}