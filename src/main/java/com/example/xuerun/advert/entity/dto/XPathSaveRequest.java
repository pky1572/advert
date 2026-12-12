package com.example.xuerun.advert.entity.dto;

import lombok.Data;

/**
 * 保存取点结果请求。
 */
@Data
public class XPathSaveRequest {
    private Integer websiteid;
    private Integer locationid;
    /** region / scrollarea / divtitle */
    private String target;
    private String xpath;
    private String level;
}
