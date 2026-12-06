package tn.tp.dev.requestservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.tp.dev.requestservice.dto.PledgeResponse;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.service.RequestLifecycleService;

/** Step 10 endpoints (section 6). All rules are in RequestLifecycleService. */
@RestController
@RequestMapping("/api/requests/{id}")
@RequiredArgsConstructor
public class RequestLifecycleController {

    private final RequestLifecycleService service;

    @PostMapping("/pledges")
    @ResponseStatus(HttpStatus.CREATED)
    public PledgeResponse pledge(@PathVariable Long id) {
        return service.pledge(id);
    }

    @DeleteMapping("/pledges/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelMyPledge(@PathVariable Long id) {
        service.cancelMyPledge(id);
    }

    @PatchMapping("/pledges/{pledgeId}/confirm")
    public RequestResponse confirm(@PathVariable Long id, @PathVariable Long pledgeId) {
        return service.confirm(id, pledgeId);
    }

    @PatchMapping("/pledges/{pledgeId}/no-show")
    public RequestResponse noShow(@PathVariable Long id, @PathVariable Long pledgeId) {
        return service.noShow(id, pledgeId);
    }

    @PatchMapping("/cancel")
    public RequestResponse cancelNeed(@PathVariable Long id) {
        return service.cancelNeed(id);
    }
}