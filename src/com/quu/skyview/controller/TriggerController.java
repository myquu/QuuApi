package com.quu.skyview.controller;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.json.JSONException;
import org.json.JSONObject;

import com.quu.skyview.model.Trigger;
import com.quu.skyview.service.ITriggerService;
import com.quu.util.Util;


@RequestScoped  //THESE ARE NOT NEEDED NOW
@Path("/trigger")
public class TriggerController {
	
	@Inject
    private ITriggerService triggerService;
		
	/*
	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	//public Response add(Trigger trigger)
	public Response send(String json)
	{
		int status = triggerService.sendCampaigns(json);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	*/
	
	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response process(Trigger trigger)
	{
		//System.out.println("Received trigger: " + trigger.getEventId());
		
		int status = triggerService.process(trigger);
		
		if(status == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
}
