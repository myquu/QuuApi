package com.quu.model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RTAffidavitSummaryResponse {

	private RTAffidavitReportMetadata report;
	private List<RTAffidavitSummary> records;
}
