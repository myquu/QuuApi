package com.quu.dao;

import java.util.List;
import java.util.Map;

import com.quu.model.AdSyncAudit;
import com.quu.model.CartAssignment;
import com.quu.model.QuuVN;
import com.quu.model.RTAffidavitLog;
import com.quu.model.RTAffidavitSummary;
import com.quu.model.RTLog;
import com.quu.model.RapidPlayout;
import com.quu.model.TimeAvailablePerHour;

public interface IReportDAO {

	public List<RTLog> getRTLogs(int stationId, String stationCurrentDate);

	public List<RTAffidavitLog> getRTAffidavit(String rtIds, String bizIds, String qtcIds, String upNextIds, int stationId, String startDate, String endDate);


	public List<RTAffidavitSummary> getRTAffidavitSummary(String groupCode, String reportStartDate, String reportEndDate);
	
	
	public List<CartAssignment> getCartAssignmentHistory(int campaignId);
	
	
	public Map<Integer, TimeAvailablePerHour> getTimeAvailablePerHour(int stationId, String date);
	
	
	public List<RapidPlayout> getRapidPlayout(int id);
	
	
	public List<QuuVN> getQuuVN(String ids, String startDate, String endDate);
	
	
	public List<AdSyncAudit> getAdSyncAudit(String marketName, String startDate, String endDate);
}
