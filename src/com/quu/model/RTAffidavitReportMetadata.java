package com.quu.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RTAffidavitReportMetadata {

	private String group;
	@JsonProperty("generated_at") private String generatedAt;
	@JsonProperty("period_start") private String periodStart;
	@JsonProperty("period_end") private String periodEnd;
	@JsonProperty("record_count") private int recordCount;
}
