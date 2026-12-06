package com.github.yeungluhyun.repositry;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface BaseRepository<T,ID> extends Repository<T,ID> {

    ID save(T entity);

    T findById(ID id);

    
    
}
