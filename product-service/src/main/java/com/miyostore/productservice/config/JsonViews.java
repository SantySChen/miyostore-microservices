package com.miyostore.productservice.config;

/**
 * Jackson JSON view markers.
 * <ul>
 *   <li>{@link Public}  — used for regular (non-admin) API responses; sensitive fields are hidden.</li>
 *   <li>{@link Admin}   — extends Public; exposes all fields including admin-only ones.</li>
 * </ul>
 */
public final class JsonViews {

    private JsonViews() {}

    /** Regular / unauthenticated callers. */
    public interface Public {}

    /** Admin callers — superset of Public. */
    public interface Admin extends Public {}
}

