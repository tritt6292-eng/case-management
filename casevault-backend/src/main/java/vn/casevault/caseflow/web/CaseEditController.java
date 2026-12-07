package vn.casevault.caseflow.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.casevault.caseflow.service.CaseUpdateCommand;
import vn.casevault.caseflow.service.CaseUpdateService;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AppUserDetails;

/**
 * SCRUM-398: POST /cases/{caseId} (openapi: caseUpdate). Khong co route DELETE nao cho ho so (FR-CASE-14).
 * Khi SCRUM-152 (Hao) lam xong CaseController, chuyen route nay vao do va giu nguyen CaseUpdateService.
 */
@Controller
@RequestMapping("/cases/{caseId}")
public class CaseEditController {

    private final CaseUpdateService updates;

    public CaseEditController(CaseUpdateService updates) {
        this.updates = updates;
    }

    @PostMapping
    public String update(@PathVariable Long caseId, CaseForm form,
                         @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        updates.update(caseId,
                new CaseUpdateCommand(form.title(), form.caseTypeId(), form.description(),
                        form.receivedDate(), form.priority()),
                user.toActor());
        redirect.addFlashAttribute("flashMessage", MessageCode.MSG_S04.key());
        return "redirect:/cases/" + caseId;
    }
}
