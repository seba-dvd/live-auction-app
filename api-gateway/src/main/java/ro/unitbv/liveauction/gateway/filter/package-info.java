/**
 * Global filters: strip client-sent X-User-Name / X-Internal-Key, add X-User-Name = the JWT sub (username).
 * <p>
 * See docs/api-contracts.md §2 and ADR-002.
 */
package ro.unitbv.liveauction.gateway.filter;
