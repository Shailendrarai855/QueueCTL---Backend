package com.QueueCTL.QueueCTL;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;


import java.awt.*;

@SpringBootApplication
public class QueueCtlApplication {

	public static void main(String[] args) {
		ApplicationContext ctx = SpringApplication.run(QueueCtlApplication.class, args);
		System.out.println("CLI Application");
	}

}
