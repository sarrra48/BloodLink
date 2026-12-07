package tn.tp.dev.requestservice.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.tp.dev.requestservice.dto.CreateRequestDto;
import tn.tp.dev.requestservice.dto.PledgeResponse;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.model.BloodType;
import tn.tp.dev.requestservice.model.RequestStatus;
import tn.tp.dev.requestservice.service.PledgeService;
import tn.tp.dev.requestservice.service.RequestService;

import java.util.List;

/** All the endpoints of request-service (section 6). Like TP4, the token is read with @RequestHeader. */
@RestController
@RequestMapping("/api/requests")
public class RequestController {

    @Autowired
    private RequestService requestService;

    @Autowired
    private PledgeService pledgeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestResponse create(@Valid @RequestBody CreateRequestDto dto,
                                  @RequestHeader("Authorization") String token) {
        return requestService.create(dto, token);
    }

    @GetMapping
    public List<RequestResponse> list(@RequestParam(required = false) RequestStatus status,
                                      @RequestParam(required = false) BloodType bloodType) {
        return requestService.list(status, bloodType);
    }

    @GetMapping("/{id}")
    public RequestResponse get(@PathVariable Long id) {
        return requestService.get(id);
    }

    @PatchMapping("/{id}/cancel")
    public RequestResponse cancelNeed(@PathVariable Long id) {
        return pledgeService.cancelNeed(id);
    }

    @PostMapping("/{id}/pledges")
    @ResponseStatus(HttpStatus.CREATED)
    public PledgeResponse pledge(@PathVariable Long id, @RequestHeader("Authorization") String token) {
        return pledgeService.pledge(id, token);
    }

    @DeleteMapping("/{id}/pledges/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelMyPledge(@PathVariable Long id) {
        pledgeService.cancelMyPledge(id);
    }

    @PatchMapping("/{id}/pledges/{pledgeId}/confirm")
    public RequestResponse confirm(@PathVariable Long id, @PathVariable Long pledgeId) {
        return pledgeService.confirm(id, pledgeId);
    }

    @PatchMapping("/{id}/pledges/{pledgeId}/no-show")
    public RequestResponse noShow(@PathVariable Long id, @PathVariable Long pledgeId) {
        return pledgeService.noShow(id, pledgeId);
    }
}
