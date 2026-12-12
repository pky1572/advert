package com.example.xuerun.advert.controller;

import com.example.xuerun.advert.entity.Position;
import com.example.xuerun.advert.entity.Reptile;
import com.example.xuerun.advert.entity.dto.XPathOpenRequest;
import com.example.xuerun.advert.entity.dto.XPathPickRequest;
import com.example.xuerun.advert.entity.dto.XPathResolveRequest;
import com.example.xuerun.advert.entity.dto.XPathSaveRequest;
import com.example.xuerun.advert.entity.dto.XPathScrollRequest;
import com.example.xuerun.advert.entity.dto.XPathSessionRequest;
import com.example.xuerun.advert.service.PositionService;
import com.example.xuerun.advert.service.ReptileService;
import com.example.xuerun.advert.service.XPathConfigService;
import com.example.xuerun.advert.service.XPathPickerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 可视化 XPath 取点接口。
 */
@RestController
@RequestMapping("/xpath/api")
public class XPathPickerApiController {

    private static final Logger log = LoggerFactory.getLogger(XPathPickerApiController.class);

    @Autowired
    private XPathPickerService pickerService;

    @Autowired
    private XPathConfigService configService;

    @Autowired
    private PositionService positionService;

    @Autowired
    private ReptileService reptileService;

    @PostMapping("/open")
    public Map<String, Object> open(@RequestBody XPathOpenRequest request) {
        return pickerService.open(request == null ? null : request.getUrl());
    }

    @PostMapping("/refresh")
    public Map<String, Object> refresh(@RequestBody XPathSessionRequest request) {
        return pickerService.refresh(request == null ? null : request.getSessionId());
    }

    @PostMapping("/back")
    public Map<String, Object> back(@RequestBody XPathSessionRequest request) {
        return pickerService.back(request == null ? null : request.getSessionId());
    }

    @PostMapping("/scroll")
    public Map<String, Object> scroll(@RequestBody XPathScrollRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("滚动参数不能为空");
        }
        return pickerService.scroll(request.getSessionId(), request.getY(), request.getDy());
    }

    @PostMapping("/pick")
    public Map<String, Object> pick(@RequestBody XPathPickRequest request) {
        if (request == null || request.getX() == null || request.getY() == null) {
            throw new IllegalArgumentException("取点坐标不能为空");
        }
        return pickerService.pick(request.getSessionId(), request.getX(), request.getY());
    }

    @PostMapping("/resolve")
    public Map<String, Object> resolve(@RequestBody XPathResolveRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("校验参数不能为空");
        }
        return pickerService.resolve(request.getSessionId(), request.getXpath());
    }

    @PostMapping("/close")
    public Map<String, Object> close(@RequestBody XPathSessionRequest request) {
        if (request != null) {
            pickerService.close(request.getSessionId());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        return result;
    }

    @GetMapping("/positions")
    public Map<String, Object> positions(@RequestParam("websiteid") Integer websiteid) {
        if (websiteid == null) {
            throw new IllegalArgumentException("websiteid 不能为空");
        }
        List<Position> positions = positionService.queryWebIdAotomatic(websiteid);
        List<Reptile> reptiles = reptileService.queryWebIdAotomatic(websiteid);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("positions", positions);
        result.put("reptiles", reptiles);
        return result;
    }

    @PostMapping("/save")
    public Map<String, Object> save(@RequestBody XPathSaveRequest request) {
        return configService.save(request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleError(Exception ex) {
        log.warn("XPath 取点接口失败", ex);
        String message = ex.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = ex.getClass().getSimpleName();
        }
        return error(HttpStatus.INTERNAL_SERVER_ERROR, message);
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
