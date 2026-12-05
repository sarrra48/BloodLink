package tn.tp.dev.requestservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.tp.dev.requestservice.dto.CreateRequestDto;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.model.BloodType;
import tn.tp.dev.requestservice.model.RequestStatus;
import tn.tp.dev.requestservice.service.BloodRequestService;

import java.util.List;

/** Only receives HTTP and calls the service: all rules are in BloodRequestService. */
@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class BloodRequestController {

    private final BloodRequestService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestResponse create(@Valid @RequestBody CreateRequestDto dto) {
        return service.create(dto);
    }

    @GetMapping
    public List<RequestResponse> list(@RequestParam(required = false) RequestStatus status,
                                      @RequestParam(required = false) BloodType bloodType) {
        return service.list(status, bloodType);
    }

    @GetMapping("/{id}")
    public RequestResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}