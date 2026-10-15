package com.quu.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import com.quu.dao.IReportDAO;
import com.quu.util.Constant;
import com.quu.model.AdSyncAudit;
import com.quu.model.CartAssignment;
import com.quu.model.QuuVN;
import com.quu.model.RTAffidavitLog;
import com.quu.model.RTAffidavitMetadata;
import com.quu.model.RTAffidavitRecord;
import com.quu.model.RTAffidavitResponse;
import com.quu.model.RTLog;
import com.quu.model.RTAffidavitReportMetadata;
import com.quu.model.RTAffidavitSummary;
import com.quu.model.RTAffidavitSummaryResponse;
import com.quu.model.RapidPlayout;
import com.quu.model.Station;
import com.quu.model.TimeAvailablePerHour;
import com.quu.model.TimeAvailablePerHourOutput;
import com.quu.util.Scheduler;
import com.quu.util.Util;


@ApplicationScoped
public class ReportService implements IReportService{

	private static final Set<Integer> RT_AFFIDAVIT_TYPES = Set.of(1, 2, 11, 12, 13, 17, 18, 19, 20, 21, 22, 23);  //All BB types

	@Inject
    private IReportDAO reportDAO;
	
	public List<RTLog> getRTLogs(String sid)
	{
		Map<String, Station> stationSidMap = Scheduler.stationMaps.getStationSidMap();
		
		Station station = stationSidMap.get(sid);
		
		final ZonedDateTime gmtCurrentDateTime = ZonedDateTime.ofInstant(Instant.ofEpochSecond(System.currentTimeMillis()/1000), ZoneId.of("GMT")),
        		stationCurrentDateTime = Util.getDateDetail(gmtCurrentDateTime.toLocalDateTime(), "GMT", station.getTzName());
		
		return reportDAO.getRTLogs(station.getId(), stationCurrentDateTime.format(Constant.dateFormatter));
	}	

	public RTAffidavitResponse getRTAffidavit(String campaignIds, String stationIdStr, String startDateStr, String endDateStr)
	{
		if(campaignIds == null || campaignIds.isBlank() || stationIdStr == null || stationIdStr.isBlank()
				|| startDateStr == null || startDateStr.isBlank() || endDateStr == null || endDateStr.isBlank())
		{
			throw new IllegalArgumentException("campaignIds, stationId, startDate and endDate are required");
		}

		final int stationId = Integer.parseInt(stationIdStr.trim());
		final LocalDate startDate = LocalDate.parse(startDateStr.trim()),
			endDate = LocalDate.parse(endDateStr.trim());
		
		Map<Integer, Station> stationIdMap = Scheduler.stationMaps.getStationIdMap();
		Station station = stationIdMap == null ? null : stationIdMap.get(stationId);

		if(station == null)
		{
			throw new IllegalArgumentException("stationId does not identify an active station");
		}

		LinkedHashSet<Long> allIds = new LinkedHashSet<>();
		LinkedHashSet<Long> rtIds = new LinkedHashSet<>();
		LinkedHashSet<Long> bizIds = new LinkedHashSet<>();
		LinkedHashSet<Long> qtcIds = new LinkedHashSet<>();
		LinkedHashSet<Long> upNextIds = new LinkedHashSet<>();

		for(String item : campaignIds.split(",", -1))
		{
			String[] parts = item.trim().split("-", -1);

			if(parts.length != 2 || parts[0].isBlank() || parts[1].isBlank())
			{
				throw new IllegalArgumentException("Each campaignIds entry must use campaignId-typeId format");
			}

			final long campaignId = Long.parseLong(parts[0].trim());
			final int typeId = Integer.parseInt(parts[1].trim());

			allIds.add(campaignId);
			
			//Ad sync
			if(typeId == 0)
			{
				bizIds.add(campaignId);
			}
			//QTC
			else if(typeId == 14)
			{
				qtcIds.add(campaignId);
			}
			//Up next
			else if(typeId == 15)
			{
				upNextIds.add(campaignId);
			}
			//BBs
			else if(RT_AFFIDAVIT_TYPES.contains(typeId))
			{
				rtIds.add(campaignId);
			}
			else
			{
				throw new IllegalArgumentException("Unsupported typeId " + typeId);
			}
		}

		List<RTAffidavitLog> logs = reportDAO.getRTAffidavit(toCsv(rtIds), toCsv(bizIds), toCsv(qtcIds), toCsv(upNextIds),	
				stationId, startDate.toString(), endDate.toString());

		if(logs == null)
		{
			return null;
		}

		List<RTAffidavitRecord> records = logs.stream()
				.map(log -> new RTAffidavitRecord(station.getCallLetters(), String.valueOf(station.getId()), log.getAiredAt(),
						log.getDurationSeconds(), getAffidavitType(log.getType()),
						joinQuuText(log.getRt1(), log.getRt2()), log.getCartNumber(), log.getCampaignId(),
						log.getInputArtist(), log.getInputTitle(), log.getCategory(), log.getQuuImageUrl(), log.getAdvertiser()))
				.toList();

		RTAffidavitMetadata metadata = new RTAffidavitMetadata("Quu Campaign Report", List.of(station.getCallLetters()),
				startDate.toString(), endDate.toString(), records.size(), new ArrayList<>(allIds));

		return new RTAffidavitResponse(metadata, records);
	}

	public RTAffidavitSummaryResponse getRTAffidavitSummary(String groupCode, String yearMonthStr)
	{
		final YearMonth yearMonth;

		try
		{
			yearMonth = YearMonth.parse(yearMonthStr);
		}
		catch (DateTimeParseException ex)
		{
			throw new IllegalArgumentException("yearMonth must use YYYY-MM format");
		}
		
		YearMonth currentMonth = YearMonth.now();
		
		//We only pull data for completed days. If the report is being queried for a past month, set end date to the end of that month. Else, set it to yesterday. 
		LocalDate periodStart = yearMonth.atDay(1),  //first day of the month
			periodEnd = yearMonth.isBefore(currentMonth) ? yearMonth.atEndOfMonth() : LocalDate.now().minusDays(1);   
		
		List<RTAffidavitSummary> list = reportDAO.getRTAffidavitSummary(groupCode, periodStart.toString(), periodEnd.toString());
		
		if(list == null)
		{
			return null;
		}
		
		RTAffidavitReportMetadata metadata = new RTAffidavitReportMetadata(
				list.get(0).getGroup(),  //All records will have the same group name so we use the first one.
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")),
				periodStart.toString(),
				periodEnd.toString(),
				list.size());

		return new RTAffidavitSummaryResponse(metadata, list);
	}
	
	
	public List<CartAssignment> getCartAssignmentHistory(int campaignId)
	{
		return reportDAO.getCartAssignmentHistory(campaignId);
	}
	
	
	//If the SID is invalid only then will the below method return null.
	public TimeAvailablePerHourOutput getTimeAvailablePerHour(String sid, String date)
	{
		Map<String, Station> stationSidMap = Scheduler.stationMaps.getStationSidMap();
		
		Station station = stationSidMap.get(sid);
		
		if(station != null)
		{					
			Map<Integer, TimeAvailablePerHour> hourMap = reportDAO.getTimeAvailablePerHour(station.getId(), date);
			
			List<TimeAvailablePerHour> hourArr = new ArrayList<>();
			
			//The map fetched above could be missing some hours of the day (if there was no data for that hour) but we want to include all hours in the response so we insert the missing hours below.
			//Loop over all hours of the day and insert the missing hours
			for(int hour=0; hour<=23; hour++)
			{
				TimeAvailablePerHour timeAvailable = hourMap.get(hour);
				
				if(timeAvailable != null)
				{
					hourArr.add(timeAvailable);
				}	
				//If there is no data for this hour then create an empty obj (having 0  durations) and insert it for that hour.
				else
				{
					hourArr.add(new TimeAvailablePerHour(hour));
				}
			}
			
			return new TimeAvailablePerHourOutput(sid, station.getCallLetters(), date, hourArr);
		}
		
		return null;
	}
	
	//Logo will have the 600x600 image url becauase this data will come from the new Rapid logging post.
	public List<RapidPlayout> getRapidPlayout(int id)
	{
		Map<Integer, Station> stationSidMap = Scheduler.stationMaps.getStationIdMap();
		
		Station station = stationSidMap.get(id);
		
		if(station != null)
		{					
			List<RapidPlayout> playoutList = reportDAO.getRapidPlayout(id);			
			
			if(playoutList != null)
			{
				playoutList = getDedupedPlayoutList(playoutList);
				
				for (int i = 0; i < playoutList.size(); i++) 
				{
					RapidPlayout playout = playoutList.get(i);
					
					int typeI = Integer.parseInt(playout.getType());
					
					if(i == 0)
					{
						playout.setStatus("playing");
						
						if(typeI == 0)
						{
                            playout.setType("spot");
                        }
						else
						{
                            playout.setType("song");
						}
					}
					else
					{
						playout.setStatus("history");
						
						if(Arrays.stream(new int[] {1,11,12,13,18,19,21}).anyMatch(n -> n == typeI))
						{
                            playout.setType("spot");
                        }
						else
						{
                            playout.setType("song");
						}
					}
					
					playout.setAlbum("Not supporting");
					playout.setITunesTrackUrl("Not supporting");
					playout.setPreviewUrl("Not supporting");
					
					playout.setDuration(getDurationInHHMMSS(playout.getDuration()));					
				}
			}	
			
			return playoutList;
		}
		
		return null;
	}
	
	
	public List<QuuVN> getQuuVN(String ids, String startDate, String endDate)
	{
		return reportDAO.getQuuVN(ids, startDate, endDate);
	}
	
	
	public List<AdSyncAudit> getAdSyncAudit(String marketName)
	{
		LocalDate endDateObj = LocalDate.now(),  //Will use the server TZ
			startDateObj = endDateObj.minus(30, ChronoUnit.DAYS);
		
		return reportDAO.getAdSyncAudit(marketName, startDateObj.format(Constant.dateFormatter), endDateObj.format(Constant.dateFormatter));
	}
	
	
	/////////////////////////////////////////  HELPER METHODS  /////////////////////////////////////////

	private String toCsv(Set<Long> ids)
	{
		return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
	}

	private String getAffidavitType(int type)
	{
		switch (type) {
            case 0:
                return "AdSync";
            case 1:
                return "Sponsor";
            case 2:
                return "Station Promo";
            case 4:
                return "Default";
            case 5:
                return "Music";
            case 6:
                return "Emergency";
            case 7:
                return "News Blast";
            case 8:
                return "Top Of Hour";
            case 9:
                return "Network";
            case 10:
                return "Watermark";
            case 11:
                return "Content Partner";
            case 12:
                return "Day-Part Sponsor";
            case 13:
                return "Top-of-Hour Sponsor";
            case 14:
                return "QTC";
            case 15:
                return "Up Next";
            case 16:
                return "Network Ad";
            case 17:
                return "CP Placeholder";
            case 18:
                return "QuuVN CP";
            case 19:
                return "QuuVN Local CP";
            case 20:
                return "Alternating Content Promo";
            case 21:
                return "Alternating Content Sponsor";
            case 22:
                return "Sports Promo";
            case 23:
                return "Sports Sponsor";
        }

		throw new IllegalArgumentException("Unsupported log type " + type);
	}

	private String joinQuuText(String rt1, String rt2)
	{
		return java.util.stream.Stream.of(rt1, rt2).filter(value -> value != null && !value.isBlank()).collect(Collectors.joining(" "));
	}
	
	//Removes adjacent duplicate campaign Ids from the playout list. Only BB carts can be duplicates.
	private List<RapidPlayout> getDedupedPlayoutList(List<RapidPlayout> playoutList) {
		
		List<RapidPlayout> dedupedPlayoutList = new ArrayList<>();
		
		dedupedPlayoutList.add(playoutList.get(0));  //Add the first playout always.

		for (int i = 1; i < playoutList.size(); i++) 
		{
			RapidPlayout currentPlayout = playoutList.get(i),
				previousPlayout = playoutList.get(i-1);
			
			//There cannot be duplicate carts but there can be the same campaign id attached to adjacent carts so we check the campaign ids here. Only BBs can be dups.
			int indexOfcurrentCartCampaignId = currentPlayout.getCart().indexOf("-"),
				indexOfpreviousCartCampaignId = previousPlayout.getCart().indexOf("-");
			
			if (indexOfcurrentCartCampaignId != -1 && indexOfpreviousCartCampaignId != -1) 
			{
				String currentCampaignId = currentPlayout.getCart().substring(indexOfcurrentCartCampaignId+1),
					previousCampaignId = previousPlayout.getCart().substring(indexOfpreviousCartCampaignId+1);
								
				if (!currentCampaignId.equals(previousCampaignId)) 
				{
					dedupedPlayoutList.add(currentPlayout);
				}
			}			
			else
			{
				dedupedPlayoutList.add(currentPlayout);
			}
			
			//break out of the loop if we have reached 10 playouts already.
			if (dedupedPlayoutList.size() >= 10)
			{
				break;
			}
		}
		
		/*
		//Limit the result to 10 playouts only. Not needed
		if (dedupedPlayoutList.size() > 10) 
		{
			return dedupedPlayoutList.subList(0, 10);
		} 
		else 
		{
			return dedupedPlayoutList;
		}
		*/
		
		return dedupedPlayoutList;
	}
	
	private String getDurationInHHMMSS(String durationInSeconds)
    {
		int duration = Integer.parseInt(durationInSeconds);
		
        int hours = duration / 3600;
        int minutes = (duration % 3600) / 60;
        int seconds = duration % 60;

        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
}
