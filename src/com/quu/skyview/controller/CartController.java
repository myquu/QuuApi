package com.quu.skyview.controller;

import java.util.HashMap;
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
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import com.quu.skyview.model.Campaign;
import com.quu.skyview.model.Segment;
import com.quu.skyview.model.StationCart;
import com.quu.skyview.service.ICampaignService;
import com.quu.skyview.service.ICartService;


@RequestScoped
@Path("/adlink")
public class CartController { 
	
	@Inject
    private ICartService cartService;
	
	
	@GET
	@Path("/cartSchedules")
	@Produces(MediaType.APPLICATION_JSON)
	//This will return all carts and their schedules for the given station and date combo.
	public Response getCartSchedules(@QueryParam("stationId") int stationId, @QueryParam("date") String date) 
	{
		HashMap<String, List<Segment>> entity = cartService.getCartSchedules(stationId, date);
		
		if(entity != null)
			return Response.status(Response.Status.OK).entity(entity).build();
		else
			return Response.status(Response.Status.NO_CONTENT).build();
	}
	
	@POST
	@Path("/cart")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response assignStationCartDates(StationCart stationCart)
	{
		int ret = cartService.assignStationCartDates(stationCart);
		
		if(ret > 0)
			return Response.status(Response.Status.OK).build();
		else  //-1
			return Response.status(Response.Status.INTERNAL_SERVER_ERROR).build();
	}
	
	@PUT
	@Path("/cart")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public Response updateStationCartDate(StationCart stationCart)
	{
		int ret = cartService.updateStationCartDate(stationCart);
		
		if(ret > 0)
			return Response.status(Response.Status.OK).build();
		else if(ret == -2)
			return Response.status(Response.Status.NO_CONTENT).build();
		else  //-1
			return Response.status(Response.Status.INTERNAL_SERVER_ERROR).build();
	}
	
}
