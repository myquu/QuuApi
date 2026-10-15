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

public class AdSyncAudit {

	private int QID;
	private String callLetters;
	private String market;
	private String group;
	private String orderName;
	private String advertiserName;
	private String type;
	private int campaignId;
	private String startDate;
	private String endDate;
	private String createdOn;
	private String createdBy;
	private String previewUrl;
	private String QuuText;
	private String cartNos;
	private int QuusSent;
	private String reportStartDate;
	private String reportEndDate;
	
}
