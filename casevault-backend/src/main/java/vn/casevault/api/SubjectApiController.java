package vn.casevault.api;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import vn.casevault.records.RecordLinkService;
import vn.casevault.records.SubjectDetail;
import vn.casevault.records.SubjectInput;
import vn.casevault.records.SubjectListItem;
import vn.casevault.records.SubjectService;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;

/** Man hinh Doi tuong (script.js: CFG.sub). type = INDIVIDUAL | ORGANIZATION. Khong co route xoa. */
@RestController
@RequestMapping("/api/subjects")
public class SubjectApiController {

    public record RelationRequest(String relation) {
    }

    private final SubjectService subjects;
    private final RecordLinkService links;
    private final ActorResolver actors;
    private final ApiSupport support;

    public SubjectApiController(SubjectService subjects, RecordLinkService links, ActorResolver actors,
                                ApiSupport support) {
        this.subjects = subjects;
        this.links = links;
        this.actors = actors;
        this.support = support;
    }

    @GetMapping
    public PageResult<SubjectListItem> list(@RequestParam(required = false) String q,
                                            @RequestParam(required = false) String type,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "" + PageResult.DEFAULT_SIZE) int size,
                                            @AuthenticationPrincipal AppUserDetails user) {
        return subjects.list(q, type, page, size, actors.actor(user));
    }

    @GetMapping("/{id}")
    public SubjectDetail get(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return subjects.get(id, actors.actor(user));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody SubjectInput body,
                                                      @AuthenticationPrincipal AppUserDetails user) {
        Long id = subjects.create(body, actors.actor(user));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", id, "message", support.message(MessageCode.MSG_S04).message()));
    }

    @PutMapping("/{id}")
    public ApiMessage update(@PathVariable Long id, @RequestBody SubjectInput body,
                             @AuthenticationPrincipal AppUserDetails user) {
        subjects.update(id, body, actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }

    /** Gan phuong tien cho doi tuong: relation = OWNER (So huu) hoac USER (Su dung). */
    @PutMapping("/{id}/vehicles/{vehicleId}")
    public ApiMessage linkVehicle(@PathVariable Long id, @PathVariable Long vehicleId,
                                  @RequestBody RelationRequest body, @AuthenticationPrincipal AppUserDetails user) {
        links.linkSubjectVehicle(id, vehicleId, body.relation(), actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }

    @DeleteMapping("/{id}/vehicles/{vehicleId}")
    public ApiMessage unlinkVehicle(@PathVariable Long id, @PathVariable Long vehicleId,
                                    @AuthenticationPrincipal AppUserDetails user) {
        links.unlinkSubjectVehicle(id, vehicleId, actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }
}
