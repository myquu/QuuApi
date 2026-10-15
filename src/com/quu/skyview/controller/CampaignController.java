package com.quu.skyview.controller;

import java.util.List;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import com.quu.skyview.model.Campaign;
import com.quu.skyview.service.ICampaignService;


@RequestScoped
@Path("/campaign")
public class CampaignController { 
	
	@Inject
    private ICampaignService campaignService;
		
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Response getAll() 
	{
		List<Campaign> list = campaignService.getAll();
		
		if(list != null && !list.isEmpty())
			return Response.status(Response.Status.OK).entity(list).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@GET
	@Path("/{id: \\d+}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response get(@PathParam("id") int id) 
	{
		Campaign entity = campaignService.get(id);
		
		if(entity != null)
			return Response.status(Response.Status.OK).entity(entity).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
		
	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response save(Campaign campaign)
	{
		int id = campaignService.save(campaign);
		
		if(id > 0)
			return Response.status(Response.Status.OK).entity("{\"ID\":"+id+"}").build();
		else if(id == -1)
			return Response.status(Response.Status.NO_CONTENT).build();
		else
			return Response.status(Response.Status.INTERNAL_SERVER_ERROR).build();
	}
	
	@DELETE
	@Path("/{id: \\d+}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response delete(@PathParam("id") int id) 
	{
		int count = campaignService.delete(id);
		
		if(count == 1)
			return Response.status(Response.Status.OK).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
}
