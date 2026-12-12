package com.example.xuerun.advert.entity.dto;

import lombok.Data;

/**
 * 截图取点请求，坐标单位为 CSS 像素，相对当前视口。
 */
@Data
public class XPathPickRequest {
    private String sessionId;
    private Double x;
    private Double y;
}
