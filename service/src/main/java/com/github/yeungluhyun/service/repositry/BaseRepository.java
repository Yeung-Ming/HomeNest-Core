package com.github.yeungluhyun.service.repositry;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface BaseRepository<T,ID> extends Repository<T,ID> {

    ID save(T entity);

    T findById(ID id);


    Page<T> findAll(Pageable pageable);

    
    
}
