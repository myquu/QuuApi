DELIMITER $$

DROP PROCEDURE IF EXISTS rp_sproc_rta_get_logs$$

CREATE DEFINER=`root`@`localhost` PROCEDURE rp_sproc_rta_get_logs(
	IN in_rt_ids VARCHAR(1000),
	IN in_biz_ids VARCHAR(1000),
	IN in_networkad_ids VARCHAR(1000),
	IN in_upnext_ids VARCHAR(1000),
	IN in_include_rtdefault INT,
	IN in_include_mus INT,
	IN in_radio_station_id INT,
	IN in_start_date VARCHAR(15),
	IN in_end_date VARCHAR(15)
)
BEGIN
	SELECT DISTINCT
		DATE_FORMAT(l.`timestamp`, '%Y-%m-%dT%H:%i:%s') AS aired_at,
		l.`type`,
		l.duration,
		l.duration_actual,
		l.rt1,
		l.rt2,
		l.logo,
		l.cart_no,
		l.raw_artist,
		l.raw_title,
		l.raw_category,
		l.campaign_id
	FROM jg_log AS l
	WHERE l.radio_station_id = in_radio_station_id
		AND DATE(l.`timestamp`) BETWEEN in_start_date AND in_end_date
		AND (
			(in_include_rtdefault = 1 AND l.`type` = 4)
			OR (in_include_mus = 1 AND l.`type` = 5)
			OR (in_rt_ids <> '' AND l.`type` IN (1, 2, 11, 12, 13, 17, 18, 19, 20, 21)
				AND FIND_IN_SET(l.campaign_id, in_rt_ids) > 0)
			OR (in_biz_ids <> '' AND l.`type` IN (0, 10)
				AND FIND_IN_SET(l.campaign_id, in_biz_ids) > 0)
			OR (in_networkad_ids <> '' AND l.`type` = 16
				AND FIND_IN_SET(l.campaign_id, in_networkad_ids) > 0)
			OR (in_upnext_ids <> '' AND l.`type` = 15
				AND FIND_IN_SET(l.campaign_id, in_upnext_ids) > 0)
		)
	ORDER BY aired_at DESC;
END$$

DELIMITER ;
