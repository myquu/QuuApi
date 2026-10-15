package com.quu.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RTAffidavitMetadata {

	private String name;
	private List<String> stations;
	@JsonProperty("period_start") private String periodStart;
	@JsonProperty("period_end") private String periodEnd;
	@JsonProperty("record_count") private int recordCount;
	@JsonProperty("campaign_ids") private List<Long> campaignIds;
}
