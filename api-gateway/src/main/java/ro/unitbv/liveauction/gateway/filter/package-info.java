/**
 * Global filters: strip client-sent X-User-Name / X-Internal-Key, add X-User-Name = the JWT sub (username).
 * <p>
 * TODO(D): implement according to docs/team/D.md and docs/api-contracts.md.
 */
package ro.unitbv.liveauction.gateway.filter;
