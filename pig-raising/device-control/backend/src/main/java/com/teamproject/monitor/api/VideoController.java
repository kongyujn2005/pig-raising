package com.teamproject.monitor.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.model.Camera;
import com.teamproject.monitor.model.VideoEvent;
import com.teamproject.monitor.service.VideoService;

@RestController
@RequestMapping("/videos")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @GetMapping("/cameras")
    public List<Camera> cameras() {
        return videoService.cameras();
    }

    @GetMapping("/events")
    public List<VideoEvent> events(@RequestParam(defaultValue = "40") int limit) {
        return videoService.events(limit);
    }
}
