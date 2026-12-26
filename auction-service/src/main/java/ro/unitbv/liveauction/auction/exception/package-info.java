/**
 * Errors shared by all modules (owner K): {@code ApiException} with an {@code ErrorCode}
 * (docs/api-contracts.md §10) and one {@code @RestControllerAdvice}, {@code GlobalExceptionHandler}, which answers
 * every error as ProblemDetail with a {@code code} property. A module throws {@code ApiException}; a new code is
 * added to {@code ErrorCode} and to the contracts.
 */
package ro.unitbv.liveauction.auction.exception;
