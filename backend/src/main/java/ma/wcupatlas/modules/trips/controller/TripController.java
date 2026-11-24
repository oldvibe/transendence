package ma.wcupatlas.modules.trips.controller;
import jakarta.validation.Valid;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.trips.dto.TripDtos;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.service.TripService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/trips")
public class TripController {
 private final TripService service; public TripController(TripService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public TripDtos.Detail create(@AuthenticationPrincipal UserPrincipal p,@Valid @RequestBody TripRequests.Create r){return service.create(p.userId(),r);}
 @GetMapping public PageResponse<TripDtos.Summary> list(@AuthenticationPrincipal UserPrincipal p,@RequestParam(required=false) UUID cityId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(p.userId(),cityId,WebPageables.of(page,size,null));}
 @GetMapping("/{tripId}") public TripDtos.Detail get(@AuthenticationPrincipal UserPrincipal p,@PathVariable UUID tripId){return service.get(p.userId(),tripId);}
 @PatchMapping("/{tripId}") public TripDtos.Detail update(@AuthenticationPrincipal UserPrincipal p,@PathVariable UUID tripId,@Valid @RequestBody TripRequests.Update r){return service.update(p.userId(),tripId,r);}
 @DeleteMapping("/{tripId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal UserPrincipal p,@PathVariable UUID tripId){service.delete(p.userId(),tripId);}
 @PostMapping("/{tripId}/items") @ResponseStatus(HttpStatus.CREATED) public TripDtos.Item add(@AuthenticationPrincipal UserPrincipal p,@PathVariable UUID tripId,@Valid @RequestBody TripRequests.AddItem r){return service.addItem(p.userId(),tripId,r);}
 @PatchMapping("/{tripId}/items/{itemId}") public TripDtos.Item updateItem(@AuthenticationPrincipal UserPrincipal p,@PathVariable UUID tripId,@PathVariable UUID itemId,@Valid @RequestBody TripRequests.UpdateItem r){return service.updateItem(p.userId(),tripId,itemId,r);}
 @DeleteMapping("/{tripId}/items/{itemId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void remove(@AuthenticationPrincipal UserPrincipal p,@PathVariable UUID tripId,@PathVariable UUID itemId){service.removeItem(p.userId(),tripId,itemId);}
}
