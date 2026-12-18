package com.quu.service;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import com.quu.dao.IQuuDAO;
import com.quu.util.Constant;
import com.quu.model.BBCampaignIn;
import com.quu.model.BBCampaignOut;
import com.quu.model.BBScheduleIn;
import com.quu.model.BBScheduleOut;
import com.quu.model.BBScheduleOutWithStatus;
import com.quu.model.BBSchedulesIn;
import com.quu.model.BBCampaignsIn;
import com.quu.model.BBMessageIn;
import com.quu.model.CartAssignment;
import com.quu.model.EmergencyBlastHotkeyCategory;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.EmergencyBlastHotkeysIn;
import com.quu.model.NextupCampaignIn;
import com.quu.model.NextupCampaignOut;
import com.quu.model.NextupCampaignsIn;
import com.quu.model.NextupScheduleIn;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.RTLog;
import com.quu.model.RapidPlayout;
import com.quu.model.Station;
import com.quu.model.StationMaps;
import com.quu.model.TimeAvailablePerHour;
import com.quu.model.TimeAvailablePerHourOutput;
import com.quu.util.Scheduler;
import com.quu.util.Util;


@ApplicationScoped
public class QuuService implements IQuuService{

	@Inject
    private IQuuDAO quuDAO;
	
	public StationMaps getStations()
	{
		return quuDAO.getStations();
	}
	
	
	//Returns a map of campaign names and (their generated campaign Ids or -1 in case of error).
	public List<BBCampaignOut> saveBillboardsAndDependants(BBCampaignsIn billboardsWithActivateValue)
	{
		List<BBCampaignOut> campaignOutList = new ArrayList<>();		
		List<String> errantCampaignNames = new ArrayList<>();
		
		int activate = billboardsWithActivateValue.getActivate();  //0 or 1. Tells if the camp needs to be activated or not.
		
		List<BBCampaignIn> campaignList = billboardsWithActivateValue.getBillboardList();
		
		for(BBCampaignIn campaign : campaignList)
		{
			int status = 1;  //Reset for each campaign. Change status to -1 only in case of an error during creation of the campaign or its schedule.
			
			String imageUrl = campaign.getImageUrl(),
				imageName = null;
			
			if(imageUrl != null)
        	{
        		imageName = imageUrl.substring(imageUrl.lastIndexOf("/")+1);
        		campaign.setImageName(imageName);
        	}
			
			List<String> list = Util.setDPSFields(campaign.getRt1(), campaign.getRt2());
	    	
	    	if(list != null)
	    	{
	    		//Populate DPS fields using reflection
	    		try 
	    		{
	    			for(int i=0; i<list.size(); i++)
	        		{
		    			PropertyDescriptor pd = new PropertyDescriptor("dps"+(i+1), campaign.getClass());
		    			//Call setter on specified property (setDps1()) passing the value to set
		    			pd.getWriteMethod().invoke(campaign, list.get(i));
	        		}
			    } 
	    		catch (IntrospectionException | IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {}
	    	}
			
	    	int campaignId = quuDAO.saveBillboardAndRDSFields(campaign);  //The campaign is created deactive.
			
	    	BBScheduleOutWithStatus scheduleOutWithStatus = null;
	    	
			if(campaignId != -1)
			{
				//Copy the image to our imageserver
				if(imageName != null)
    	    	{
    	    		final String imageNameF = imageName;
    	    		
    	    		new Thread(() -> saveImageOnImageserver(imageUrl, "Campaigns/", campaignId, imageNameF)).start();
    	    	}
				
				if(campaign.getScheduleList() != null)
				{
					//These can be new or existing schedules for this campaign.
					scheduleOutWithStatus = saveBillboardSchedules(new BBSchedulesIn(campaignId, campaign.getScheduleList()), false);
				}
			}
			else  //In this path scheduleOutWithStatus will be null
			{
				status = -1;
			}
			
			//If the BB and its schedules were created successfully. scheduleOutWithStatus.getStatus() will be -1 if there was an error in creating any schedule. 
			if(status == 1 && scheduleOutWithStatus.getStatus() == 1)
			{	
				int active = 0;
				
				if(activate == 1)
				{
					active = quuDAO.activateBillboard(campaignId);  //status says successful activation or not. If the camp is incomplete, the P will not activate it.
				}
				
				campaignOutList.add(new BBCampaignOut(campaignId, campaign.getName(), scheduleOutWithStatus.getSchedules(), active));
			}
			//If there was an error in creating the campaign or any of its schedules or any schedule had times in wrong format then deactivate the campaign.
			else
			{
				quuDAO.deactivateBillboard(campaignId);
				
				errantCampaignNames.add(campaign.getName());
				campaignOutList.add(new BBCampaignOut(campaignId, campaign.getName(), null, 0));
			}
		}
			
		//If any campaign was activated or deactivated, clear the cache. Ordering of campaigns is set in the SP that activates the camp.
		//Exception: if activate was 1 but there was an error in creating the camp or its schedules then we will not activate so then the cache need not be cleared.
		if(activate == 1 || !errantCampaignNames.isEmpty())  //if(activate == 1 && (errantCampaignNames.isEmpty() || errantCampaignNames.size() < campaignList.size()))
		{
			/*new Thread(() -> {
				
				Util.clearQuuRDSCache();				
				//quuDAO.orderActiveRTCampaigns();
								
			}).start();*/
			new Thread(() -> {
				
				List<Integer> campaignIds = campaignOutList.stream().map(BBCampaignOut::getId).collect(Collectors.toList());
				//Convert the List<Integer> to a List<String>
		        List<String> stringIds = campaignIds.stream().map(String::valueOf).collect(Collectors.toList());
				
		        Util.clearQuuRDSCache(String.join(", ", stringIds), 1);				
				
			}).start();			
		}
		
		return campaignOutList;
	}
	
	//We add or edit schedules.
	public BBScheduleOutWithStatus saveBillboardSchedules(BBSchedulesIn schedules, boolean takeStatusAction)
	{
		List<BBScheduleOut> schedulesOutList = new ArrayList<>();
		
		int status = 1;  //Status changes to -1 if there is an error during creation of ANY schedule.
		
		int campaignId = schedules.getCampaignID();
				
		for(BBScheduleIn schedule : schedules.getScheduleList())
		{
			//If the times are not in mm:ss format then don't create the schedule. Activating a campaign with such a schedule will make GetJ2GCampaignData() throw error and bring the entire system down.
			if(!(schedule.getStart_time().matches("^[0-9]{2}:[0-9]{2}$") && schedule.getEnd_time().matches("^[0-9]{2}:[0-9]{2}$")))
			{
				status = -1;
			}
			else
			{
				int scheduleId = quuDAO.saveBillboardSchedule(campaignId, schedule);
				
				//If there was an error in creating the schedule
				if(scheduleId == -1)
				{
					status = -1;
				}
				
				schedulesOutList.add(new BBScheduleOut(scheduleId, schedule.getName()));  //Add even if scheduleId is -1 which indicates the schedule was not created.				
			}
		}
		
		//If it goes in the below block then we are adding schedules to an existing campaign which may or may not be active. We activate if there was no error in creating schedules.
		if(takeStatusAction)
		{
			if(status == 1)
			{
				status = quuDAO.activateBillboard(campaignId);  //successful activation or not								
			}
			//If there was an error in creating any of the schedules or any schedule had times in wrong format then deactivate the campaign.
			else
			{
				quuDAO.deactivateBillboard(campaignId);
			}
			
			/*new Thread(() -> {
				
				Util.clearQuuRDSCache();
				//quuDAO.orderActiveRTCampaigns();
				
			}).start();*/
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(campaignId), 1)).start();			
		}
		
		return new BBScheduleOutWithStatus(schedulesOutList, status);
	}
	
	public List<BBScheduleIn> getBillboardSchedules(int campaignId) 
	{
		return quuDAO.getBillboardSchedules(campaignId);
	}
	
	
	public int activateBillboard(int id)
	{
		int status = quuDAO.activateBillboard(id);
		
		if(status == 1)
		{
			//new Thread(() -> Util.clearQuuRDSCache()).start();
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 1)).start();			
		}
		
		return status;
	}
	
	public int deactivateBillboard(int id)
	{
		int status = quuDAO.deactivateBillboard(id);
		
		if(status == 1)
		{
			//new Thread(() -> Util.clearQuuRDSCache()).start();
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 1)).start();			
		}
		
		return status;
	}	
	
	public int deleteBillboard(int id)
	{
		int status = quuDAO.deleteBillboard(id);
		
		//The campaign being archived may be active or inactive. If it was active, it will get deactivated then archived. For that we need to clear the cache. Else its redundant.
		if(status == 1)
		{
			//new Thread(() -> Util.clearQuuRDSCache()).start();
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 1)).start();			
		}
		
		return status;
	}
	
	
	public List<EmergencyBlastHotkeyIn> getEmergencyblastHotkeys(int stationId)
	{
		return quuDAO.getEmergencyblastHotkeys(stationId);
	}
	
	public List<EmergencyBlastHotkeyCategory> getEmergencyblastHotkeyCategories(int stationId)
	{
		return quuDAO.getEmergencyblastHotkeyCategories(stationId);
	}
	
	//Saves the list of HotQuu campaigns (these include Emergency, Rotate with other BBs and Override other BBs). 
	//Activates the campaigns only if the activate value is 1. Otherwise is_active is set to 2 which means 'Ready' in the new UI. 
	//Returns the list of generated campaign Ids along with the campaign names and active status. In case of error in creating any campaign or any of its schedules, return -1 as the campaign Id for that campaign and deactivate that campaign. Activate or deactivate the campaigns in the end after processing all campaigns. Clear cache in the end if there was at least one activation or deactivation.
	public List<BBCampaignOut> saveEmergencyblastHotkeysAndDependants(EmergencyBlastHotkeysIn emergencyBlastHotkeysWithActivateValue)
    {
        //TBD: Al will pass the TZ and using that we will populate the start_date field and end_date field in the DB. These will be passed to the SP. 
        
        List<BBCampaignOut> campaignOutList = new ArrayList<>();        
        List<String> errantCampaignNames = new ArrayList<>();
        
        int activate = emergencyBlastHotkeysWithActivateValue.getActivate();  //0 or 1. Tells if the camp needs to be activated or not.
        
        List<EmergencyBlastHotkeyIn> campaignList = emergencyBlastHotkeysWithActivateValue.getEmergencyBlastList();
        
        //In the case of Emergency, options and duration fields are meaningless.
        for(EmergencyBlastHotkeyIn campaign : campaignList)
        {
            int status = 1;  //Reset for each campaign. Change status to -1 only in case of an error during creation of the campaign or its schedule.
                        
            String imageUrl = campaign.getImageUrl(),
                imageName = null;
            
            if(imageUrl != null)
            {
                imageName = imageUrl.substring(imageUrl.lastIndexOf("/")+1);
                campaign.setImageName(imageName);
            }    
            
            int campaignId = quuDAO.saveEmergencyblastHotkeysAndDependants(campaign);  //The campaign is created deactive.

            if(campaignId != -1)
            {
                //Copy the image to our imageserver
                if(imageName != null)
                {
                    final String imageNameF = imageName;                      
                    
                    new Thread(() -> saveImageOnImageserver(imageUrl, "EmergencyBlastCampaigns/", campaignId, imageNameF)).start();
                }                
            }
            else
            {
                status = -1;
            }
            
            //If the campaign was created successfully, status will be 1. 
            if(status == 1)
            {    
                int active = 0;
                
                if(activate == 1)
                {
                    active = activateEmergencyblastHotkey(campaignId, true);
                }
                
                campaignOutList.add(new BBCampaignOut(campaignId, campaign.getName(), null, active));
            }
            //If there was an error in creating the campaign or any of its schedules or any schedule had times in wrong format then deactivate the campaign.
            else
            {
                quuDAO.deactivateEmergencyblastHotkey(campaignId);  //This only makes sense for an existing campaign that is being updated. In case of a new campaign that failed to be created, this call will simply do nothing.
                
                errantCampaignNames.add(campaign.getName());
                campaignOutList.add(new BBCampaignOut(campaignId, campaign.getName(), null, 0));
            }
        }
            
        //If any campaign was activated or deactivated, clear the cache.
        //Exception: if activate was 1 but there was an error in creating the camp or its schedules then we will not activate so then the cache need not be cleared.
        if(activate == 1 || !errantCampaignNames.isEmpty())  //if(activate == 1 && (errantCampaignNames.isEmpty() || errantCampaignNames.size() < campaignList.size()))
        {
            new Thread(() -> {
                
                List<Integer> campaignIds = campaignOutList.stream().map(BBCampaignOut::getId).collect(Collectors.toList());
                
                //Convert the List<Integer> to a List<String>
                List<String> stringIds = campaignIds.stream().map(String::valueOf).collect(Collectors.toList());
                Util.clearQuuRDSCache(String.join(", ", stringIds), 6);
                                                    
            }).start();
        }
        
        return campaignOutList;
    }
	
	public int activateEmergencyblastHotkey(int id, boolean takeStatusAction)
	{
		//ret[0] is the type and ret[1] is the status.
		//Type will be (Emergency(type=0) or Blasts(type=1 - Rotate, type=2 - Override)). Status can be 0 or 1. 0 means the campaign was not activated because it was incomplete. 1 means successful activation.
		int[] ret = quuDAO.activateEmergencyblastHotkey(id);
		
		if(takeStatusAction && ret != null && ret[1] == 1)
		{
			//new Thread(() -> Util.clearQuuRDSCache()).start();
			//new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 6)).start();
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), ret[0] == 0 ? 6 : 7)).start();
			
			return 1;
		}
		
		return 0;
	}
	
	public int deactivateEmergencyblastHotkey(int id, boolean takeStatusAction)
	{
		int[] ret = quuDAO.deactivateEmergencyblastHotkey(id);
		
		if(takeStatusAction && ret != null && ret[1] == 1)
		{
			//new Thread(() -> Util.clearQuuRDSCache()).start();
			//new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 6)).start();
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), ret[0] == 0 ? 6 : 7)).start();
			
			return 1;
		}
		
		return 0;
	}
	
	
	//Returns a map of campaign names and (their generated campaign Ids or -1 in case of error).
	public List<NextupCampaignOut> saveNextupsAndDependants(NextupCampaignsIn nextupsWithActivateValue)
	{
		List<NextupCampaignOut> campaignOutList = new ArrayList<>();		
		List<String> errantCampaignNames = new ArrayList<>();
		
		int activate = nextupsWithActivateValue.getActivate();  //0 or 1. Tells if the camp needs to be activated or not.
		
		List<NextupCampaignIn> campaignList = nextupsWithActivateValue.getNextupList();
		
		for(NextupCampaignIn campaign : campaignList)
		{									
	    	int campaignId = quuDAO.saveNextupAndRDSFields(campaign);  //The campaign is created deactive.			   	
	    	
	    	int scheduleId = 0;
	    	
			if(campaignId != -1)
			{
				//There will only be 1 24-hr schedule so we either add the record or update it. Times will be hardcoded to 00:00 through 23:59.
				scheduleId = saveNextupSchedule(campaignId, campaign.getSchedule(), false);				
			}
						
			//If the BB and its schedules were created successfully. 
			if(campaignId != -1 && scheduleId != -1)
			{	
				int active = 0;
				
				if(activate == 1)
				{
					active = quuDAO.activateNextup(campaignId);  //status says successful activation or not.
				}
				
				campaignOutList.add(new NextupCampaignOut(campaignId, campaign.getName(), active));
			}
			//If there was an error in creating the campaign or its schedule then deactivate the campaign.
			else
			{
				quuDAO.deactivateNextup(campaignId);
				
				errantCampaignNames.add(campaign.getName());
				campaignOutList.add(new NextupCampaignOut(campaignId, campaign.getName(), 0));
			}
		}
			
		//If any campaign was activated or deactivated, clear the cache.
		//Exception: if activate was 1 but there was an error in creating the camp or its schedule then we will not activate so then the cache need not be cleared.
		if(activate == 1 || !errantCampaignNames.isEmpty())  //if(activate == 1 && (errantCampaignNames.isEmpty() || errantCampaignNames.size() < campaignList.size()))
		{
			new Thread(() -> {
				
				List<Integer> campaignIds = campaignOutList.stream().map(NextupCampaignOut::getId).collect(Collectors.toList());
				//Convert the List<Integer> to a List<String>
		        List<String> stringIds = campaignIds.stream().map(String::valueOf).collect(Collectors.toList());
				
		        Util.clearQuuRDSCache(String.join(", ", stringIds), 15);				
				
			}).start();			
		}
		
		return campaignOutList;
	}
	
	//Edit the schedule for a campaign.
	public int saveNextupSchedule(int campaignId, NextupScheduleIn schedule, boolean takeStatusAction)
	{
		int status = 1;
	
		//If the times are not in mm:ss format then don't create the schedule. Activating a campaign with such a schedule will make GetJ2GCampaignData() throw error and bring the entire system down.
		if(!(schedule.getStart_time().matches("^[0-9]{2}:[0-9]{2}$") && schedule.getEnd_time().matches("^[0-9]{2}:[0-9]{2}$")))
		{
			status = -1;			
		}
		else
		{		
			int scheduleId = quuDAO.saveNextupSchedule(campaignId, schedule);
			
			//If there was an error in creating the schedule
			if(scheduleId == -1)
			{
				status = -1;
			}
		}
		
		if(takeStatusAction)
		{
			if(status == 1)
			{
				status = quuDAO.activateNextup(campaignId);  //successful activation or not								
			}
			//If there was an error in creating the schedule then deactivate the campaign.
			else
			{
				quuDAO.deactivateNextup(campaignId);
			}
			
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(campaignId), 15)).start();			
		}
		
		return status;
	}
	
	public NextupScheduleIn getNextupSchedule(int campaignId) 
	{
		return quuDAO.getNextupSchedule(campaignId);
	}
	
	
	public int activateNextup(int id)
	{
		int status = quuDAO.activateNextup(id);
		
		if(status == 1)
		{
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 15)).start();			
		}
		
		return status;
	}
	
	public int deactivateNextup(int id)
	{
		int status = quuDAO.deactivateNextup(id);
		
		if(status == 1)
		{
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 15)).start();			
		}
		
		return status;
	}	
	
	public int deleteNextup(int id)
	{
		int status = quuDAO.deleteNextup(id);
		
		//The campaign being archived may be active or inactive. If it was active, it will get deactivated then archived. For that we need to clear the cache. Else its redundant.
		if(status == 1)
		{
			new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 15)).start();			
		}
		
		return status;
	}
	
	/////////////////////////////////////////  HELPER METHODS  /////////////////////////////////////////
	
	private void saveImageOnImageserver(String imageUrl, String folder, int id, String imageName)
    {
    	Map<String, String> params = new HashMap<String, String>();
		params.put("downloadFile", imageUrl);
		params.put("imagePath", folder + id);
		params.put("fileName", imageName);
		params.put("requestFrom", "QuuAPI");
		
		Util.getWebResponse(Constant.SAVEIMAGESERVICE_URL, params, false);
    }	
	
}