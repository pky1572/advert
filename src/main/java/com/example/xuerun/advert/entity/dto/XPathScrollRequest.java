package com.example.xuerun.advert.entity.dto;

import lombok.Data;

/**
 * 截图滚动请求。absoluteY 为绝对滚动位置，deltaY 为相对滚动量。
 */
@Data
public class XPathScrollRequest {
    private String sessionId;
    private Integer y;
    private Integer dy;
}
