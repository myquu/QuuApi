package com.quu.service;

import java.util.List;
import java.util.Map;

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
import com.quu.model.NextupCampaignOut;
import com.quu.model.NextupCampaignsIn;
import com.quu.model.NextupScheduleIn;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.RTLog;
import com.quu.model.RapidPlayout;
import com.quu.model.StationMaps;
import com.quu.model.TimeAvailablePerHour;
import com.quu.model.TimeAvailablePerHourOutput;

public interface IQuuService {

	public StationMaps getStations();
	
	
	public List<BBCampaignOut> saveBillboardsAndDependants(BBCampaignsIn billboardsWithActivateValue);
	
	public BBScheduleOutWithStatus saveBillboardSchedules(BBSchedulesIn schedules, boolean takeStatusAction);
	
	public List<BBScheduleIn> getBillboardSchedules(int campaignId);
	
	public int activateBillboard(int id);
	
	public int deactivateBillboard(int id);
	
	public int deleteBillboard(int id);
	
	
	public List<EmergencyBlastHotkeyIn> getEmergencyblastHotkeys(int stationId);
	
	public List<EmergencyBlastHotkeyCategory> getEmergencyblastHotkeyCategories(int stationId);
	
	public List<BBCampaignOut> saveEmergencyblastHotkeysAndDependants(EmergencyBlastHotkeysIn emergencyBlastHotkeysWithActivateValue);
	
	public int activateEmergencyblastHotkey(int id, boolean takeStatusAction);
	
	public int deactivateEmergencyblastHotkey(int id, boolean takeStatusAction);	
	
	
	public List<NextupCampaignOut> saveNextupsAndDependants(NextupCampaignsIn nextupsWithActivateValue);
	
	public int saveNextupSchedule(int campaignId, NextupScheduleIn schedule, boolean takeStatusAction);
	
	public NextupScheduleIn getNextupSchedule(int campaignId);
	
	public int activateNextup(int id);
	
	public int deactivateNextup(int id);
	
	public int deleteNextup(int id);
	
}
