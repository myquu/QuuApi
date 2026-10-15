package com.quu.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RTAffidavitRecord {

	private String call_letters;
	private String qid;
	@JsonProperty("aired_at") private String airedAt;
	@JsonProperty("duration_seconds") private int durationSeconds;
	@JsonProperty("type") private String type;
	@JsonProperty("quu_text") private String quuText;
	@JsonProperty("cart_number") private String cartNumber;
	@JsonProperty("quu_campaign_id") private long campaignId;
	@JsonProperty("input_artist") private String inputArtist;
	@JsonProperty("input_title") private String inputTitle;
	private String category;
	@JsonProperty("quu_image_url") private String quuImageUrl;
	@JsonProperty("advertiser_name") private String advertiser;
}
