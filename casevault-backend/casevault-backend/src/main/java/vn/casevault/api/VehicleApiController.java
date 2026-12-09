package vn.casevault.api;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.records.VehicleDetail;
import vn.casevault.records.VehicleInput;
import vn.casevault.records.VehicleListItem;
import vn.casevault.records.VehicleService;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;

/** Man hinh Phuong tien (script.js: CFG.veh). vtype: Xe máy, Ô tô, Xe tải, Xe đạp điện. Khong co route xoa. */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleApiController {

    private final VehicleService vehicles;
    private final ActorResolver actors;
    private final ApiSupport support;

    public VehicleApiController(VehicleService vehicles, ActorResolver actors, ApiSupport support) {
        this.vehicles = vehicles;
        this.actors = actors;
        this.support = support;
    }

    @GetMapping
    public PageResult<VehicleListItem> list(@RequestParam(required = false) String q,
                                            @RequestParam(required = false) String vtype,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "" + PageResult.DEFAULT_SIZE) int size,
                                            @AuthenticationPrincipal AppUserDetails user) {
        return vehicles.list(q, vtype, page, size, actors.actor(user));
    }

    @GetMapping("/{id}")
    public VehicleDetail get(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return vehicles.get(id, actors.actor(user));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody VehicleInput body,
                                                      @AuthenticationPrincipal AppUserDetails user) {
        Long id = vehicles.create(body, actors.actor(user));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", id, "message", support.message(MessageCode.MSG_S04).message()));
    }

    @PutMapping("/{id}")
    public ApiMessage update(@PathVariable Long id, @RequestBody VehicleInput body,
                             @AuthenticationPrincipal AppUserDetails user) {
        vehicles.update(id, body, actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }
}
