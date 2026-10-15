package com.quu.service;

import java.util.List;
import java.util.Map;

import com.quu.model.AdSyncAudit;
import com.quu.model.BBCampaignIn;
import com.quu.model.BBCampaignOut;
import com.quu.model.BBSchedulesIn;
import com.quu.model.BBCampaignsIn;
import com.quu.model.BBScheduleIn;
import com.quu.model.BBScheduleOutWithStatus;
import com.quu.model.CartAssignment;
import com.quu.model.EmergencyBlastHotkeyCategory;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.EmergencyBlastHotkeysIn;
import com.quu.model.QuuVN;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.RTLog;
import com.quu.model.RTAffidavitResponse;
import com.quu.model.RTAffidavitSummaryResponse;
import com.quu.model.RapidPlayout;
import com.quu.model.StationMaps;
import com.quu.model.TimeAvailablePerHour;
import com.quu.model.TimeAvailablePerHourOutput;

public interface IReportService {

	public List<RTLog> getRTLogs(String sid);

	public RTAffidavitResponse getRTAffidavit(String campaignIds, String stationId, String startDate, String endDate);

	public RTAffidavitSummaryResponse getRTAffidavitSummary(String groupCode, String yearMonth);
	
	
	public List<CartAssignment> getCartAssignmentHistory(int campaignId);
	
	
	public TimeAvailablePerHourOutput getTimeAvailablePerHour(String sid, String date); 
	
	
	public List<RapidPlayout> getRapidPlayout(int id);
	
	
	public List<QuuVN> getQuuVN(String ids, String startDate, String endDate);
	
	
	public List<AdSyncAudit> getAdSyncAudit(String marketName);
}
