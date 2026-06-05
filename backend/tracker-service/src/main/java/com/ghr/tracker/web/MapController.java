package com.ghr.tracker.web;

import com.ghr.tracker.service.MapService;
import com.ghr.tracker.web.dto.MapCellDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public read API: world-map choropleth (latest metric value per country). */
@RestController
@RequestMapping("/api/v1")
public class MapController {

    private final MapService mapService;

    public MapController(MapService mapService) {
        this.mapService = mapService;
    }

    @GetMapping("/map")
    public List<MapCellDto> map(@RequestParam String disease,
                                @RequestParam String metric,
                                @RequestParam(defaultValue = "latest") String date) {
        // v1 serves the latest snapshot; `date` is reserved for historical snapshots.
        return mapService.latest(disease, metric);
    }
}
