package com.quu.util;

import jakarta.inject.Inject;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import com.quu.service.IQuuService;

//https://zetcode.com/jaxrs/resteasycrud/
//This is where we put any code that needs to be run on app startup.

@WebListener
public class Initializer implements ServletContextListener {
	
	@Inject
	private IQuuService quuService;
	
	@Override
	public void contextInitialized(ServletContextEvent arg0) {
		
		Scheduler.stationMaps = quuService.getStations();
		//System.out.println("QuuAPI Stations: " + Scheduler.Stations.size());   
		
	}
	
	@Override
	public void contextDestroyed(ServletContextEvent arg0) {
		
		//System.out.println("QuuAPI Shutting down!!");
		Scheduler.executor.shutdown();
		
	}
}
