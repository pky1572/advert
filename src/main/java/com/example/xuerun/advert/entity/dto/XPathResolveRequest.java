package com.example.xuerun.advert.entity.dto;

import lombok.Data;

/**
 * XPath 校验请求。
 */
@Data
public class XPathResolveRequest {
    private String sessionId;
    private String xpath;
}
