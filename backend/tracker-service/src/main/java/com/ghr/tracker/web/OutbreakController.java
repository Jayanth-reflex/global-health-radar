package com.ghr.tracker.web;

import com.ghr.tracker.service.OutbreakService;
import com.ghr.tracker.web.dto.OutbreakDto;
import com.ghr.tracker.web.dto.PagedResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

/** Public read API: WHO outbreak-alert feed. */
@RestController
@RequestMapping("/api/v1")
public class OutbreakController {

    private final OutbreakService outbreakService;

    public OutbreakController(OutbreakService outbreakService) {
        this.outbreakService = outbreakService;
    }

    @GetMapping("/outbreaks")
    public PagedResponse<OutbreakDto> outbreaks(
            @RequestParam(required = false) String disease,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime since,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return outbreakService.list(disease, region, since, page, size);
    }

    @GetMapping("/outbreaks/{id}")
    public OutbreakDto outbreak(@PathVariable Long id) {
        return outbreakService.get(id);
    }
}
