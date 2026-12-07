package com.globalconstruction.portal.homecontroller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/")
public class HomeController {
	
	@GetMapping
	public String HomeMsg() {
		return "Backend started now... Welcome to Global Construction..";
	}
}
