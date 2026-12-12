package com.example.xuerun.advert;

import com.example.xuerun.advert.config.AppProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@MapperScan(basePackages = "com.example.xuerun.advert.dao")
@EnableTransactionManagement
@EnableConfigurationProperties(AppProperties.class)
public class AdvertApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdvertApplication.class, args);
    }

}
