
package edu.khas.cmpe343.account;

import java.time.LocalDateTime;

/**
 * Represents a profile change that can be undone.
 *
 * @param id unique profile change ID
 * @param userId ID of the user who made the change
 * @param field the modified profile field
 * @param oldValue value before the change
 * @param newValue value after the change
 * @param changedAt date and time of the change
 */
public record ProfileChange(
    int id,
    int userId,
    ProfileField field,
    String oldValue,
    String newValue,
    LocalDateTime changedAt
) {
}
