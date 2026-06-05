package com.ghr.tracker.service;

import com.ghr.common.error.ResourceNotFoundException;
import com.ghr.tracker.domain.OutbreakAlert;
import com.ghr.tracker.repo.OutbreakAlertRepository;
import com.ghr.tracker.web.dto.OutbreakDto;
import com.ghr.tracker.web.dto.PagedResponse;
import com.ghr.tracker.web.mapper.OutbreakMapper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OutbreakService {

    private static final int MAX_SIZE = 100;

    private final OutbreakAlertRepository repository;
    private final OutbreakMapper mapper;

    public OutbreakService(OutbreakAlertRepository repository, OutbreakMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    /** Paginated outbreak feed, newest first, with optional filters. Page/size are clamped. */
    @Cacheable(value = "outbreaks",
            key = "(#disease ?: '') + '|' + (#region ?: '') + '|' + (#since ?: '') + '|' + #page + '|' + #size")
    public PagedResponse<OutbreakDto> list(String disease, String region, OffsetDateTime since,
                                           int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), MAX_SIZE),
                Sort.by(Sort.Direction.DESC, "publishedAt"));
        Specification<OutbreakAlert> spec = filters(disease, region, since);
        Page<OutbreakDto> result = repository.findAll(spec, pageable).map(mapper::toDto);
        return PagedResponse.of(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Cacheable(value = "outbreak", key = "#id")
    public OutbreakDto get(Long id) {
        return repository.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Outbreak not found: " + id));
    }

    /** Builds an AND of predicates for only the non-null filters (no null binds). */
    private static Specification<OutbreakAlert> filters(String disease, String region, OffsetDateTime since) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (disease != null) predicates.add(cb.equal(root.get("diseaseSlug"), disease));
            if (region != null) predicates.add(cb.equal(root.get("whoRegion"), region));
            if (since != null) predicates.add(cb.greaterThanOrEqualTo(root.get("publishedAt"), since));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
