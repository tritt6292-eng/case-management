package vn.casevault.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.caseflow.service.CaseNoteService;
import vn.casevault.common.MessageCode;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;

/** POST /api/cases/{id}/notes {content}: them ghi chu xu ly (UC-HIST-02). Xem ghi chu qua GET /api/cases/{id}/history. */
@RestController
@RequestMapping("/api/cases/{id}/notes")
public class CaseNoteApiController {

    public record NoteRequest(String content) {
    }

    private final CaseNoteService notes;
    private final ActorResolver actors;
    private final ApiSupport support;

    public CaseNoteApiController(CaseNoteService notes, ActorResolver actors, ApiSupport support) {
        this.notes = notes;
        this.actors = actors;
        this.support = support;
    }

    @PostMapping
    public ResponseEntity<ApiMessage> add(@PathVariable Long id, @RequestBody NoteRequest body,
                                          @AuthenticationPrincipal AppUserDetails user) {
        notes.addNote(id, body.content(), actors.actor(user));
        return ResponseEntity.status(HttpStatus.CREATED).body(support.message(MessageCode.MSG_S04));
    }
}
