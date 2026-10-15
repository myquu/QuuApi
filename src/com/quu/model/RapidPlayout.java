package com.quu.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class RapidPlayout {

	private String artist;
	private String title;
	@JsonProperty("id")
	private String cart;
	private String type;
	private String duration;
	private String imageUrl;
	private String time;
	
	private String status;
	private String album;
	private String iTunesTrackUrl;
	private String previewUrl;
}
