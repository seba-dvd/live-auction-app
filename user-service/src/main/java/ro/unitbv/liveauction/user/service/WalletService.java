package ro.unitbv.liveauction.user.service;

import java.time.Clock;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.user.dto.WalletDto;
import ro.unitbv.liveauction.user.dto.WalletTransactionDto;
import ro.unitbv.liveauction.user.entity.TransactionType;
import ro.unitbv.liveauction.user.entity.Wallet;
import ro.unitbv.liveauction.user.entity.WalletTransaction;
import ro.unitbv.liveauction.user.exception.ApiException;
import ro.unitbv.liveauction.user.repository.WalletRepository;
import ro.unitbv.liveauction.user.repository.WalletTransactionRepository;

/** The caller's own wallet (docs/api-contracts.md §5.6–5.8). */
@Service
public class WalletService {

    /** Newest first; the id breaks ties between transactions written in the same microsecond. */
    static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final Clock clock;

    public WalletService(WalletRepository walletRepository, WalletTransactionRepository transactionRepository,
            Clock clock) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public WalletDto getWallet(String username) {
        return WalletDto.of(find(username));
    }

    /** The order is always newest first; a {@code sort} sent by the client is ignored. */
    @Transactional(readOnly = true)
    public PagedModel<WalletTransactionDto> getTransactions(String username, Pageable pageable) {
        Wallet wallet = find(username);
        Pageable newestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), NEWEST_FIRST);
        Page<WalletTransactionDto> page = transactionRepository.findByWalletId(wallet.getId(), newestFirst)
                .map(WalletTransactionDto::of);
        return new PagedModel<>(page);
    }

    /** Demo top-up: the wallet row is locked, so it cannot interleave with a reservation or a settlement. */
    @Transactional
    public WalletDto topUp(String username, long amount) {
        Wallet wallet = walletRepository.findByUsernameForUpdate(username)
                .orElseThrow(() -> ApiException.userNotFound(username));
        Instant now = Instant.now(clock);
        wallet.credit(amount, now);
        transactionRepository.save(new WalletTransaction(wallet, TransactionType.TOP_UP, amount, null, now));
        return WalletDto.of(wallet);
    }

    private Wallet find(String username) {
        return walletRepository.findByUsername(username).orElseThrow(() -> ApiException.userNotFound(username));
    }
}
