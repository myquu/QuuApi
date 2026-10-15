package com.quu.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RTAffidavitLog {

	private String airedAt;
	private int type;
	private int durationSeconds;
	private String rt1;
	private String rt2;
	private String cartNumber;
	private long campaignId;
	private String inputArtist;
	private String inputTitle;
	private String category;
	private String quuImageUrl;
	private String advertiser;  //This comes from specific campaign tables.
}
