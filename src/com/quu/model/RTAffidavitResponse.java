package com.quu.model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RTAffidavitResponse {

	private RTAffidavitMetadata report;
	private List<RTAffidavitRecord> records;
}
