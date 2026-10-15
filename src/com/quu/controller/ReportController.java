package com.quu.controller;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import com.quu.model.AdSyncAudit;
import com.quu.model.CartAssignment;
import com.quu.model.QuuVN;
import com.quu.model.RTAffidavitResponse;
import com.quu.model.RTAffidavitSummaryResponse;
import com.quu.model.RTLog;
import com.quu.model.RapidPlayout;
import com.quu.model.TimeAvailablePerHourOutput;
import com.quu.service.IReportService;
import com.quu.util.Constant;
import com.quu.util.JwtUtil;
import com.quu.util.Util;

import org.json.JSONObject;


@Path("/report")
public class ReportController {

	@Inject
	private IReportService reportService;
	
	
	//Gets the top 3 logs for the passed station.
	@GET
	@Path("/RTLogs")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getRTLogs(@QueryParam("sid") String sid) 
	{
		List<RTLog> log = reportService.getRTLogs(sid);
		
		return Response.status(Response.Status.OK).entity(log).build();
	}
	
	//#493
	@GET
	@Path("/RTAffidavit")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getRTAffidavit(@QueryParam("campaignIds") String campaignIds, @QueryParam("stationId") String stationId, @QueryParam("startDate") String startDate, @QueryParam("endDate") String endDate)
	{
		try
		{
			RTAffidavitResponse report = reportService.getRTAffidavit(campaignIds, stationId, startDate, endDate);

			if(report == null)
			{
				return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(Map.of("error", "Unable to generate the RT affidavit")).build();
			}

			return Response.status(Response.Status.OK).entity(report).build();
		}
		catch (IllegalArgumentException ex)
		{
			return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", ex.getMessage())).build();
		}
	}

	//The bearer token contains the two-letter station-group code in its signed claims.
	@GET
	@Path("/RTAffidavitSummary")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getRTAffidavitSummary(@HeaderParam("Authorization") String authorization,
			@QueryParam("groupCode") String groupCode, @QueryParam("yearMonth") String yearMonth)
	{
		if (groupCode == null || groupCode.isBlank() || yearMonth == null || yearMonth.isBlank())  //param missing or empty
		{
			return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "groupCode and yearMonth are required")).build();
		}

		String normalizedGroupCode = groupCode.trim().toUpperCase(Locale.ROOT);
		
		JSONObject claims = JwtUtil.getVerifiedClaims(Constant.RT_AFFIDAVIT_SUMMARY_JWT_SECRET, authorization);
		String tokenGroupCode = claims == null ? null : claims.optString("groupCode", null);
		
		if (tokenGroupCode == null || !normalizedGroupCode.equals(tokenGroupCode.toUpperCase(Locale.ROOT)))
		{
			return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("error", "Invalid or missing bearer token")).build();
		}

		try
		{
			RTAffidavitSummaryResponse report = reportService.getRTAffidavitSummary(normalizedGroupCode, yearMonth.trim());

			if(report == null)
			{
				return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(Map.of("error", "Unable to generate the RT affidavit summary")).build();
			}

			return Response.status(Response.Status.OK).entity(report).build();
		}
		catch (IllegalArgumentException ex)  //param with bad value or format
		{
			return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", ex.getMessage())).build();
		}
	}
	
	
	//Gets the complete Ad sync specific contract type cart change history for the given campaign id and station SID.
	@GET
	@Path("/cartHistory")
	@Produces(MediaType.APPLICATION_JSON)
	public Response cartAssignmentHistory(@QueryParam("campaign_id") int campaignId) 
	{
		List<CartAssignment> detailList = reportService.getCartAssignmentHistory(campaignId);
		
		return Response.status(Response.Status.OK).entity(detailList).build();
	}	
	
	
	//https://github.com/QuuInc/Quu2GoV2_QA/issues/236#issuecomment-3184413081
	@GET
	@Path("/availFinder")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getTimeAvailablePerHour(@QueryParam("SID") String sid, @QueryParam("date") String date) 
	{
		TimeAvailablePerHourOutput output = reportService.getTimeAvailablePerHour(sid, date);
		
		if(output != null)
			return Response.status(Response.Status.OK).entity(output).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}	
	
	
	//https://github.com/QuuInc/Quu2GoV2_QA/issues/308
	@GET
	@Path("/RapidPlayout")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getRapidPlayout(@QueryParam("id") int id) 
	{
		List<RapidPlayout> output = reportService.getRapidPlayout(id);
		
		if(output != null)
			return Response.status(Response.Status.OK).entity(output).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	
	@POST
	@Path("/QuuVN")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getQuuVN(@QueryParam("ids") String ids, @QueryParam("startDate") String startDate, @QueryParam("endDate") String endDate)		 
	{
		//Util.logQueryString("Activate Billboard called for id: " + id + " from: " + origine);
		
		List<QuuVN> output = reportService.getQuuVN(ids, startDate, endDate);		
		
		if(output != null)
			return Response.status(Response.Status.OK).entity(output).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/AdSyncAudit")
	@Produces(MediaType.APPLICATION_JSON)
	public Response getAdSyncAudit(@QueryParam("market") String marketName)		 
	{
		//Util.logQueryString("Activate Billboard called for id: " + id + " from: " + origine);
		
		List<AdSyncAudit> output = reportService.getAdSyncAudit(marketName);		
		
		if(output != null)
			return Response.status(Response.Status.OK).entity(output).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
}
