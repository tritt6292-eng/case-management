package vn.casevault.caseflow.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.casevault.caseflow.service.CaseWorkflowService;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AppUserDetails;

/**
 * SCRUM-346: hai route cua openapi.yaml, mau PRG (POST thanh cong -> 302 ve chi tiet ho so).
 * Quyen kiem tra o CaseWorkflowService (NFR-SEC-02), controller khong chua nghiep vu.
 */
@Controller
@RequestMapping("/cases/{caseId}")
public class CaseWorkflowController {

    private final CaseWorkflowService workflow;

    public CaseWorkflowController(CaseWorkflowService workflow) {
        this.workflow = workflow;
    }

    @PostMapping("/assign")
    public String assign(@PathVariable Long caseId, AssignForm form,
                         @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        workflow.assign(caseId, form.assigneeId(), user.toActor());
        redirect.addFlashAttribute("flashMessage", MessageCode.MSG_S02.key());
        return "redirect:/cases/" + caseId;
    }

    @PostMapping("/transitions")
    public String transition(@PathVariable Long caseId, TransitionForm form,
                             @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        workflow.changeStatus(caseId, form.toStatusId(), form.reason(), user.toActor());
        redirect.addFlashAttribute("flashMessage", MessageCode.MSG_S02.key());
        return "redirect:/cases/" + caseId;
    }
}
