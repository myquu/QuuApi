package com.quu.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;


@AllArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties
public class QuuVN
{
	private int campaignId;
	private int id;
	private String sid;
	private String callLetters;
	private String date;
	private int quuSent;
}
