package com.quu.dao;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;

import com.quu.model.AdSyncAudit;
import com.quu.model.CartAssignment;
import com.quu.model.QuuVN;
import com.quu.model.RTAffidavitLog;
import com.quu.model.RTLog;
import com.quu.model.RTAffidavitSummary;
import com.quu.model.RapidPlayout;
import com.quu.model.TimeAvailablePerHour;


@ApplicationScoped
public class ReportDAO extends BaseDAO implements IReportDAO{

	public List<RTLog> getRTLogs(int stationId, String stationCurrentDate)
    {
    	try(
				Connection conn = getReportsDBConnection();
    			PreparedStatement st = conn.prepareStatement("select distinct DATE_FORMAT(l.timestamp, '%Y-%m-%d %H:%i:%s') `timestamp`," +
                        "l.`rt1`, l.`rt2`, l.`cart_no`, l.`raw_artist`, l.`raw_title`, l.`raw_category` "+
                        "from jg_log l "+
                        "where l.radio_station_id = ? "+
                        "and date(l.timestamp) = ? "+
                        "order by 1 desc limit 3");
			)
		{
    		st.setInt(1, stationId);
	        st.setString(2, stationCurrentDate);
    		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	List<RTLog> detailList = new ArrayList<>();
		        	
		        	do {
		        		
		            	detailList.add(new RTLog(rs.getString(1), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7),
		            		rs.getString(2) + " " + rs.getString(3)));
		                   	
		            }while(rs.next());
		            
		            return detailList;
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getStationRTLogs " + ex.getMessage());
		}
		
    	return null;
    }


	public List<RTAffidavitLog> getRTAffidavit(String rtIds, String bizIds, String qtcIds, String upNextIds, int stationId, String startDate, String endDate)
	{
		try (
				Connection conn = getReportsDBConnection();
				CallableStatement statement = conn.prepareCall("call GetSpecificCampaignAffidavitForStation(?,?,?,?,?,?,?)")
			)
		{
			statement.setString(1, rtIds);
			statement.setString(2, bizIds);
			statement.setString(3, qtcIds); 
			statement.setString(4, upNextIds);
			statement.setInt(5, stationId);
			statement.setString(6, startDate);
			statement.setString(7, endDate);

			try (ResultSet rs = statement.executeQuery())
			{
				List<RTAffidavitLog> records = new ArrayList<>();

				while(rs.next())
				{
					records.add(new RTAffidavitLog(
							rs.getString("aired_at"), rs.getInt("type"), rs.getInt("duration"),	rs.getString("rt1"), rs.getString("rt2"),
							rs.getString("cart_no"), rs.getLong("campaign_id"), rs.getString("raw_artist"),
							rs.getString("raw_title"), rs.getString("raw_category"), rs.getString("logo"), rs.getString("advertiser_name")));
				}

				return records;
			}
		}
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + " NetworkApp:ReportDAO getRTAffidavit " + ex.getMessage());
		}

		return null;
	}


	public List<RTAffidavitSummary> getRTAffidavitSummary(String groupCode, String reportStartDate, String reportEndDate)
	{				
		try (
				Connection conn = getReportsDBConnection();
				CallableStatement statement = conn.prepareCall("call GetMonthlyAffidavitSummaryByGroup(?,?,?)")
			)
		{
			statement.setString(1, groupCode);
			statement.setString(2, reportStartDate);
			statement.setString(3, reportEndDate);
			
			try (ResultSet rs = statement.executeQuery())
			{
				if(rs.next())
		        {
					List<RTAffidavitSummary> records = new ArrayList<>();
					
					do {
						records.add(new RTAffidavitSummary(
								rs.getString("ReportStartDate"), rs.getString("ReportEndDate"),
								rs.getString("QID"), rs.getString("SId"), rs.getString("Group"),
								rs.getString("CallLetter"), rs.getString("CartNumber"), rs.getString("Market"),
								rs.getString("AdvertiserName"), rs.getString("OrderName"), rs.getInt("TypeId"), rs.getString("Type"),
								rs.getString("ContractNumber"), rs.getInt("QuusSent"), rs.getString("QuuText"),
								getDateString(rs, "StartDate"), getDateString(rs, "EndDate"), rs.getInt("QuuCampaignId"),
								getDateString(rs, "DateCreated"), rs.getString("CreatedBy"), rs.getString("PreviewUrl")));
					}while(rs.next());
				
					return records;
		        }
			}			
		}
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + " NetworkApp:ReportDAO getRTAffidavitSummary " + ex.getMessage());			
		}

		return null;		
	}


	private String getDateString(ResultSet rs, String columnName) throws SQLException
	{
		java.sql.Date date = rs.getDate(columnName);
		return date == null ? null : date.toString();
	}
	
	
	//Get the history of cart assignments for this campaign from the latest to the oldest.
	public List<CartAssignment> getCartAssignmentHistory(int campaignId)
    {
    	try(
    			Connection conn = getBusinessDBConnection();
    			PreparedStatement st = conn.prepareStatement("select distinct h.timestamp, c.id, rs.sid, rs.call_letters, h.carts, h.user_id " +
															"from qb_campaigns_adsync_edit_history h " +
    														"join qb_campaigns_new c on(h.campaign_id = c.id) " +
															"join qb_campaigns_times_new t on(c.id = t.campaign_id) " +
    														"join qb_campaigns_stations s on(t.id = s.time_id) " +
															"join qb_radio_stations rs on(s.radio_station_id = rs.id and h.radio_station_id = rs.id) " +
															"where h.campaign_id = ? " +
															"order by 1 desc, 3");
			)
		{
    		st.setInt(1, campaignId);
	            		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	List<CartAssignment> detailList = new ArrayList<>();
		        	
		        	do {
		        		
		            	detailList.add(new CartAssignment(rs.getString(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)));
		                   	
		            }while(rs.next());
		            
		            return detailList;
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getCartAssignmentHistory " + ex.getMessage());
		}
		
    	return null;
    }
	
	
	public Map<Integer, TimeAvailablePerHour> getTimeAvailablePerHour(int stationId, String date)
    {
    	try(
    			Connection conn = getReportsDBConnection();
    			PreparedStatement st = conn.prepareStatement("select during, HOUR(timestamp), ROUND(sum(duration_actual)/60, 1) " +
															"from jg_log " +
    														"where radio_station_id = ? and date(timestamp) = ? and during in(2,3) " +
															"and type not in(1,11,12,13, 0, 5) " +  // and NOT(during = 1 and raw_category <> 'INT')...the INT check is needed because the interleaved campaign can be a BB of any type though its mostly 1 or 11
    														"group by 1,2 " +
															"order by 1,2");
			)
		{
    		st.setInt(1, stationId);
    		st.setString(2, date);
	            		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	Map<Integer, TimeAvailablePerHour> hourMap = new HashMap<>();
		        			        	
		        	do {
		        		
		        		int during = rs.getInt(1),  //Can only be Ad(3) or Other(2)
	        				hour = rs.getInt(2);
		        		
		        		TimeAvailablePerHour timeAvailable = null;
		        		
		            	//If it enters "if" it will be the other duration for the hour (because of the order by clause)
		        		if(!hourMap.containsKey(hour))
		            	{
		            		timeAvailable = new TimeAvailablePerHour(hour);		        		
		            	}
		        		//If it enters "else" it will be the ads duration for the hour
		            	else
		            	{
		            		timeAvailable = hourMap.get(hour);
		            	}
		            	
		            	if(during == 2)
	            			timeAvailable.setOther_duration(rs.getFloat(3));  //This is set the first time 
	            		else
	            			timeAvailable.setAds_duration(rs.getFloat(3));  //This is set when the next record is read
		        		
	            		hourMap.put(hour, timeAvailable);  //This step is redundant for the else block on #412 but we do it for the benefit of brevity.
		                   	
		            }while(rs.next());
		            
		            return hourMap;
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getCartAssignmentHistory " + ex.getMessage());
		}
		
    	return null;
    }
	
	
	public List<RapidPlayout> getRapidPlayout(int id)
    {
    	try(
    			Connection conn = getReportsDBConnection();
    			PreparedStatement st = conn.prepareStatement("select rt1, rt2, cart_no, type, duration, logo, timestamp from jg_log "+
    					"where radio_station_id = ? and type <> 15 and not (type = 5 and cart_no regexp 'QUU001$') " +
    					"order by timestamp desc limit 50");
			)
		{
    		st.setInt(1, id);
    			            		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	List<RapidPlayout> playoutList = new ArrayList<>();
		        			        	
		        	do {		        		
						String rt1 = rs.getString(1), 
								rt2 = rs.getString(2), 
								cart_no = rs.getString(3),
								type = rs.getString(4), 
								duration = rs.getString(5), 
								logo = rs.getString(6),
								timestamp = rs.getString(7);
						
		        		playoutList.add(new RapidPlayout(rt1, rt2, cart_no, type, duration, logo, timestamp, null, null, null, null));
		                   	
		            }while(rs.next());		            
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getRapidPlayout " + ex.getMessage());
		}
		
    	return null;
    }
	
	
	public List<QuuVN> getQuuVN(String ids, String startDate, String endDate)
    {
		//Using in() is more efficient than FIND_IN_SET() but to use that we need to convert the CSV into a List of ints and create as many placeholders as campaign ids. 
		List<Integer> campaignIds = Arrays.stream(ids.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(Integer::parseInt).toList();
		String placeholders = campaignIds.stream().map(i -> "?").collect(Collectors.joining(","));
		
    	try(
    			Connection conn = getBusinessDBConnection();
    			PreparedStatement st = conn.prepareStatement("SELECT l.campaign_id, rs.id, rs.sid, rs.call_letters, DATE(l.timestamp) AS log_date, COUNT(*) AS quus_sent " +
									    				    "FROM quu_reports.jg_log l " +
									    				    "JOIN qb_radio_stations rs ON rs.id = l.radio_station_id " +
									    				    "WHERE l.campaign_id IN (" + placeholders + ") " +
									    				    "AND l.type IN (1,2,11,12,13,17,18,19,20,21) " +
									    				    "AND l.timestamp >= ? AND l.timestamp < ? " +
									    				    "GROUP BY l.campaign_id, rs.id, rs.sid, rs.call_letters, DATE(l.timestamp)");
			)
		{
    		int idx = 1;
    		
    		for (Integer id : campaignIds) 
    		{
    		    st.setInt(idx++, id);
    		}
		    
    		LocalDate start = LocalDate.parse(startDate),
				end = LocalDate.parse(endDate);
    		
    		st.setTimestamp(idx++, Timestamp.valueOf(start.atStartOfDay()));
    		
    		//l.timestamp BETWEEN '2026-05-18' AND '2026-05-24' is equivalent to l.timestamp BETWEEN '2026-05-18 00:00:00' AND '2026-05-24 00:00:00' thats why we set the end date to endDate + 1 day at start of the day.
    		st.setTimestamp(idx++, Timestamp.valueOf(end.plusDays(1).atStartOfDay()));  //Same as midnight of the passed end date 
	            		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	List<QuuVN> detailList = new ArrayList<>();
		        	
		        	do {
		        		
		            	detailList.add(new QuuVN(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getInt(6)));
		                   	
		            }while(rs.next());
		            
		            return detailList;
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getQuuVN " + ex.getMessage());
		}
		
    	return null;
    }
	
	
	public List<AdSyncAudit> getAdSyncAudit(String marketName, String startDate, String endDate)
	{
		try(
    			Connection conn = getReportsDBConnection();
    			PreparedStatement st = conn.prepareStatement("SELECT DISTINCT rs.id AS `QID`, rs.call_letters, rss.name AS `market`, rsg.name AS `group`, i.name AS order_name, a.name AS advertiser_name, 'AdSync' AS `type`, "
    					+ "c.id AS campaign_id, c.start_date, c.end_date, c.created_on, c.created_by_email, "
    					+ "CONCAT('https://advertiserexperience.com/Quu2Go/Preview.aspx?campaign_type=BizRDS&campaign_id=', c.id) AS preview_url, "
    					+ "CONCAT(IF(st.rt1 IS NOT NULL, CONCAT(st.rt1, ' '), ''), IFNULL(st.rt2, '')) AS `Quu Text`, "
    					+ "ls.cart_nos, IFNULL(ls.quus_sent, 0) AS `Quus sent`, "
    					+ "'"+startDate + "', '" + endDate + "' "
    					+ "FROM b2b.qb_campaigns_new AS c "
    					+ "JOIN b2b.qb_items AS i ON i.id = c.item_id "
    					+ "JOIN b2b.qb_advertisers AS a ON a.id = i.advertiser_id "
    					+ "JOIN b2b.qb_campaign_rds AS st ON st.campaign_id = c.id "
    					+ "JOIN b2b.qb_campaigns_times_new AS t ON t.campaign_id = c.id "
    					+ "JOIN b2b.qb_campaigns_stations AS s ON s.time_id = t.id "
    					+ "JOIN b2b.qb_radio_stations AS rs ON rs.id = s.radio_station_id "
    					+ "JOIN b2b.qb_radio_station_subgroups AS rss ON rss.id = rs.radio_station_subgroup_id AND rss.name = ? "
    					+ "JOIN b2b.qb_radio_station_groups AS rsg ON rsg.id = rss.radio_station_group_id "
    					+ "LEFT JOIN "
    					+ "( "
    					+ "    SELECT l.campaign_id, l.radio_station_id, GROUP_CONCAT(DISTINCT l.cart_no ORDER BY l.cart_no) AS cart_nos, COUNT(*) AS quus_sent "
    					+ "    FROM b2b.qb_radio_station_subgroups AS lrss "
    					+ "    JOIN jg_log AS l ON l.radio_station_subgroup_id = lrss.id "
    					+ "    AND l.type = 0 "
    					+ "    AND l.`timestamp` >= ? AND l.`timestamp` < DATE_ADD(?, INTERVAL 1 DAY) "
    					+ "    WHERE lrss.name = ? "
    					+ "    GROUP BY l.campaign_id, l.radio_station_id "
    					+ ") AS ls ON ls.campaign_id = c.id AND ls.radio_station_id = rs.id "
    					+ "WHERE (c.end_date >= ? AND c.end_date < DATE_ADD(?, INTERVAL 1 DAY)) "
    					+ "OR c.is_active = 1 "
    					+ "OR c.start_date > CURRENT_DATE() "
    					+ "ORDER BY rs.sid, c.id");
			)
		{
			int parameter = 1;
			
			st.setString(parameter++, marketName);		    
			st.setDate(parameter++, java.sql.Date.valueOf(startDate));
		    st.setDate(parameter++, java.sql.Date.valueOf(endDate));
		    st.setString(parameter++, marketName);
		    st.setDate(parameter++, java.sql.Date.valueOf(startDate));
		    st.setDate(parameter++, java.sql.Date.valueOf(endDate));
    			            		
    		try(ResultSet rs = st.executeQuery();)
    		{
		        if(rs.next())
		        {
		        	List<AdSyncAudit> adSyncAuditList = new ArrayList<>();
		        			        	
		        	do {		
						
						adSyncAuditList.add(new AdSyncAudit(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getString(7),
								rs.getInt(8),rs.getString(9),rs.getString(10),rs.getString(11),rs.getString(12),rs.getString(13),rs.getString(14),rs.getString(15),
								rs.getInt(16),rs.getString(17),rs.getString(18)));
		                   	
		            }while(rs.next());	
		        	
		        	return adSyncAuditList;
		        }
    		}
	    }
		catch (SQLException ex)
		{
			System.out.println(new java.util.Date() + "NetworkApp:QuuDAO getAdSyncAudit " + ex.getMessage());
		}
		
    	return null;
	}
}
