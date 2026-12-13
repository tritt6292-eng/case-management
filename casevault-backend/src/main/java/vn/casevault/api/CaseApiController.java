package vn.casevault.api;

import java.util.List;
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
import vn.casevault.caseflow.service.CaseCommandService;
import vn.casevault.caseflow.service.CaseDetail;
import vn.casevault.caseflow.service.CaseHistoryItem;
import vn.casevault.caseflow.service.CaseListItem;
import vn.casevault.caseflow.service.CaseMeta;
import vn.casevault.caseflow.service.CaseQueryService;
import vn.casevault.caseflow.service.CaseSaveCommand;
import vn.casevault.caseflow.service.CaseStats;
import vn.casevault.caseflow.service.CaseWorkflowService;
import vn.casevault.common.Dates;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.records.RecordLinkService;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;

/**
 * Man hinh Vu viec (script.js: CFG.cases). Khong co route xoa ho so (FR-CASE-14).
 * GET /api/cases?q=&status=&page=0&size=20; tao/sua nhan dung cac truong form: title, category, status, assignee, created, description.
 */
@RestController
@RequestMapping("/api/cases")
public class CaseApiController {

    /** created dang yyyy-MM-dd; reason chi can khi tra ve hoac mo lai ho so. */
    public record CaseRequest(String title, String category, String status, String assignee, String created,
                              String description, String reason) {
        CaseSaveCommand toCommand() {
            return new CaseSaveCommand(title, category, status, assignee, Dates.parseOrNull(created), description, reason);
        }
    }

    public record CaseSaved(Long id, String code, String message) {
    }

    public record AssignRequest(Long assigneeId) {
    }

    public record TransitionRequest(Long toStatusId, String reason) {
    }

    public record RelationRequest(String relation) {
    }

    private final CaseQueryService queries;
    private final CaseCommandService commands;
    private final CaseWorkflowService workflow;
    private final RecordLinkService links;
    private final ActorResolver actors;
    private final ApiSupport support;

    public CaseApiController(CaseQueryService queries, CaseCommandService commands, CaseWorkflowService workflow,
                             RecordLinkService links, ActorResolver actors, ApiSupport support) {
        this.queries = queries;
        this.commands = commands;
        this.workflow = workflow;
        this.links = links;
        this.actors = actors;
        this.support = support;
    }

    @GetMapping
    public PageResult<CaseListItem> list(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "" + PageResult.DEFAULT_SIZE) int size,
                                         @AuthenticationPrincipal AppUserDetails user) {
        return queries.list(q, status, page, size, actors.actor(user));
    }

    @GetMapping("/stats")
    public CaseStats stats(@AuthenticationPrincipal AppUserDetails user) {
        return queries.stats(actors.actor(user));
    }

    @GetMapping("/meta")
    public CaseMeta meta(@AuthenticationPrincipal AppUserDetails user) {
        return queries.meta(actors.actor(user));
    }

    @GetMapping("/{id}")
    public CaseDetail get(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return queries.get(id, actors.actor(user));
    }

    @GetMapping("/{id}/history")
    public List<CaseHistoryItem> history(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return queries.history(id, actors.actor(user));
    }

    @PostMapping
    public ResponseEntity<CaseSaved> create(@RequestBody CaseRequest body, @AuthenticationPrincipal AppUserDetails user) {
        CaseCommandService.Saved saved = commands.create(body.toCommand(), actors.actor(user));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CaseSaved(saved.id(), saved.code(), support.message(MessageCode.MSG_S04).message()));
    }

    @PutMapping("/{id}")
    public CaseSaved update(@PathVariable Long id, @RequestBody CaseRequest body,
                            @AuthenticationPrincipal AppUserDetails user) {
        CaseCommandService.Saved saved = commands.update(id, body.toCommand(), actors.actor(user));
        return new CaseSaved(saved.id(), saved.code(), support.message(MessageCode.MSG_S04).message());
    }

    /** Giu lai hai route quy trinh cua SCRUM-346 dang JSON. */
    @PostMapping("/{id}/assign")
    public ApiMessage assign(@PathVariable Long id, @RequestBody AssignRequest body,
                             @AuthenticationPrincipal AppUserDetails user) {
        workflow.assign(id, body.assigneeId(), actors.actor(user));
        return support.message(MessageCode.MSG_S02);
    }

    @PostMapping("/{id}/transitions")
    public ApiMessage transition(@PathVariable Long id, @RequestBody TransitionRequest body,
                                 @AuthenticationPrincipal AppUserDetails user) {
        workflow.changeStatus(id, body.toStatusId(), body.reason(), actors.actor(user));
        return support.message(MessageCode.MSG_S02);
    }

    // ---- gan doi tuong, phuong tien vao vu viec ----

    @PutMapping("/{id}/subjects/{subjectId}")
    public ApiMessage linkSubject(@PathVariable Long id, @PathVariable Long subjectId,
                                  @RequestBody(required = false) RelationRequest body,
                                  @AuthenticationPrincipal AppUserDetails user) {
        links.linkCaseSubject(id, subjectId, body == null ? null : body.relation(), actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }

    @DeleteMapping("/{id}/subjects/{subjectId}")
    public ApiMessage unlinkSubject(@PathVariable Long id, @PathVariable Long subjectId,
                                    @AuthenticationPrincipal AppUserDetails user) {
        links.unlinkCaseSubject(id, subjectId, actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }

    @PutMapping("/{id}/vehicles/{vehicleId}")
    public ApiMessage linkVehicle(@PathVariable Long id, @PathVariable Long vehicleId,
                                  @AuthenticationPrincipal AppUserDetails user) {
        links.linkCaseVehicle(id, vehicleId, actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }

    @DeleteMapping("/{id}/vehicles/{vehicleId}")
    public ApiMessage unlinkVehicle(@PathVariable Long id, @PathVariable Long vehicleId,
                                    @AuthenticationPrincipal AppUserDetails user) {
        links.unlinkCaseVehicle(id, vehicleId, actors.actor(user));
        return support.message(MessageCode.MSG_S04);
    }
}
