package ro.unitbv.liveauction.user.controller;

import jakarta.validation.Valid;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ro.unitbv.liveauction.user.dto.TopUpRequest;
import ro.unitbv.liveauction.user.dto.WalletDto;
import ro.unitbv.liveauction.user.dto.WalletTransactionDto;
import ro.unitbv.liveauction.user.service.WalletService;

/** {@code /api/wallet/**} (docs/api-contracts.md §5.6–5.8): always the wallet of the caller ({@code X-User-Name}). */
@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public WalletDto wallet(@RequestHeader(UserHeaders.USER_NAME) String username) {
        return walletService.getWallet(username);
    }

    @GetMapping("/transactions")
    public PagedModel<WalletTransactionDto> transactions(@RequestHeader(UserHeaders.USER_NAME) String username,
            @PageableDefault(size = 20) Pageable pageable) {
        return walletService.getTransactions(username, pageable);
    }

    @PostMapping("/top-up")
    public WalletDto topUp(@RequestHeader(UserHeaders.USER_NAME) String username,
            @Valid @RequestBody TopUpRequest request) {
        return walletService.topUp(username, request.amount());
    }
}
