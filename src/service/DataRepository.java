package service;

import java.util.List;

public interface DataRepository<T> {
    void save(T item);
    List<T> getAll();
    T getById(String id);
    void delete(String id);
}