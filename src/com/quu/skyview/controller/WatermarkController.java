package com.quu.skyview.controller;

import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import com.quu.skyview.model.CampaignWatermarks;
import com.quu.skyview.model.Watermark;
import com.quu.skyview.service.IWatermarkService;

@RequestScoped
@Path("/qid")
public class WatermarkController {

	@Inject
    private IWatermarkService watermarkService;
	
	@POST
	@Path("/assign")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response assign(CampaignWatermarks campaignWatermarks)
	{
		int ret = watermarkService.assign(campaignWatermarks);
		
		if(ret == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/unassign")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response unassign(CampaignWatermarks campaignWatermarks)
	{
		int ret = watermarkService.unassign(campaignWatermarks);
		
		if(ret == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@GET
	@Path("/audit")
	@Produces(MediaType.APPLICATION_JSON)
	public Response audit()
	{
		Map<Integer, List<Watermark>> campaignsWatermarks = watermarkService.audit();
		
		if(campaignsWatermarks != null)
			return Response.status(Response.Status.OK).entity(campaignsWatermarks).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}

}