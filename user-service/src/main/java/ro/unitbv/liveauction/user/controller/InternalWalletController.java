package ro.unitbv.liveauction.user.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ro.unitbv.liveauction.user.dto.ReservationDto;
import ro.unitbv.liveauction.user.dto.ReservationRequest;
import ro.unitbv.liveauction.user.dto.SettlementDto;
import ro.unitbv.liveauction.user.dto.SettlementRequest;
import ro.unitbv.liveauction.user.service.ReservationService;
import ro.unitbv.liveauction.user.service.SettlementService;

/**
 * Internal wallet API, called only by auction-service (docs/api-contracts.md §8.1). {@code InternalKeyFilter}
 * has already checked {@code X-Internal-Key}; the api-gateway has no route to these paths.
 */
@RestController
@RequestMapping("/internal/wallet")
public class InternalWalletController {

    private final ReservationService reservationService;
    private final SettlementService settlementService;

    public InternalWalletController(ReservationService reservationService, SettlementService settlementService) {
        this.reservationService = reservationService;
        this.settlementService = settlementService;
    }

    @PutMapping("/reservations")
    public ReservationDto reserve(@Valid @RequestBody ReservationRequest request) {
        return reservationService.reserve(request);
    }

    @DeleteMapping("/reservations")
    public ResponseEntity<Void> release(@RequestParam String username, @RequestParam long auctionId) {
        reservationService.release(username, auctionId);
        return ResponseEntity.noContent().build();
    }

    /** 200 both for a new settlement and for a repeated one ({@code alreadySettled: true}). */
    @PostMapping("/settlements")
    public SettlementDto settle(@Valid @RequestBody SettlementRequest request) {
        return settlementService.settle(request);
    }
}
