package com.quu.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import com.quu.model.BBCampaignOut;
import com.quu.model.BBSchedulesIn;
import com.quu.model.BBCampaignsIn;
import com.quu.model.BBScheduleIn;
import com.quu.model.BBScheduleOutWithStatus;
import com.quu.model.EmergencyBlastHotkeyCategory;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.EmergencyBlastHotkeysIn;
import com.quu.model.NextupCampaignOut;
import com.quu.model.NextupCampaignsIn;
import com.quu.model.NextupScheduleIn;
import com.quu.model.Station;
import com.quu.model.StationMaps;
import com.quu.service.IQuuService;
import com.quu.util.Util;


@Path("/")
public class QuuController {

	@Inject
	private IQuuService quuService;
	
	//Gets details of all stations in the database.
	@GET
	@Path("/stations")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getStations() 
	{
		StationMaps stationMaps = quuService.getStations();
		
		Map<String, Station> stationMap = stationMaps.getStationCallLettersMap();
		
		List<Station> stationList = new ArrayList<>();
		
		for (Map.Entry<String, Station> entry : stationMap.entrySet()) 
		{
			Station station = entry.getValue();
			stationList.add(station);
		}
		
		return Response.status(Response.Status.OK).entity(stationList).build(); 
	}	
	
	
	//Creates/Updates billboards including its RT text and schedule from the data Post. There can be multiple BBs in a post.
	@POST
	@Path("/billboard/save")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response saveBillboardsAndDependants(BBCampaignsIn billboardsWithActivateValue)
	{
		List<BBCampaignOut> status = quuService.saveBillboardsAndDependants(billboardsWithActivateValue);
		
		return Response.status(Response.Status.OK).entity(status).build();		
	}
	
	//This is a subset of the above method. Creates schedules for a billboard (whose id is posted) that's already created. There can be multiple schedules each having multiple days, options and stations.
	//Before making this POST the campaign is created from the UI with a schedule (that includes station) and activated. This means there is at least 1 entry for it qrt_station_campaigns_order table.
	@POST
	@Path("/billboardSchedules/save")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response saveBillboardSchedules(BBSchedulesIn schedules)
	{
		BBScheduleOutWithStatus scheduleOutWithStatus = quuService.saveBillboardSchedules(schedules, true);
		
		if(scheduleOutWithStatus.getStatus() == 1)
			return Response.status(Response.Status.OK).entity(scheduleOutWithStatus.getSchedules()).build();
		else
			return Response.status(Response.Status.PARTIAL_CONTENT).entity(scheduleOutWithStatus.getSchedules()).build();
	}	
	
	@GET
	@Path("/billboardSchedules")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getBillboardSchedules(@QueryParam("id") int id) 
	{
		List<BBScheduleIn> schedules = quuService.getBillboardSchedules(id);
		
		return Response.status(Response.Status.OK).entity(schedules).build();
	}
	
	@POST
	@Path("/billboard/activate/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response activateBillboard(@PathParam("id") int id, @QueryParam("origine") String origine) 
	{
		Util.logQueryString("Activate Billboard called for id: " + id + " from: " + origine);
		
		int status = quuService.activateBillboard(id);
		
		Util.logQueryString("Activate Billboard " + id + " from: " + origine + " Status: " + status);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/billboard/deactivate/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response deactivateBillboard(@PathParam("id") int id, @QueryParam("origine") String origine) 
	{
		//Util.logQueryString("Deactivate Billboard called for id: " + id + " from: " + origine);
		
		int status = quuService.deactivateBillboard(id);
		
		Util.logQueryString("Deactivate Billboard " + id + " from: " + origine + " Status: " + status);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/billboard/delete/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response deleteBillboard(@PathParam("id") int id) 
	{			
		int status = quuService.deleteBillboard(id);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
		
	//Gets the list all emergencyblast campaigns of hotkey type.
	@GET
	@Path("/emergencyblast/hotkeys")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getEmergencyblastHotkeys(@QueryParam("stationId") int stationId) 
	{
		List<EmergencyBlastHotkeyIn> list = quuService.getEmergencyblastHotkeys(stationId);
		
		return Response.status(Response.Status.OK).entity(list).build(); 
	}
	
	//Gets the list all hotkey categories. Hotkey includes both Blasts and Emergencies.
	@GET
	@Path("/emergencyblast/hotkey/categories")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getEmergencyblastHotkeyCategories(@QueryParam("stationId") int stationId) 
	{
		List<EmergencyBlastHotkeyCategory> list = quuService.getEmergencyblastHotkeyCategories(stationId);
		
		return Response.status(Response.Status.OK).entity(list).build(); 
	}
	
	@POST
	@Path("/emergencyblast/hotkey/save")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response saveEmergencyblastHotkey(EmergencyBlastHotkeysIn emergencyBlastHotkeysWithActivateValue)
	{
		List<BBCampaignOut> status = quuService.saveEmergencyblastHotkeysAndDependants(emergencyBlastHotkeysWithActivateValue);
		
		return Response.status(Response.Status.OK).entity(status).build();		
	}	
	
	@POST
	@Path("/emergencyblast/hotkey/activate/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response activateEmergencyblastHotkey(@PathParam("id") int id) 
	{
		int status = quuService.activateEmergencyblastHotkey(id, true);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/emergencyblast/hotkey/deactivate/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response deactivateEmergencyblastHotkey(@PathParam("id") int id) 
	{
		int status = quuService.deactivateEmergencyblastHotkey(id, true);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}	
	
	
	//Creates/Updates next up including its RT text and schedule from the data Post. There can be multiple next ups in a post.
	@POST
	@Path("/nextup/save")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response saveNextupsAndDependants(NextupCampaignsIn nextupsWithActivateValue)
	{
		List<NextupCampaignOut> status = quuService.saveNextupsAndDependants(nextupsWithActivateValue);
		
		return Response.status(Response.Status.OK).entity(status).build();		
	}	
	
	@POST
	@Path("/nextup/{campaignId}/schedule/save")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response saveNextupSchedule(@PathParam("campaignId") int campaignId, NextupScheduleIn schedule)
	{
		int status = quuService.saveNextupSchedule(campaignId, schedule, true);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.PARTIAL_CONTENT).build();
	}
	
	@GET
	@Path("/nextup/schedule")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getNextupSchedule(@QueryParam("campaign_id") int campaign_id) 
	{
		NextupScheduleIn schedule = quuService.getNextupSchedule(campaign_id);
		
		return Response.status(Response.Status.OK).entity(schedule).build();
	}
	
	@POST
	@Path("/nextup/activate/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response activateNextup(@PathParam("id") int id) 
	{
		int status = quuService.activateNextup(id);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/nextup/deactivate/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response deactivateNextup(@PathParam("id") int id) 
	{		
		int status = quuService.deactivateNextup(id);		
			
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/nextup/delete/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response deleteNextup(@PathParam("id") int id) 
	{			
		int status = quuService.deleteNextup(id);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
		
	
	@POST
	@Path("/log")
	@Produces(MediaType.APPLICATION_JSON)
	public Response log(String data)
	{
		Util.logQueryString(data); 
		
		return Response.status(Response.Status.OK).build();
	}
	
}
