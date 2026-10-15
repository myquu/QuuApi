package com.quu.vcreative.service;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import com.quu.dao.IQuuDAO;
import com.quu.model.Station;
import com.quu.model.StationMaps;
import com.quu.util.Constant;
import com.quu.util.Scheduler;
import com.quu.util.Util;


@RequestScoped
public class CampaignService implements ICampaignService{

	//We tried to inject IQuuDAO but it didn't work maybe because of its Application scope.
	
	@Inject
    private ICampaignDAO campaignDAO;
		

    //Handles both add and edit of an Order and line items inside it. We are using the same connection object to add the Order and its line items. This is to prevent headless Adsyncs (Ad syncs without Orders).
    @Override
    public CampaignOut save(CampaignIn campaignIn) 
    {
        CampaignOut campaignOut = new CampaignOut();
        campaignOut.setVcPoid(campaignIn.getVC_POID());

        int itemId = campaignDAO.saveOrder(campaignIn);

        if(itemId != -1)
        {
            String activeLineitemIds = "";
            List<LineItemOut> lineItemOuts = new ArrayList<LineItemOut>();
            
            for(LineItemIn lineItemIn : campaignIn.getLineItems())
            {
                if (lineItemIn.getStartDate() == null || lineItemIn.getEndDate() == null) 
                {
                    continue;
                }
                
                //Check for valid campaign. End date should not be before start date and line 1 should not be null.
                LocalDate startDate = LocalDate.parse(lineItemIn.getStartDate(), Constant.dateFormatter), 
                        endDate = LocalDate.parse(lineItemIn.getEndDate(), Constant.dateFormatter);
                
                if(endDate.isBefore(startDate) || lineItemIn.getLine1() == null)
                {
                    continue;
                }
                
                
                String VCImageUrl = lineItemIn.getImageUrl(), imageName = null;
                
                if(VCImageUrl != null)
                {
                    imageName = VCImageUrl.substring(VCImageUrl.lastIndexOf("/")+1);
                    lineItemIn.setImageName(imageName);
                }
                
                List<String> list = Util.setDPSFields(lineItemIn.getLine1(), lineItemIn.getLine2());
                
                if(list != null)
                {
                	//Populate DPS fields using reflection
                    try 
                    {
                        for(int i=0; i<list.size(); i++)
                        {
                            PropertyDescriptor pd = new PropertyDescriptor("dps"+(i+1), lineItemIn.getClass());
                            pd.getWriteMethod().invoke(lineItemIn, list.get(i));  //Call setter on specified property (setDps1())
                        }
                    } 
                    catch (IntrospectionException | IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {}
                }
                
                int[] ret = campaignDAO.saveLineItem(itemId, lineItemIn);
                
                if(ret != null)
                {
                    int lineItemId = ret[0], active = ret[1];
                    
                    //WHEN VCREATIVE STARTS HANDLING -1 AND -2 ERORS ON THEIR SIDE THEN UNCOMMENT THE BELOW CODE AND UNCOMMENT THE ERROR BLOCKS IN THE 2 SPs.
                    //if(!(lineItemId == -1 || lineItemId == -2))  //-1 is failure in creating the line item, -2 is when the order id does not exist. 
                    //{   
                        if(active == 1)
                        {
                            activeLineitemIds += lineItemId + ",";
                        }
                        
                        //Copy the image to our imageserver
                        if(imageName != null)
                        {
                            final String imageNameF = imageName;
                            new Thread(() -> saveImageOnImageserver(VCImageUrl, lineItemId, imageNameF)).start();
                        }
                    //}
                    
                    lineItemOuts.add(new LineItemOut(lineItemIn.getVC_LineItem_ID(), lineItemId, (Constant.BIZCAMPAIGNPREVIEWURL + lineItemId)));
                }
            }
            
            campaignOut.setLineItems(lineItemOuts);
            
            //If any line item is active clear the cache.
    		if(!activeLineitemIds.isEmpty())
            {
                final String activeLineitemIdsF = activeLineitemIds.substring(0, activeLineitemIds.length()-1);  //Remove the last comma
                
                new Thread(() -> Util.clearQuuRDSCache(String.valueOf(activeLineitemIdsF), 0)).start();
            }
        }
                
        return campaignOut;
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
    	String status = "0"; //Invalid PO id or line item id
    	
    	String station_ids = "",  //These are ids of assignable stations
			unpartneredStations = "", unlicensedStations = "";
    	
    	List<StationCart> partneredStationCartList = new ArrayList<>();  
		    		
    	Map<String, Station> stationMap = Scheduler.stationMaps.getStationCallLettersMap();
    	
    	for(StationCart stationCarts : campaignStation.getStationCartList()) //for each station
    	{
    		String callLetters = stationCarts.getStation();
    		callLetters = callLetters.toUpperCase().replaceFirst("-FM$", "");
    		
    		Station station = stationMap.get(callLetters);    		
    		
    		//Station is not in Quu
    		if(station == null)
    		{
    			unpartneredStations += stationCarts.getStation() + ",";
    		}
    		//Station is in Quu but does not have Adsync license. Station settings > Package > Advertiser or Advertiser unlimited (3 or 4).
    		else if(!ArrayUtils.contains(new int[]{3,4}, station.getPackage1()))
    		{
    			unlicensedStations += stationCarts.getStation() + ",";
    		}
    		//Station is partnered and licensed for Adsync
    		/*else
    		{
    			station_ids += station.getId() + ",";
    			
    			//If KWXX was added above then add KWXX-HD5 also.
    			if(station.getId() == 180707)
    			{
					station_ids += "181813,";
    			}
	    		
	    		partneredStationCartList.add(new StationCart(null, stationCarts.getCartList(), stationCarts.getVC_contractno(), station.getId(), station.getGroupCode(), station.getNoScrubCartno()));
	    		//campaignDAO.saveTraffic(campaignStation.getId(), station.getId(), String.join(",", cartList));
    		}*/
    		else
    		{
    			station_ids += station.getId() + ",";
    			
    			partneredStationCartList.add(new StationCart(null, stationCarts.getCartList(), stationCarts.getVC_contractno(), station.getId(), station.getGroupCode(), station.getNoScrubCartno()));
    			
    			//If KWXX was added above then add KWXX-HD5 also.
    			if(station.getId() == 180707)
    			{
					station = stationMap.get("KWXX-HD5");
					
					station_ids += station.getId() + ",";  //station_ids += "181813,";
					
					partneredStationCartList.add(new StationCart(null, stationCarts.getCartList(), stationCarts.getVC_contractno(), station.getId(), station.getGroupCode(), station.getNoScrubCartno()));
    			}    		
    		}
    	}
    	
    	//If there are assignable stations
    	if(!station_ids.isEmpty())
    	{
	    	station_ids = station_ids.substring(0, station_ids.length()-1);  //Remove the last comma	    	
	    		    		    	
	    	/*The below call
	    	 * 1. Adds the advertiser to the campaign by selecting an existing one or creating a new one.
	    	 * 2. Assigns new stations to the advertiser(if needed). 
	    	 * 3. Deletes all station assignments and add anew to the campaign.
	    	 * 4. Deletes existing rdo campaigns (linked to the campaign) and its spots.
	    	 * 5. Sets the Order and campaign to active.
	    	 * Returns the status, advertiser id, item id, start date and end date for use later.
	    	 */
	    	//TBD: Check that carts exist and after Deleting all non numeric characters from them they are not empty. Do this before the below call
	    	CampaignStationDetail detail = campaignDAO.assignStations(campaignStation.getVC_POID(), campaignStation.getId(), station_ids);
	    	
	    	//If its a VC campaign
	    	if(detail.getStatus() == 1)  //If it goes inside this block, status changes to 1 but that can change on line #275
	    	{
	    		status = "1";
	    		
	    		//Iterate over the list of stations
	    		for(StationCart stationCarts : partneredStationCartList)
	    		{
	    			List<String> scrubbedCartList = new ArrayList<String>();  //This and the below are reinitialised per station
	    			
	    			boolean scrubCart = stationCarts.getNoScrubCartno() == 0; //If noScrubCartno is 0 then we scrub carts by deleting all non numeric characters. Else we keep carts as is.
	    			
	    			//Iterate over the list of carts for each station
		    		for(String scrubbedCart : stationCarts.getCartList())
		    		{
		    			if(scrubCart)
		    			{		    			
			    			//Delete all non numeric characters from carts
			    			//scrubbedCart = scrubbedCart.replaceAll("\\D", "");
			    			
			    			//Delete all non digits preceding the first digit. Positive lookahead used here. This matches the rule in RDSParser for Ad syncs.
			    			scrubbedCart = scrubbedCart.replaceAll("^\\D+(?=\\d)", "");
		    			}
		    			
		    			//Weed out empty cart strings. Below we take only non empty carts.
		    			if(!scrubbedCart.isEmpty())
		    			{
		    				//Special handling of carts for Cumulus Media stations. vCreative may or may not send them with leading 0s. We make sure they are 6 digits long by padding with leading zeroes. If its already 6 digits or more we leave it as is.
		    				if("CU".equals(stationCarts.getGroupCode()))
				    		{
		    					scrubbedCart = String.format("%1$6s", scrubbedCart).replace(' ', '0');
				    		}		    				
		    				//Special handling of carts for Bell Media stations. Keep only the first 7 chars and discard the rest.
		    				else if("BC".equals(stationCarts.getGroupCode()))
				    		{
		    					scrubbedCart = scrubbedCart.length() > 7 ? scrubbedCart.substring(0, 7) : scrubbedCart;
				    		}
		    				/*Special handling of carts for Audacy stations. 
		    				Carts are like C144928 where C14 is the category and 4928 is the cart. 
		    				The 'C' may or may not get dropped in the above scrubbing depending on the station setting 
		    				so we apply a regex to drop either C14 or just the 14 here. We delete the first 2 or 3 chars.
							Just keep the last 4	
		    				*/  
		    				else if("AU".equals(stationCarts.getGroupCode()))
				    		{
		    					//scrubbedCart = scrubbedCart.replaceFirst("^(?:[BC]?\\d{2})(?=\\d{4,}$)", "");  //(?:) is a non capturing group
		    					scrubbedCart = scrubbedCart.substring(scrubbedCart.length() > 4 ? scrubbedCart.length() - 4 : 0);
				    		}
		    				
		    				//Prohibit carts 9998 or 9999 from being entered. These are used for fake events and if we allowed an ad sync with these carts then During Other BBs will not show during fake events. Only Defaults will show. 
		    				if(!Arrays.asList(new String[]{"9998", "9999"}).contains(scrubbedCart))
		    				{
		    					scrubbedCartList.add(scrubbedCart);
		    				}
		    			}
		    		}
		    		
		    		//The scrubbedCartList passed to the below function could be empty in which case an rdo campaign record will be added for the station but no specific spot would be added for that record.
		    		int ret = campaignDAO.assignStationCarts(detail.getAdvertiserId(), detail.getItemId(), campaignStation.getId(), detail.getStartDate(), detail.getEndDate(), stationCarts.getStationId(), stationCarts.getVC_contractno(), String.join(",", scrubbedCartList));
		    	
		    		//If the above call failed then set status to "0". We are saying in the enclosing loop if any pass fails then we will let the loop continue with other passes but the response will be a failure code.
		    		if(ret == 0)
		    		{
		    			status = String.valueOf(ret);
		    		}
	    		}
	    		
	    		//new Thread(() -> Util.clearQuuRDSCache()).start();	    		
	    		new Thread(() -> Util.clearQuuRDSCache(String.valueOf(campaignStation.getId()), 0)).start();	    		
	    	}
	    }
    	
    	return new String[]{status, unpartneredStations, unlicensedStations};
    }
    
    //This method deletes carts from stations within a line item.
    public String[] deleteStationsCarts(CampaignStationIn campaignStation)
    {
    	String status = "0"; //Invalid PO id or line item id
    	
    	String unpartneredStations = "", unlicensedStations = "";
    	
    	int ret = campaignDAO.campaignExists(campaignStation.getVC_POID(), campaignStation.getId());
    	
    	//If its a VC campaign
    	if(ret == 1)
    	{
    		Map<String, Station> stationMap = Scheduler.stationMaps.getStationCallLettersMap();
    		
	    	for(StationCart stationCarts : campaignStation.getStationCartList()) //for each station
	    	{
	    		String callLetters = stationCarts.getStation();
	    		callLetters = callLetters.toUpperCase().replaceFirst("-FM$", "");
	    		
	    		Station station = stationMap.get(callLetters);
	    		
	    		//Station is not in Quu
	    		if(station == null)
	    		{
	    			unpartneredStations += stationCarts.getStation() + ",";
	    		}
	    		//Station is in Quu but does not have Adsync license
	    		else if(!ArrayUtils.contains(new int[]{3,4}, station.getPackage1()))
	    		{
	    			unlicensedStations += stationCarts.getStation() + ",";
	    		}
	    		//Station is partnered and licensed for Adsync
	    		else 
	    		{
	    			List<String> scrubbedCartList = new ArrayList<String>();  
		    		
	    			//Delete all non numeric characters from carts
		    		stationCarts.getCartList().forEach(cart -> scrubbedCartList.add(cart.replaceAll("\\D", "")));
	    			
	    			campaignDAO.deleteStationsCarts(campaignStation.getVC_POID(), campaignStation.getId(), station.getId(), String.join(",", scrubbedCartList));
	    		}
	    	}
	    	
	    	status = "1";
    		
	    	//new Thread(() -> Util.clearQuuRDSCache()).start();
	    	new Thread(() -> Util.clearQuuRDSCache(String.valueOf(campaignStation.getId()), 0)).start();	    	
    	}
    	
    	return new String[]{status, unpartneredStations, unlicensedStations};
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
