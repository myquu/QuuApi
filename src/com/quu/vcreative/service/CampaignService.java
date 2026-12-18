package com.quu.vcreative.service;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

import org.apache.commons.lang3.ArrayUtils;

import com.quu.vcreative.dao.ICampaignDAO;
import com.quu.vcreative.model.CampaignIn;
import com.quu.vcreative.model.CampaignOut;
import com.quu.vcreative.model.CampaignStationDetail;
import com.quu.vcreative.model.CampaignStationIn;
import com.quu.vcreative.model.ImageIn;
import com.quu.vcreative.model.LineItemIn;
import com.quu.vcreative.model.LineItemOut;
import com.quu.vcreative.model.StationCart;
import com.quu.model.Station;
import com.quu.util.Constant;
import com.quu.util.Scheduler;
import com.quu.util.Util;


@RequestScoped
public class CampaignService implements ICampaignService{

	//We tried to inject IQuuDAO but it didn't work maybe because of its Application scope.
	
	@Inject
    private ICampaignDAO campaignDAO;
		

	@Override
    public CampaignOut save(CampaignIn campaignIn) 
    {
        CampaignOut campaignOut = new CampaignOut();
        campaignOut.setVcPoid(campaignIn.getVC_POID());        

        int itemId = campaignDAO.saveOrder(campaignIn);
        if(itemId == -1 || itemId == -2)  //-1: SQL/database error, -2: corrupted/orphaned item id mapping
        {
            return campaignOut;
        }

        //Keep this stream sequential: it saves each line item and collects active IDs.
        List<Integer> activeLineItemIds = new ArrayList<>();
        
        List<LineItemIn> lineItems = campaignIn.getLineItems();
        
        List<LineItemOut> lineItemOuts = lineItems.stream()
            .filter(lineItem -> lineItem.getStartDate() != null && lineItem.getEndDate() != null)
            .filter(this::isValidLineItem)
            .map(lineItem -> {
                
            	String imageUrl = lineItem.getImageUrl();
                String imageName = null;

                if(imageUrl != null)
                {
                    imageName = imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
                    lineItem.setImageName(imageName);
                }

                populateDpsFields(lineItem);

                int[] ret = campaignDAO.saveLineItem(itemId, lineItem);  //ret[0] is lineItemId, ret[1] is active
                
                /*ret[0] can be
                -1: SQL/database error 
                -2: supplied item does not exist
                -3: supplied campaign does not exist
                -4: campaign belongs to a different item/PO
                */
                if (ret == null || ret[0] < 0)
                {
                    return null;
                }

                int lineItemId = ret[0];
                if(ret[1] == 1)
                {
                    activeLineItemIds.add(lineItemId);
                }

                if(imageName != null)
                {
                    final String savedImageName = imageName;
                    new Thread(() -> saveImageOnImageserver(imageUrl, lineItemId, savedImageName)).start();
                }

                return new LineItemOut(lineItem.getVC_LineItem_ID(), lineItemId, Constant.BIZCAMPAIGNPREVIEWURL + lineItemId);
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());

        campaignOut.setLineItems(lineItemOuts);

        String activeIds = activeLineItemIds.stream()  //convert to a comma separated string
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        if(!activeIds.isEmpty())
        {
            new Thread(() -> Util.clearQuuRDSCache(activeIds, 0)).start();
        }

        return campaignOut;
    }    

    private boolean isValidLineItem(LineItemIn lineItem)
    {
        LocalDate startDate = LocalDate.parse(lineItem.getStartDate(), Constant.dateFormatter),
    		endDate = LocalDate.parse(lineItem.getEndDate(), Constant.dateFormatter);

        return !endDate.isBefore(startDate) && lineItem.getLine1() != null;
    }

    private void populateDpsFields(LineItemIn lineItem)
    {
        List<String> dpsFields = Util.setDPSFields(lineItem.getLine1(), lineItem.getLine2());
        if(dpsFields == null)
        {
            return;
        }

        try
        {
            for(int i = 0; i < dpsFields.size(); i++)
            {
                PropertyDescriptor property = new PropertyDescriptor("dps" + (i + 1), lineItem.getClass());
                property.getWriteMethod().invoke(lineItem, dpsFields.get(i));
            }
        }
        catch(IntrospectionException | IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {}
    }

        
    //Updates the image field of a line item. 
    @Override
    public int assignImage(ImageIn imageIn) {
        
    	if(imageIn.getImageUrl() == null)
		{
			return 0; //Image url is not provided in the request
		}
    	
    	
    	String VCImageUrl = imageIn.getImageUrl(),
			imageName = VCImageUrl.substring(VCImageUrl.lastIndexOf("/")+1);
    	
    	imageIn.setImageName(imageName);
    	    	
    	int[] ret = campaignDAO.assignImage(imageIn);
    	
    	int found = ret[0]; 
    	
    	//If line item belongs to a VC Order. 
    	if(found == 1)
    	{
	    	//active status
	    	if(ret[1] == 1)
	    	{
	    		//new Thread(() -> Util.clearQuuRDSCache()).start();
	    		new Thread(() -> Util.clearQuuRDSCache(String.valueOf(imageIn.getId()), 0)).start();	    		
	    	}
    		    	
    		final String imageNameF = imageName;
    		
    		new Thread(() -> saveImageOnImageserver(VCImageUrl, imageIn.getId(), imageNameF)).start();
	    }
    	    	
    	return found;
    }
    
    //This method assigns stations to the campaign and adds specific carts to each station.
    public String[] assignStationsCarts(CampaignStationIn campaignStation)
    {
		Map<String, Station> stationMap = Scheduler.stationMaps.getStationCallLettersMap();
		
		List<String> unpartneredStationNames = new ArrayList<>(),
			unlicensedStationNames = new ArrayList<>();

		//Keep this stream sequential because it classifies stations into the two response lists.
		//map: one input -> one output, flatMap: one input -> zero, one, or multiple outputs
		List<StationCart> partneredStations = campaignStation.getStationCartList().stream()
			.flatMap(eachStation -> {
				String callLetters = eachStation.getStation().toUpperCase().replaceFirst("-FM$", "");
				Station station = stationMap.get(callLetters);
				
				//Station is not in Quu
				if(station == null)
				{
					unpartneredStationNames.add(eachStation.getStation());
					return Stream.empty();
				}				
				//Station is in Quu but does not have Adsync license. Station settings > Package > Advertiser or Advertiser unlimited (3 or 4).
				if(!ArrayUtils.contains(new int[]{3, 4}, station.getPackage1()))
				{
					unlicensedStationNames.add(eachStation.getStation());
					return Stream.empty();
				}
				
				//If it reaches here then the station is partnered and licensed for Adsync.
				
				StationCart primaryStation = new StationCart(null, eachStation.getCartList(), eachStation.getVC_contractno(), station.getId(), station.getGroupCode(), station.getNoScrubCartno());
				
				//There is special handling for KWXX so even though we added it above we don't return.
				if(station.getId() != 180707)
				{
					return Stream.of(primaryStation);
				}

				//If KWXX was added above then add KWXX-HD5 also and then return.
				Station hd5Station = stationMap.get("KWXX-HD5");
				StationCart hd5StationCart = new StationCart(null, eachStation.getCartList(), eachStation.getVC_contractno(), hd5Station.getId(), hd5Station.getGroupCode(), hd5Station.getNoScrubCartno());

				return Stream.of(primaryStation, hd5StationCart);
			})
			.collect(Collectors.toList());

		String unpartneredStations = unpartneredStationNames.stream().map(name -> name + ",").collect(Collectors.joining()),
			unlicensedStations = unlicensedStationNames.stream().map(name -> name + ",").collect(Collectors.joining()),
			stationIds = partneredStations.stream().map(station -> String.valueOf(station.getStationId())).collect(Collectors.joining(","));

		if(stationIds.isEmpty())
		{
			return new String[]{"0", unpartneredStations, unlicensedStations};
		}

		
		//Execution will reach here if there are assignable stations
		
		/*The below call
    	 * 1. Adds the advertiser to the campaign by selecting an existing one or creating a new one.
    	 * 2. Assigns new stations to the advertiser(if needed). 
    	 * 3. Deletes all station assignments and adds anew to the campaign.
    	 * 4. Deletes existing rdo campaigns (linked to the campaign) and its spots.
    	 * 5. Sets the Order and campaign to active.
    	 * Returns the status, advertiser id, item id, start date and end date for use later.
    	 */
    	//TBD: Check that carts exist and after Deleting all non numeric characters from them they are not empty. Do this before the below call
		CampaignStationDetail detail = campaignDAO.assignStations(campaignStation.getVC_POID(), campaignStation.getId(), stationIds);

		if(detail.getStatus() != 1)
		{
			return new String[]{"0", unpartneredStations, unlicensedStations};
		}

		
		boolean allAssignmentsSaved = partneredStations.stream()
			.map(station -> {
				List<String> carts = station.getCartList().stream()
						//If DoNotScrub cart is 0, delete all non digits preceding the first digit. Positive lookahead used here. This matches the rule in RDSParser for Ad syncs.
						.map(cart -> station.getNoScrubCartno() == 0 ? cart.replaceAll("^\\D+(?=\\d)", "") : cart)
						//Weed out empty cart strings.
						.filter(cart -> !cart.isEmpty())
						.map(cart -> {
							//Special handling of carts for Cumulus Media stations. vCreative may or may not send them with leading 0s. We make sure they are 6 digits long by padding with leading zeroes. If its already 6 digits or more we leave it as is.
							if("CU".equals(station.getGroupCode()))
							{
								return String.format("%1$6s", cart).replace(' ', '0');
							}
							//Special handling of carts for Bell Media stations. Keep only the first 7 chars and discard the rest.
							if("BC".equals(station.getGroupCode()))
							{
								return cart.length() > 7 ? cart.substring(0, 7) : cart;
							}
							/*Special handling of carts for Audacy stations. 
		    				Carts are like C144928 where C14 is the category and 4928 is the cart. 
		    				The 'C' may or may not get dropped in the above scrubbing depending on the station setting 
		    				so we apply a regex to drop either C14 or just the 14 here. We delete the first 2 or 3 chars. Just keep the last 4.	
		    				*/  
							if("AU".equals(station.getGroupCode()))
							{
								return cart.substring(cart.length() > 4 ? cart.length() - 4 : 0);
							}
							return cart;
						})
						//Prohibit carts 9998 or 9999 from being entered. These are used for fake events and if we allowed an ad sync with these carts then During Other BBs will not show during fake events. Only Defaults will show. 
						.filter(cart -> !"9998".equals(cart) && !"9999".equals(cart))
						.collect(Collectors.toList());

				int result = campaignDAO.assignStationCarts(detail.getAdvertiserId(), detail.getItemId(), campaignStation.getId(), detail.getStartDate(), detail.getEndDate(), station.getStationId(), station.getVC_contractno(), String.join(",", carts));
				
				//If the above call failed then set status to "0". We are saying in the enclosing loop if any pass fails then we will let the loop continue with other passes but the response will be a failure code.
				return result != 0;
			})
			//reduce starts with true and combines each value using &&. Therefore allAssignmentsSaved is true only when every database call succeeds.
			.reduce(true, (successful, currentResult) -> successful && currentResult);  //Used reduce instead of allMatch so every station is attempted even if some fail.

		new Thread(() -> Util.clearQuuRDSCache(String.valueOf(campaignStation.getId()), 0)).start();

		return new String[]{allAssignmentsSaved ? "1" : "0", unpartneredStations, unlicensedStations};
    }
    
    //This method deletes carts from stations within a line item.
    public String[] deleteStationsCarts(CampaignStationIn campaignStation)
    {
    	//If Invalid PO id or line item id
		if(campaignDAO.campaignExists(campaignStation.getVC_POID(), campaignStation.getId()) != 1)
		{
			return new String[]{"0", "", ""};  
		}

		
		Map<String, Station> stationMap = Scheduler.stationMaps.getStationCallLettersMap();
		
		List<String> unpartneredStationNames = new ArrayList<>(),
			unlicensedStationNames = new ArrayList<>();

		//Keep this stream sequential because each licensed station triggers a database delete.
		campaignStation.getStationCartList().stream()
				.forEachOrdered(requestedStation -> { //iterate in the order
					String callLetters = requestedStation.getStation().toUpperCase().replaceFirst("-FM$", "");
					Station station = stationMap.get(callLetters);
					
					//Station is not in Quu
					if(station == null)
					{
						unpartneredStationNames.add(requestedStation.getStation());
						return;
					}
					//Station is in Quu but does not have Adsync license
					if(!ArrayUtils.contains(new int[]{3, 4}, station.getPackage1()))
					{
						unlicensedStationNames.add(requestedStation.getStation());
						return;
					}
					
					//If it reaches here, station is partnered and licensed for Adsync
					String carts = requestedStation.getCartList().stream()
							.map(cart -> cart.replaceAll("\\D", ""))  //Delete all non numeric characters from carts
							.collect(Collectors.joining(","));

					campaignDAO.deleteStationsCarts(campaignStation.getVC_POID(), campaignStation.getId(), station.getId(), carts);
				});

		String unpartneredStations = unpartneredStationNames.stream()
				.map(name -> name + ",")
				.collect(Collectors.joining());
		String unlicensedStations = unlicensedStationNames.stream()
				.map(name -> name + ",")
				.collect(Collectors.joining());

		new Thread(() -> Util.clearQuuRDSCache(String.valueOf(campaignStation.getId()), 0)).start();

		return new String[]{"1", unpartneredStations, unlicensedStations};
    }
    
    public int deactivate(String POID, int id) {
        
    	int ret = campaignDAO.deactivate(POID, id);
    	
    	//new Thread(() -> Util.clearQuuRDSCache()).start(); 
    	new Thread(() -> Util.clearQuuRDSCache(String.valueOf(id), 0)).start();    	
    	
    	return ret;
    }
    
    //The below call (to Resize200And600) will create both the 200x200 and the 600x600 versions and save them.
    private void saveImageOnImageserver(String VCImageUrl, int id, String imageName)
    {
    	Map<String, String> params = new HashMap<String, String>();
		params.put("downloadFile", VCImageUrl);
		params.put("imagePath", "campaign_images/" + id + "/logo");
		params.put("fileName", imageName);
		params.put("requestFrom", "QuuAPI");
		
		Util.getWebResponse(Constant.SAVEIMAGESERVICE_URL, params, false);
    }
        
}
