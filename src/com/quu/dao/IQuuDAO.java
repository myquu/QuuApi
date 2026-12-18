package com.quu.dao;

import java.util.List;
import java.util.Map;

import com.quu.model.BBCampaignIn;
import com.quu.model.BBMessageIn;
import com.quu.model.BBScheduleIn;
import com.quu.model.CartAssignment;
import com.quu.model.EmergencyBlastHotkeyCategory;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.NextupCampaignIn;
import com.quu.model.NextupCampaignOut;
import com.quu.model.NextupCampaignsIn;
import com.quu.model.NextupScheduleIn;
import com.quu.model.RTLog;
import com.quu.model.RapidPlayout;
import com.quu.model.Station;
import com.quu.model.StationMaps;
import com.quu.model.TimeAvailablePerHour;

public interface IQuuDAO {

	public StationMaps getStations();
	
		
	public int saveBillboardAndRDSFields(BBCampaignIn campaign);	
	
	public int saveBillboardSchedule(int campaignId, BBScheduleIn schedule);
	
	public List<BBScheduleIn> getBillboardSchedules(int campaignId);
	
	public int activateBillboard(int campaignId);
	
	public int deactivateBillboard(int campaignId);
	
	public int deleteBillboard(int campaignId);
	
	public void orderActiveRTCampaigns();
	
	public void addStationNoAutomationSchedule(int campaignId);
	
	
	public List<EmergencyBlastHotkeyIn> getEmergencyblastHotkeys(int stationId);
	
	public List<EmergencyBlastHotkeyCategory> getEmergencyblastHotkeyCategories(int stationId);
	
	public int saveEmergencyblastHotkeysAndDependants(EmergencyBlastHotkeyIn campaign);
	
	public int[] activateEmergencyblastHotkey(int id);
	
	public int[] deactivateEmergencyblastHotkey(int id);	
	
	
	public int saveNextupAndRDSFields(NextupCampaignIn nextupsWithActivateValue);
	
	public int saveNextupSchedule(int campaignId, NextupScheduleIn schedule);
	
	public NextupScheduleIn getNextupSchedule(int campaignId);
	
	public int activateNextup(int id);
	
	public int deactivateNextup(int id);
	
	public int deleteNextup(int id);
}
