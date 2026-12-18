package com.quu.dao;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;

import com.quu.model.BBCampaignIn;
import com.quu.model.BBScheduleIn;
import com.quu.model.EmergencyBlastHotkeyCategory;
import com.quu.model.EmergencyBlastHotkeyIn;
import com.quu.model.NextupCampaignIn;
import com.quu.model.NextupScheduleIn;
import com.quu.model.Station;
import com.quu.model.StationMaps;


@ApplicationScoped
public class QuuDAO extends BaseDAO implements IQuuDAO{

	public StationMaps getStations()
    {
		/* This needs a cart key in jg_log table. See if it can be pulled from the reports DB. Discuss if we still need to insert log data in 2 databases.
		 SELECT rs.id, rs.sid, rs.call_letters, rs.package, rs.hd, rs.block_automation, rs.no_scrub_cart_no, rss.name, rsg.name, rsg.code, tz.Name, DATE_FORMAT(l.lastActive, '%Y-%m-%d %H:%i:%s')
FROM qb_radio_stations rs 
JOIN qb_radio_station_subgroups rss on(rs.radio_station_subgroup_id = rss.id) 
JOIN qb_radio_station_groups rsg on(rss.radio_station_group_id = rsg.id) 
JOIN mysql.time_zone_name tz ON(rs.mysql_time_zone_id = tz.Time_zone_id) 
LEFT JOIN ( 
	select radio_station_id, max(timestamp) lastActive from quu_reports.jg_log 
	where cart_no not regexp '^999(8|9)'
    group by radio_station_id
) l
ON(rs.id = l.radio_station_id)
WHERE rs.status = 1; 
		 */
    	try(
				Connection conn = getBusinessDBConnection();
				/*PreparedStatement st = conn.prepareStatement("SELECT rs.id, rs.sid, rs.call_letters, rs.package, rs.hd, rs.block_automation, rs.no_scrub_cart_no, rss.name, rsg.name, rsg.code, tz.Name, DATE_FORMAT(l.lastActive, '%Y-%m-%d %H:%i:%s') "
						+ "FROM qb_radio_stations rs  "
						+ "JOIN qb_radio_station_subgroups rss on(rs.radio_station_subgroup_id = rss.id)  "
						+ "JOIN qb_radio_station_groups rsg on(rss.radio_station_group_id = rsg.id)  "
						+ "JOIN mysql.time_zone_name tz ON(rs.mysql_time_zone_id = tz.Time_zone_id)  "
						+ "LEFT JOIN (  "
						+ "	select radio_station_id, max(timestamp) lastActive from quu_reports.jg_log  "
						+ "	where cart_no not regexp '^999(8|9)' "
						+ "    group by radio_station_id "
						+ ") l "
						+ "ON(rs.id = l.radio_station_id) "
						+ "WHERE rs.status = 1");*/
    			PreparedStatement st = conn.prepareStatement("SELECT rs.id, rs.sid, rs.call_letters, rs.package, rs.hd, rs.block_automation, rs.no_scrub_cart_no, rss.name, rsg.name, rsg.code, tz.Name "
						+ "FROM qb_radio_stations rs "
						+ "JOIN qb_radio_station_subgroups rss on(rs.radio_station_subgroup_id = rss.id) "
						+ "JOIN qb_radio_station_groups rsg on(rss.radio_station_group_id = rsg.id) "
						+ "JOIN mysql.time_zone_name tz ON(rs.mysql_time_zone_id = tz.Time_zone_id) "
						+ "WHERE rs.status = 1");
			)
		{
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	Map<Integer, Station> stationIdMap = new HashMap<>();
		        	Map<String, Station> sidMap = new HashMap<>(),
	        			callLettersMap = new HashMap<>();
		        			        	
		            do {
		            	int id = rs.getInt(1);
		            	String sid = rs.getString(2),
	            			callLetters = rs.getString(3);
		            	
		            	//Unique station per row
		            	stationIdMap.put(id, new Station(id, sid, callLetters, rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getString(8), rs.getString(9), rs.getString(10), rs.getString(11)));
		            	
		            	sidMap.put(sid, new Station(id, sid, callLetters, rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getString(8), rs.getString(9), rs.getString(10), rs.getString(11)));
		            	
		            	callLettersMap.put(callLetters, new Station(id, sid, callLetters, rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getString(8), rs.getString(9), rs.getString(10), rs.getString(11)));
		            }while(rs.next());
		            
		            return new StationMaps(stationIdMap, sidMap, callLettersMap);
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getStations " + ex.getMessage());
		}
		
    	return null;
    }	
		
	
	public int saveBillboardAndRDSFields(BBCampaignIn campaign)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call CreateBillboardAndRDSFields(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
			)
        {
    		//Basic campaign
    		st.setString(1, campaign.getName());
    		st.setString(2, campaign.getAdvertiser());  //st.setNull(2, Types.VARCHAR);
    		st.setString(3, campaign.getMessage_type());
    		st.setString(4, campaign.getStart_date());
            st.setString(5, campaign.getEnd_date());
            st.setString(6, campaign.getRemarks());
            st.setInt(7, 2423);  //Hard coded the id of quu_ingest@myquu.com
                        
            //RDS fields (no image here)
            st.setString(8, campaign.getRt1());
            st.setString(9, campaign.getRt2());
            st.setString(10, campaign.getRt3());
            st.setString(11, campaign.getRt4());
            st.setString(12, campaign.getDps1());
            st.setString(13, campaign.getDps2());
            st.setString(14, campaign.getDps3());
            st.setString(15, campaign.getDps4());
            st.setString(16, campaign.getDps5());
            st.setString(17, campaign.getDps6());
            st.setString(18, campaign.getDps7());
            st.setString(19, campaign.getDps8());
            st.setString(20, campaign.getImageName());
            
            st.registerOutParameter(21, Types.INTEGER);
            st.setInt(21, campaign.getId() != 0 ? campaign.getId() : -1);
                      
            st.executeUpdate();
	        
            return st.getInt(21); 
		}
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO createBillboardAndRDSFields " + ex.getMessage());
        }
        
    	return -1;
    }
	
	/*public int saveMessage(int campaignId, BBMessageIn message)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call CreateBillboardMessage(?,?,?,?,?,?,?,?,?,?,?,?)");
			)
        {
    		st.setInt(1, campaignId);
    		st.setString(2, message.getRt1());
            st.setString(3, message.getRt2());
            st.setString(4, message.getDps1());
            st.setString(5, message.getDps2());
            st.setString(6, message.getDps3());
            st.setString(7, message.getDps4());
            st.setString(8, message.getDps5());
            st.setString(9, message.getDps6());
            st.setString(10, message.getDps7());
            st.setString(11, message.getDps8());
            st.setString(12, message.getImageName());                		
                      
            st.executeUpdate();
	        
            return 1; 
		}
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO saveMessage " + ex.getMessage());
        }
        
    	return -1;
    }*/
	
	//Returns the id of the schedule. If the schedule is new, it will return the new id. If it is an update, it will return the same id.
	public int saveBillboardSchedule(int campaignId, BBScheduleIn schedule)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call SaveBillboardSchedule(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
			)
        {
    		//Basic campaign
    		st.setInt(1, campaignId);
    		st.setInt(2, schedule.getId() != 0 ? schedule.getId() : -1);  //st.setNull(2, Types.INTEGER);  //This is how we set an int column to null
    		st.setString(3, schedule.getName());
    		st.setString(4, schedule.getStart_time());
            st.setString(5, schedule.getEnd_time());
            st.setInt(6, schedule.getDuration());
            st.setInt(7, schedule.getDuration2());
            st.setString(8, String.join(",", schedule.getDay_ids()));
            st.setString(9, String.join(",", schedule.getRadio_station_ids()));
            st.setString(10, String.join(",", schedule.getOption_ids()));
            st.setInt(11, schedule.getOverride());
            st.setNull(12, Types.VARCHAR);
            st.setInt(13, schedule.getShow_logo_mus());
            st.setNull(14, Types.VARCHAR);
            st.setInt(15, 0);
            st.setInt(16, 0);
            st.setInt(17, schedule.getBlock_automation());
            st.setNull(18, Types.VARCHAR);
                                    
            st.registerOutParameter(19, Types.VARCHAR);
            st.registerOutParameter(20, Types.INTEGER);
            st.registerOutParameter(21, Types.INTEGER);
            
            st.executeUpdate();
	        
            return st.getInt(21); 
		}
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO saveBillboardSchedule " + ex.getMessage());
        }
        
    	return -1;
    }
	
	public List<BBScheduleIn> getBillboardSchedules(int campaignId)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call GetBillboardSchedules(?)");
			)
		{
    		st.setInt(1, campaignId);
	            		
    		try(ResultSet rs = st.executeQuery();)
    		{		        
	        	Map<Integer, BBScheduleIn> scheduleMap = new HashMap<>();

	        	while (rs.next()) 
	        	{ 
	        		int id = rs.getInt(1); 
	        		BBScheduleIn schedule = scheduleMap.get(id); 
	        		
	        		if (schedule == null) 
	        		{ 
	        			schedule = new BBScheduleIn(id, rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getInt(6), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), rs.getInt(10), rs.getInt(11), rs.getInt(12));
	        			scheduleMap.put(id, schedule); 
        			} 
	        		
	        		String dayId = rs.getString(7), 
		        		stationId = rs.getString(8), 
		        		optionId = rs.getString(9);
	        	
		        	if (!schedule.getDay_ids().contains(dayId)) {
		        	    schedule.getDay_ids().add(dayId);
		        	}
		        	if (!schedule.getRadio_station_ids().contains(stationId)) {
		        	    schedule.getRadio_station_ids().add(stationId);
		        	}
		        	if (!schedule.getOption_ids().contains(optionId)) {
		        	    schedule.getOption_ids().add(optionId);
		        	}
	        	}
	            
	            return new ArrayList<>(scheduleMap.values());
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getBillboardSchedules " + ex.getMessage());
		}
		
    	return null;
    }
	
	//Activate and add to station order table. This SP is different from the Quu2Go SP in that it does not do the conflict check. It returns -1 if the campaign is incomplete or there is an error.
	public int activateBillboard(int campaignId)
    {
		try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call ActivateBillboard(?,?,?,?)");
			)
        {
			st.setInt(1, 2423);
    		st.setInt(2, campaignId);
    		    		                        
    		st.registerOutParameter(3, Types.INTEGER);
            st.registerOutParameter(4, Types.INTEGER);
            
            st.executeUpdate();
	        
            return st.getInt(4); 
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO activateBillboard " + ex.getMessage());
        }
        
    	return -1;
    }
		
	//The SP deletes from the order table and deletes any automation block schedule generated from this campaign.
	public int deactivateBillboard(int campaignId)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			//PreparedStatement st = conn.prepareStatement("update qrt_campaigns set is_active = 0 where id = ?");
    			CallableStatement st = conn.prepareCall("call qrt_sproc_deactivate_campaign(?)");
			)
        {
    		st.setInt(1, campaignId);
    		st.executeUpdate();
    		
    		return 1;
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO deactivateBillboard " + ex.getMessage());
        }
        
    	return -1;
    }
	
	//Does a soft delete
	public int deleteBillboard(int campaignId)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			PreparedStatement st = conn.prepareStatement("update qrt_campaigns set archived = 1, is_active = 0 where id = ?");    			
			)
        {
    		st.setInt(1, campaignId);
    		st.executeUpdate();
    		
    		return 1;
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO deleteBillboard " + ex.getMessage());
        }
        
    	return -1;
    }
	
	//This calls a "fix" SP that runs over all active campaigns in the database and adds them to the ordering table if not already there.
	public void orderActiveRTCampaigns()
	{
		try(
    			Connection conn = getBusinessDBConnection();
				CallableStatement st = conn.prepareCall("call fix_OrderActiveRTCampaigns()");
			)
        {
    		st.executeUpdate();
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO orderActiveRTCampaigns " + ex.getMessage());
        }
	}
	
	public void addStationNoAutomationSchedule(int campaignId)
	{
		try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call CreateBlockAutomationScheduleFromBillboard(?)");
			)
        {
    		st.setInt(1, campaignId);
    		                        
            st.executeUpdate();
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO addStationNoAutomationSchedule " + ex.getMessage());
        }
	}
	
	
	public List<EmergencyBlastHotkeyIn> getEmergencyblastHotkeys(int stationId)
    {
    	try(
				Connection conn = getBusinessDBConnection();
				PreparedStatement st = conn.prepareStatement("SELECT distinct c.id, c.name, c.type, c.minutes, c.duration, hc.name `category`, c.rt1, c.rt2, c.logo, c.is_active, "
						+ "group_concat(distinct rs.call_letters), group_concat(distinct o.option_id) "
						+ "from qrt_eb_campaigns c "					    
						+ "join qrt_eb_stations s on(c.id = s.campaign_id) "
						+ "join qb_radio_stations rs on(s.radio_station_id = rs.id) "
						+ "left join qrt_eb_options o on(c.id = o.campaign_id) "
						+ "left join hk_categories hc on(c.category_id = hc.id) "
						+ "where rs.id = ? "  //and c.type = 0. 0 - Emergency, 1 - Rotate with Stn/Prg Promo BB, 2 - Override Stn/Prg Promo BB  
    					+ "group by 1,2,3,4,5,6,7,8,9,10 "
    					+ "order by 1 desc");
			)
		{
    		st.setInt(1, stationId);
    		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	List<EmergencyBlastHotkeyIn> list = new ArrayList<>();
		        			        	
		            do {
		            	String optionIds = rs.getString(12);  //If rs.getString(12) returned null, rs.getString(12).split(",") would throw NPE because it has a left join.
		            	
		            	list.add(new EmergencyBlastHotkeyIn(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9), null, 
		            			Arrays.asList(rs.getString(11).split(",")),  //Stations have an inner join so it cannot be null 
		            			optionIds != null ? Arrays.asList(optionIds.split(",")) : null, 
		            			rs.getInt(10)));
		            }while(rs.next());
		            
		            return list;
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getEmergencyblastHotkeys " + ex.getMessage());
		}
		
    	return null;
    }
	
	public List<EmergencyBlastHotkeyCategory> getEmergencyblastHotkeyCategories(int stationId)
    {
    	try(
				Connection conn = getBusinessDBConnection();
				PreparedStatement st = conn.prepareStatement("SELECT hc.id, hc.name, hc.image, hc.color, hc.access_pin, 0 from hk_categories hc "
						//+ "left join qrt_eb_campaigns c on(c.category_id = hc.id) "
						+ "where hc.archived = 0 and (hc.radio_station_id = 0 or hc.radio_station_id = ?) " 
						//+ "group by hc.id, hc.name, hc.image, hc.color, hc.access_pin "
						+ "order by hc.name");
			)
		{  
    		st.setInt(1, stationId);
    		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	List<EmergencyBlastHotkeyCategory> list = new ArrayList<>();
		        			        	
		            do {
		            	list.add(new EmergencyBlastHotkeyCategory(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getInt(6)));
		            }while(rs.next());
		            
		            return list;
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getEmergencyblastHotkeyCategories " + ex.getMessage());
		}
		
    	return null;
    }
	
	public int saveEmergencyblastHotkeysAndDependants(EmergencyBlastHotkeyIn campaign)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call CreateEmergencyBlastHotkey(?,?,?,?,?,?,?,?,?,?,?)");
			)
        {
    		st.setString(1, campaign.getName());
    		st.setInt(2, campaign.getType());
    		st.setInt(3, campaign.getMinutesAlive());
    		st.setInt(4, campaign.getDuration());
    		st.setString(5, campaign.getCategory());            
            st.setString(6, campaign.getRt1());
            st.setString(7, campaign.getRt2());
            st.setString(8, campaign.getImageName());
            st.setString(9, String.join(",", campaign.getRadio_station_ids()));
            st.setString(10, String.join(",", campaign.getOption_ids()));
                                                
            st.setInt(11, campaign.getId() != 0 ? campaign.getId() : -1);  //INOUT parameter
            st.registerOutParameter(11, Types.INTEGER);
                      
            st.executeUpdate();
	        
            return st.getInt(11); 
		}
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO saveEmergencyblastHotkeysAndDependants " + ex.getMessage());
        }
        
    	return -1;
    }
	
	public int[] activateEmergencyblastHotkey(int id)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call ActivateEmergencyBlastHotkeyCampaign(?,?,?)");
			)
        {
    		st.setInt(1, id);
    		st.registerOutParameter(2, Types.INTEGER);
    		st.registerOutParameter(3, Types.INTEGER);
    		
    		st.executeUpdate();
    		
    		return new int[] {st.getInt(2), st.getInt(3)};
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO activateEmergencyblastHotkey " + ex.getMessage());
        }
        
    	return null;
    }
	
	public int[] deactivateEmergencyblastHotkey(int id)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call DeactivateEmergencyBlastHotkeyCampaign(?,?)");
			)
        {
    		st.setInt(1, id);
    		st.registerOutParameter(2, Types.INTEGER);
    		    		
    		st.executeUpdate();  
    		
    		return new int[] {st.getInt(2), 1};
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO deactivateEmergencyblastHotkey " + ex.getMessage());
        }    	
    	
    	return null;
    }	
	
	
	public int saveNextupAndRDSFields(NextupCampaignIn campaign)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call CreateNextupAndRDSFields(?,?,?,?,?,?,?,?,?)");
			)
        {
    		//Basic campaign
    		st.setString(1, campaign.getName());
    		st.setString(2, campaign.getAdvertiser());  //st.setNull(2, Types.VARCHAR);
    		st.setString(3, campaign.getType());
    		st.setString(4, campaign.getStart_date());
            st.setString(5, campaign.getEnd_date());
            st.setInt(6, 2423);  //Hard coded the id of quu_ingest@myquu.com
                        
            //RDS fields (no image here)
            st.setString(7, campaign.getRt1());
            st.setString(8, campaign.getRt2());
                        
            st.registerOutParameter(9, Types.INTEGER);
            st.setInt(9, campaign.getId() != 0 ? campaign.getId() : -1);
                      
            st.executeUpdate();
	        
            return st.getInt(9); 
		}
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO saveNextupAndRDSFields " + ex.getMessage());
        }
        
    	return -1;
    }	
	
	//Returns the id of the schedule or -1 in case of error. It can only be a schedule update.
	public int saveNextupSchedule(int campaignId, NextupScheduleIn schedule)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call SaveNextupSchedule(?,?,?,?,?,?,?)");
			)
        {
    		st.setInt(1, campaignId);
    		st.setString(2, schedule.getName());
    		st.setString(3, schedule.getStart_time());
            st.setString(4, schedule.getEnd_time());
    		st.setString(5, String.join(",", schedule.getDay_ids()));
            st.setString(6, String.join(",", schedule.getRadio_station_ids()));
            st.registerOutParameter(7, Types.INTEGER);
                        
            st.executeUpdate();
	        
            return st.getInt(7); 
		}
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO saveNextupSchedule " + ex.getMessage());
        }
        
    	return -1;
    }
	
	public NextupScheduleIn getNextupSchedule(int campaignId)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call GetNextupSchedule(?)");
			)
		{
    		st.setInt(1, campaignId);
	            		
    		try(ResultSet rs = st.executeQuery();)
    		{		        
	        	NextupScheduleIn schedule = null;  //There can only be 1 24-hr schedule for the campaign

	        	while (rs.next()) 
	        	{ 
	        		int id = rs.getInt(1);   		 
	        		
	        		if (schedule == null) 
	        		{ 
	        			schedule = new NextupScheduleIn(rs.getString(2), rs.getString(3), rs.getString(4), new ArrayList<>(), new ArrayList<>());	        			 
        			}   		 
	        		
	        		String dayId = rs.getString(5), 
		        		stationId = rs.getString(6);		        		
	        	
		        	if (!schedule.getDay_ids().contains(dayId)) {
		        	    schedule.getDay_ids().add(dayId);
		        	}
		        	if (!schedule.getRadio_station_ids().contains(stationId)) {
		        	    schedule.getRadio_station_ids().add(stationId);
		        	}		        	
	        	}
	            
	            return schedule;
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getNextupSchedule " + ex.getMessage());
		}
		
    	return null;
    }
	
	//Activate and add to station order table. This SP is different from the Quu2Go SP in that it does not do the conflict check. It returns -1 if the campaign is incomplete or there is an error.
	public int activateNextup(int campaignId)
    {
		try(
    			Connection conn = getBusinessDBConnection();
    			CallableStatement st = conn.prepareCall("call upnext_sproc_activate_campaign(?,?,?,?)");
			)
        {
			st.setInt(1, 2423);
    		st.setInt(2, campaignId);
    		    		                        
    		st.registerOutParameter(3, Types.INTEGER);
            st.registerOutParameter(4, Types.INTEGER);
            
            st.executeUpdate();
	        
            return st.getInt(4); 
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO activateNextup " + ex.getMessage());
        }
        
    	return -1;
    }
		
	public int deactivateNextup(int campaignId)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			//PreparedStatement st = conn.prepareStatement("update qrt_campaigns set is_active = 0 where id = ?");
    			CallableStatement st = conn.prepareCall("call upnext_sproc_deactivate_campaign(?)");
			)
        {
    		st.setInt(1, campaignId);
    		st.executeUpdate();
    		
    		return 1;
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO deactivateNextup " + ex.getMessage());
        }
        
    	return -1;
    }
	
	//Does a soft delete
	public int deleteNextup(int campaignId)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			PreparedStatement st = conn.prepareStatement("update upnext_campaigns set archived = 1, is_active = 0 where id = ?");    			
			)
        {
    		st.setInt(1, campaignId);
    		st.executeUpdate();
    		
    		return 1;
	    }
        catch(SQLException ex)
        {
        	System.out.println(new java.util.Date() + "NetworkApp:QuuDAO deleteNextup " + ex.getMessage());
        }
        
    	return -1;
    }
}
