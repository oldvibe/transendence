package ma.wcupatlas.modules.reviews.controller;

import jakarta.validation.Valid;
import java.util.*;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.reviews.dto.ReviewDtos;
import ma.wcupatlas.modules.reviews.entity.ReviewTargetType;
import ma.wcupatlas.modules.reviews.service.ReviewService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDtos.Response create(
        @AuthenticationPrincipal UserPrincipal p,
        @Valid @RequestBody ReviewDtos.Create r
    ) {
        return service.create(p.userId(), r);
    }

    @GetMapping
    public PageResponse<ReviewDtos.Response> list(
        @RequestParam ReviewTargetType targetType,
        @RequestParam UUID targetId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.list(
            targetType,
            targetId,
            WebPageables.of(page, size, null)
        );
    }

    @PatchMapping("/{id}")
    public ReviewDtos.Response update(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID id,
        @Valid @RequestBody ReviewDtos.Update r
    ) {
        return service.update(p.userId(), id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID id
    ) {
        service.delete(p.userId(), id);
    }
}
