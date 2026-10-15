package com.quu.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class RTAffidavitSummary {

	@JsonProperty("report_start_date") private String reportStartDate;
	@JsonProperty("report_end_date") private String reportEndDate;
	@JsonProperty("qid") private String qid;
	@JsonProperty("sid") private String sid;
	@JsonProperty("group") private String group;
	@JsonProperty("call_letters") private String callLetters;
	@JsonProperty("cart_number") private String cartNumber;
	@JsonProperty("market") private String market;
	@JsonProperty("advertiser_name") private String advertiserName;
	@JsonProperty("order_name") private String orderName;
	private int typeId;  //Not sent out by itself, but used to derive campaign_lookupId.
	@JsonProperty("type") private String type;
	@JsonProperty("contract_number") private String contractNumber;
	@JsonProperty("quus_sent") private int quusSent;
	@JsonProperty("quu_text") private String quuText;
	@JsonProperty("start_date") private String startDate;
	@JsonProperty("end_date") private String endDate;
	@JsonProperty("quu_campaign_id") private int quuCampaignId;
	@JsonProperty("date_created") private String dateCreated;
	@JsonProperty("created_by") private String createdBy;
	@JsonProperty("preview_url") private String previewUrl;
	@JsonProperty("campaign_lookupId")  //Derived field. The getter is called automatically when Jackson serializes RTAffidavitSummary into the API’s JSON response.
	public String getCampaignLookupId()
	{
		return quuCampaignId + "-" + typeId;
	}
}
