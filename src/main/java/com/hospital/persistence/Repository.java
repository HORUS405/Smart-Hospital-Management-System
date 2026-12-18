package com.hospital.persistence;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Generic persistence contract demonstrating Dependency Inversion Principle (DIP).
 * Domain services depend on this abstraction rather than concrete file I/O implementations.
 *
 * @param <T>  Domain entity type
 * @param <ID> Entity identifier type
 */
public interface Repository<T, ID> {
    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> findBy(Predicate<T> predicate);

    boolean existsById(ID id);

    boolean deleteById(ID id);

    long count();

    void reload();
}
