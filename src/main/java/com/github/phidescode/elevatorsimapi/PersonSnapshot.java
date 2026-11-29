package com.github.phidescode.elevatorsimapi;

/**
 * Serializable view of a rider without terminal escape codes for
 * {@link BuildingSnapshot}.
 */
public record PersonSnapshot(String name, String destination, boolean arrived) {
}